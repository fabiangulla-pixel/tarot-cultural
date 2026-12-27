"""Recorta las cartas de fotos con varias cartas sobre una superficie.

Para cada foto: estima el color del fondo en los bordes, separa lo que no es
fondo, busca contornos con forma de carta (cuadriláteros con la proporción de
un naipe), los endereza con una transformación de perspectiva y guarda cada
carta en vertical. La orientación (0°/180°) no se decide aquí: la medición
prueba ambas, porque en el tarot las cartas también se leen invertidas.

Uso:
    python recortar.py CARPETA_FOTOS CARPETA_SALIDA [--revision hoja.jpg]
"""

import argparse
from pathlib import Path

import cv2
import numpy as np

LADO_TRABAJO = 1400  # px del lado mayor para detectar; el recorte sale de la foto original
PROPORCION = (0.42, 0.72)  # ancho/alto aceptable de un naipe (el núcleo es algo más estrecho)
NUCLEO = 18  # px de trabajo


def fondo_lab(img):
    borde = np.concatenate([img[:12].reshape(-1, 3), img[-12:].reshape(-1, 3),
                            img[:, :12].reshape(-1, 3), img[:, -12:].reshape(-1, 3)])  # fmt: skip
    return np.median(borde, axis=0)


def mascara(img_lab, modo, nucleo=NUCLEO):
    """modo «fondo»: lo que se aleja del color de los bordes; «oscuro»: cartas
    oscuras sobre una superficie clara (cuando las cartas llenan la foto, los
    bordes ya no son fondo)."""
    if modo == "fondo":
        dist = np.linalg.norm(img_lab.astype("float32") - fondo_lab(img_lab), axis=2)
        _, m = cv2.threshold(dist.astype("uint8"), 0, 255, cv2.THRESH_BINARY + cv2.THRESH_OTSU)
    else:
        luz = cv2.GaussianBlur(img_lab[:, :, 0], (5, 5), 0)
        _, m = cv2.threshold(luz, 0, 255, cv2.THRESH_BINARY_INV + cv2.THRESH_OTSU)
    if modo == "fondo":
        m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((9, 9), np.uint8))
    # Rellenar huecos interiores (ilustraciones con colores parecidos al fondo).
    contornos, _ = cv2.findContours(m, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    lleno = np.zeros_like(m)
    cv2.drawContours(lleno, contornos, -1, 255, -1)
    # Separar cartas que se tocan: se queda el núcleo (puntos a más de NUCLEO px
    # del borde), que rompe los puentes finos; detectar() devuelve el tamaño.
    dist = cv2.distanceTransform(lleno, cv2.DIST_L2, 5)
    return (dist > nucleo).astype("uint8") * 255


def cuadricula(original, contorno, escala, nucleo, proporcion=0.58):
    """Cartas pegadas en una cuadrícula regular: endereza la mancha y la parte
    en filas x columnas, eligiendo la división que mejor reproduce la proporción
    de un naipe (en vertical o en horizontal). Prefiere ocho cartas, lo habitual."""
    (cx, cy), (w, h), ang = cv2.minAreaRect(contorno)
    w, h = w + 2 * (nucleo + 1), h + 2 * (nucleo + 1)
    mejor = None
    for filas in range(1, 6):
        for cols in range(1, 6):
            if not 4 <= filas * cols <= 12:
                continue
            for p_carta in (proporcion, 1 / proporcion):
                error = abs(np.log((w / cols) / (h / filas)) - np.log(p_carta))
                error += 0.15 * (filas * cols != 8)
                if mejor is None or error < mejor[0]:
                    mejor = (error, filas, cols)
    _, filas, cols = mejor
    p = ordenar((cv2.boxPoints(((cx, cy), (w, h), ang)) / escala).astype("float32"))
    ancho, alto = int(np.linalg.norm(p[0] - p[1])), int(np.linalg.norm(p[0] - p[3]))
    # minAreaRect puede devolver w y h intercambiados respecto de ordenar().
    if (ancho > alto) != (w > h):
        filas, cols = cols, filas
    destino = np.array([[0, 0], [ancho, 0], [ancho, alto], [0, alto]], "float32")
    plano = cv2.warpPerspective(original, cv2.getPerspectiveTransform(p, destino), (ancho, alto))
    salida = []
    cw, ch = ancho / cols, alto / filas
    for f in range(filas):
        for k in range(cols):
            celda = plano[int(f * ch) : int((f + 1) * ch), int(k * cw) : int((k + 1) * cw)]
            if celda.shape[1] > celda.shape[0]:
                celda = cv2.rotate(celda, cv2.ROTATE_90_CLOCKWISE)
            centro = (cx + (k + 0.5 - cols / 2) * w / cols, cy + (f + 0.5 - filas / 2) * h / filas)
            salida.append((celda, (centro[0], centro[1], max(cw, ch) * escala)))
    return salida


def ordenar(pts):
    s, d = pts.sum(1), np.diff(pts, axis=1).ravel()
    return np.array([pts[np.argmin(s)], pts[np.argmin(d)], pts[np.argmax(s)], pts[np.argmax(d)]])


def cartas(ruta):
    """Devuelve [(recorte_bgr, caja_en_trabajo)] de una foto, ordenados por fila y columna."""
    original = cv2.imread(str(ruta))
    escala = LADO_TRABAJO / max(original.shape[:2])
    trabajo = cv2.resize(original, None, fx=escala, fy=escala, interpolation=cv2.INTER_AREA)
    lab = cv2.cvtColor(trabajo, cv2.COLOR_BGR2LAB)
    # Núcleos más profundos rompen los puentes entre cartas pegadas. Gana la
    # variante con más cartas sueltas; la cuadrícula solo si ninguna separa.
    variantes = [
        (modo, n) for modo in ("fondo", "oscuro") for n in (NUCLEO, 30, 45, 60)
    ]  # fmt: skip
    sueltas = [detectar(original, mascara(lab, modo, n), escala, n, False) for modo, n in variantes]
    sueltas.append(marcos(original, lab, escala))
    if max(map(len, sueltas)) >= 2:
        return max(sueltas, key=len)
    con_cuadricula = [detectar(original, mascara(lab, m, n), escala, n, True) for m, n in variantes]
    return max(con_cuadricula, key=len)


def marcos(original, lab, escala, margen=0.07):
    """Cartas pegadas con un marco interior (línea clara o dorada): busca en los
    bordes de la imagen rectángulos cerrados con proporción de naipe, se queda con
    los exteriores sin solaparse y los agranda un margen para incluir el borde."""
    bordes = cv2.Canny(cv2.GaussianBlur(lab[:, :, 0], (5, 5), 0), 40, 120)
    bordes = cv2.dilate(bordes, np.ones((3, 3), np.uint8))
    area_img = bordes.size
    contornos, _ = cv2.findContours(bordes, cv2.RETR_LIST, cv2.CHAIN_APPROX_SIMPLE)
    cand = []
    for c in contornos:
        a = cv2.contourArea(c)
        if not (area_img / 80 < a < area_img / 4):
            continue
        (cx, cy), (w, h), ang = cv2.minAreaRect(c)
        if a < 0.85 * w * h or not (PROPORCION[0] < min(w, h) / max(w, h) < PROPORCION[1]):
            continue
        cand.append((w * h, (cx, cy), (w, h), ang))
    elegidas = []
    for area, centro, tam, ang in sorted(cand, key=lambda x: -x[0]):
        radio = min(tam) / 2
        if all(np.hypot(centro[0] - e[1][0], centro[1] - e[1][1]) > radio for e in elegidas):
            elegidas.append((area, centro, tam, ang))
    salida = []
    for _, (cx, cy), (w, h), ang in elegidas:
        g = 1 + 2 * margen
        caja = cv2.boxPoints(((cx, cy), (w * g, h * g), ang)) / escala
        salida.append((enderezar(original, caja), (cx, cy, max(w, h))))
    return salida


def enderezar(original, caja):
    p = ordenar(caja.astype("float32"))
    ancho = int(np.linalg.norm(p[0] - p[1]))
    alto = int(np.linalg.norm(p[0] - p[3]))
    destino = np.array([[0, 0], [ancho, 0], [ancho, alto], [0, alto]], "float32")
    rec = cv2.warpPerspective(original, cv2.getPerspectiveTransform(p, destino), (ancho, alto))
    return cv2.rotate(rec, cv2.ROTATE_90_CLOCKWISE) if ancho > alto else rec


def detectar(original, m, escala, nucleo, usar_cuadricula):
    area_img = m.shape[0] * m.shape[1]
    contornos, _ = cv2.findContours(m, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    salida = []
    for c in contornos:
        if cv2.contourArea(c) >= area_img / 3:
            if usar_cuadricula:
                salida += cuadricula(original, c, escala, nucleo)
            continue
        if cv2.contourArea(c) <= area_img / 60:
            continue
        (cx, cy), (w, h), ang = cv2.minAreaRect(c)
        if min(w, h) / max(w, h) < PROPORCION[0] or min(w, h) / max(w, h) > PROPORCION[1]:
            continue
        crece = nucleo + 1  # se devuelve lo que quitó el núcleo
        caja = cv2.boxPoints(((cx, cy), (w + 2 * crece, h + 2 * crece), ang)) / escala
        p = ordenar(caja.astype("float32"))
        ancho = int(np.linalg.norm(p[0] - p[1]))
        alto = int(np.linalg.norm(p[0] - p[3]))
        destino = np.array([[0, 0], [ancho, 0], [ancho, alto], [0, alto]], "float32")
        recorte = cv2.warpPerspective(
            original, cv2.getPerspectiveTransform(p, destino), (ancho, alto)
        )
        if ancho > alto:
            recorte = cv2.rotate(recorte, cv2.ROTATE_90_CLOCKWISE)
        salida.append((recorte, (cx, cy, max(w, h))))
    # Orden de lectura: filas (por y, con tolerancia de media carta) y luego x.
    if salida:
        alto_carta = np.median([b[2] for _, b in salida])
        salida.sort(key=lambda r: (round(r[1][1] / (alto_carta * 0.6)), r[1][0]))
    return salida


def main():
    p = argparse.ArgumentParser()
    p.add_argument("fotos")
    p.add_argument("salida")
    p.add_argument("--revision", help="hoja de contactos de los recortes")
    a = p.parse_args()
    salida = Path(a.salida)
    salida.mkdir(parents=True, exist_ok=True)
    todos = []
    for ruta in sorted(Path(a.fotos).glob("*.jpg")):
        lista = cartas(ruta)
        print(f"{ruta.name}: {len(lista)} cartas")
        for i, (rec, _) in enumerate(lista, 1):
            nombre = f"{ruta.stem}_{i:02d}.jpg"
            cv2.imwrite(str(salida / nombre), rec, [cv2.IMWRITE_JPEG_QUALITY, 92])
            todos.append((nombre, rec))
    print(f"{len(todos)} recortes -> {salida}")
    if a.revision and todos:
        an, al, por_fila = 150, 250, 12
        filas = (len(todos) + por_fila - 1) // por_fila
        hoja = np.full((filas * (al + 22), por_fila * an, 3), 255, np.uint8)
        for k, (_, rec) in enumerate(todos):
            x, y = (k % por_fila) * an, (k // por_fila) * (al + 22)
            hoja[y + 22 : y + 22 + al, x : x + an - 4] = cv2.resize(rec, (an - 4, al))
            cv2.putText(
                hoja, f"{k + 1}", (x + 4, y + 16), cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 0, 200), 1
            )
        cv2.imwrite(a.revision, hoja, [cv2.IMWRITE_JPEG_QUALITY, 85])


if __name__ == "__main__":
    main()
