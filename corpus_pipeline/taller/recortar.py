"""Recorta las piezas del taller «Crea tu propia carta» de láminas antiguas.

Uso:
    python recortar.py <carpeta_de_láminas> [carpeta_de_salida]

La carpeta trae `m960/` (minchiate de Florencia, 1860-1890, BnF, a 960 px de ancho)
y `budge/` (láminas de «The Gods of the Egyptians», 1904) y `egipto/m960/`
(Panthéon égyptien de Champollion, 1823). Todo es de dominio público.

Dentro del contorno de cada pieza se separa la figura del fondo y se le deja alrededor
un margen parejo de papel, como a un cromo recortado con tijera. Eso, y teñir de papel
el fondo ocre de las láminas egipcias, es lo único que se añade: el dibujo es el
del grabado.
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

import cv2
import numpy as np
from piezas import EGIPTO, MINCHIATE, Pieza

COLECCIONES = [
    {
        "id": "minchiate",
        "name": "Minchiate de Florencia",
        "source": "Minchiate, Florencia, 1860-1890. Bibliothèque nationale de France. "
        "Dominio público, vía Wikimedia Commons.",
    },
    {
        "id": "egipto",
        "name": "Dioses de Egipto",
        "source": "E. A. Wallis Budge, The Gods of the Egyptians, Londres, 1904. "
        "vía Internet Archive, y J.-F. Champollion, Panthéon égyptien, París, 1823, "
        "vía Wikimedia Commons. Dominio público.",
    },
]
PAPEL = np.array([226, 240, 247], np.float32)  # BGR del margen
MARGEN = 7
ALTO = 660
ANCHO_PAISAJE = 800


def _lab(img: np.ndarray) -> np.ndarray:
    return cv2.cvtColor(cv2.GaussianBlur(img, (3, 3), 0), cv2.COLOR_BGR2LAB).astype(np.float32)


def _fondo(img: np.ndarray, zona: np.ndarray, color: str) -> np.ndarray:
    """Máscara (0/1) de lo que tiene el color del fondo."""
    lab = _lab(img)
    if color == "papel":
        claros = lab[(lab[..., 0] > 195) & (zona > 0)]
        claros = claros[claros[:, 2] < claros[:, 2].mean() + 8]
        d = np.sqrt((((lab - np.median(claros, axis=0)) ** 2) * [0.6, 1, 1]).sum(2))
        return (d < 17).astype(np.uint8)
    if color == "azul":
        return ((lab[..., 1] < 128) & (lab[..., 2] < 142) & (lab[..., 0] > 100)).astype(np.uint8)
    # Rojo de los triunfos altos, y la franja de cielo celeste que lo corona.
    rojo = (lab[..., 1] > 152) & (lab[..., 0] < 140)
    cielo = np.zeros_like(rojo)
    alto = int(img.shape[0] * 0.16)
    cielo[:alto] = ((lab[..., 2] < 135) & (lab[..., 1] < 128) & (lab[..., 0] > 140))[:alto]
    return (rojo | cielo).astype(np.uint8)


def _suelo(img: np.ndarray, desde: int) -> np.ndarray:
    """El suelo verde de los grabados, con su rayado, por debajo de una altura."""
    lab = _lab(img)
    verde = (lab[..., 1] < 123) & (lab[..., 2] > 118) & (lab[..., 2] < 146) & (lab[..., 0] > 95)
    verde[:desde] = False
    v = cv2.morphologyEx(verde.astype(np.uint8), cv2.MORPH_CLOSE, np.ones((9, 9), np.uint8))
    return cv2.morphologyEx(v, cv2.MORPH_OPEN, np.ones((5, 5), np.uint8))


def _fondo_egipto(img: np.ndarray) -> tuple[np.ndarray, np.ndarray]:
    """Fondo de las láminas de 1904 (ocre y blanco) y, aparte, solo el ocre seguro."""
    lab = _lab(img)
    luz, a, b = lab[..., 0], lab[..., 1], lab[..., 2]
    seguro = (luz > 135) & (luz < 205) & (a > 128) & (a < 150) & (b > 160)
    ocre = (luz > 105) & (luz < 210) & (a > 126) & (a < 153) & (b > 148)
    fondo = ocre | ((luz > 236) & (np.abs(b - 128) < 14))
    # La orilla del recuadro ocre, cuando la página de alrededor es blanca.
    filas, columnas = np.where(seguro.mean(1) > 0.12)[0], np.where(seguro.mean(0) > 0.12)[0]
    for f in (filas[0], filas[-1]):
        fondo[f - 7 : f + 8] |= luz[f - 7 : f + 8] > 115
    for c in (columnas[0], columnas[-1]):
        fondo[:, c - 7 : c + 8] |= luz[:, c - 7 : c + 8] > 115
    return fondo.astype(np.uint8), seguro.astype(np.uint8)


def _masa(
    fondo: np.ndarray,
    zona: np.ndarray,
    cierre: int,
    islas: np.ndarray | None,
    mota: int,
    hueco_min: int,
) -> np.ndarray:
    """La figura: lo que el fondo no alcanza entrando desde el borde del contorno."""
    tinta = ((zona > 0) & (fondo == 0)).astype(np.uint8)
    tinta = cv2.morphologyEx(tinta, cv2.MORPH_OPEN, np.ones((2, 2), np.uint8))
    # Fuera las motas sueltas: los puntos de la orla y las manchas del papel.
    n, marcas, datos, _ = cv2.connectedComponentsWithStats(tinta, connectivity=8)
    chicas = datos[:, cv2.CC_STAT_AREA] < mota
    chicas[0] = False
    tinta[chicas[marcas]] = 0
    nucleo = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (cierre, cierre))
    masa = cv2.morphologyEx(tinta, cv2.MORPH_CLOSE, nucleo) & (zona > 0).astype(np.uint8)
    contornos, _ = cv2.findContours(masa, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    areas = [cv2.contourArea(c) for c in contornos]
    x0, y0, w0, _ = cv2.boundingRect(zona)

    def orla(c: np.ndarray) -> bool:
        """Restos del marco de la lámina: tocan el borde de la caja."""
        x, y, w, _ = cv2.boundingRect(c)
        return x <= x0 + 2 or x + w >= x0 + w0 - 2 or y <= y0 + 2

    grandes = [
        c
        for c, a in zip(contornos, areas, strict=True)
        if a == max(areas) or (a > max(areas) * 0.04 and not orla(c))
    ]
    lleno = np.zeros_like(zona)
    cv2.drawContours(lleno, grandes, -1, 255, cv2.FILLED)
    if islas is not None:
        # Huecos de fondo encerrados por la figura (entre un brazo y el cuerpo).
        hueco = cv2.morphologyEx(islas & (lleno > 0), cv2.MORPH_OPEN, np.ones((7, 7), np.uint8))
        n, marcas, datos, _ = cv2.connectedComponentsWithStats(hueco.astype(np.uint8))
        for i in range(1, n):
            if datos[i, cv2.CC_STAT_AREA] > hueco_min:
                lleno[marcas == i] = 0
    return lleno


def recortar(img: np.ndarray, pieza: Pieza, escala: float, egipto: bool) -> np.ndarray:
    alto, ancho = img.shape[:2]
    zona = np.zeros((alto, ancho), np.uint8)
    puntos = np.array(pieza.contorno, np.float32) * escala
    cv2.fillPoly(zona, [puntos.astype(np.int32)], 255)
    if pieza.fondo == "blanco":
        lab = _lab(img)
        fondo = ((lab[..., 0] > 232) & (np.abs(lab[..., 1:] - 128).max(2) < 14)).astype(np.uint8)
        islas = None
    elif egipto:
        fondo, islas = _fondo_egipto(img)
    else:
        fondo = _fondo(img, zona, pieza.fondo)
        islas = fondo if pieza.fondo == "rojo" else None
        if pieza.suelo:
            fondo = fondo | _suelo(img, pieza.suelo)
    if pieza.entera:
        masa = zona
    else:
        for abierto in pieza.relleno:
            cv2.fillPoly(fondo, [np.array(abierto, np.int32)], 0)
        medidas = (7, islas, 60, 1500) if egipto else (pieza.cierre, islas, 130, 400)
        masa = _masa(fondo, zona, *medidas)
    img = img.astype(np.float32)
    if egipto:
        # Los colores de imprenta de 1904, bajados al tono de los grabados.
        gris = img.mean(2, keepdims=True)
        img = (img * 0.86 + gris * 0.14) * 0.93 + PAPEL * 0.07
    if pieza.clase == "paisaje":
        # A sangre: el marco de la carta hace de borde.
        alfa = cv2.GaussianBlur(masa, (3, 3), 0) if not pieza.entera else masa
        x, y, w, h = cv2.boundingRect(masa)
        rec = np.dstack([img, alfa])[y : y + h, x : x + w]
        rec = cv2.resize(
            rec, (ANCHO_PAISAJE, round(h * ANCHO_PAISAJE / w)), interpolation=cv2.INTER_AREA
        )
        return np.clip(rec, 0, 255).astype(np.uint8)
    m = round(MARGEN * escala * (1 if escala == 1 else 0.9))
    lados = 4 * m
    masa = cv2.copyMakeBorder(masa, lados, lados, lados, lados, cv2.BORDER_CONSTANT, value=0)
    img = cv2.copyMakeBorder(img, lados, lados, lados, lados, cv2.BORDER_REPLICATE)
    # Quien recorta no sigue cada mella: el borde se suaviza.
    disco, disco_mayor = (
        cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (n, n)) for n in (2 * m + 1, 3 * m)
    )
    crecida = cv2.morphologyEx(cv2.dilate(masa, disco), cv2.MORPH_CLOSE, disco_mayor)
    suave = cv2.GaussianBlur(crecida.astype(np.float32), (0, 0), m * 0.8)
    alfa = np.clip((suave - 127) * 9 + 127, 0, 255)
    dentro = cv2.GaussianBlur(masa, (3, 3), 0).astype(np.float32)[..., None] / 255
    color = img * dentro + PAPEL * (1 - dentro)
    # El canto del papel, apenas más oscuro: separa la pieza de lo que tiene detrás.
    canto = np.clip((190 - suave) / 90, 0, 1)[..., None] * 0.3
    color = color * (1 - canto) + np.array([70, 90, 110], np.float32) * canto
    x, y, w, h = cv2.boundingRect((alfa > 8).astype(np.uint8))
    rec = np.dstack([color, alfa])[y : y + h, x : x + w]
    if pieza.giro:
        rec = cv2.rotate(rec, cv2.ROTATE_90_CLOCKWISE)
    h, w = rec.shape[:2]
    s = min(1.0, ALTO / h, ALTO / w)
    if s < 1:
        rec = cv2.resize(rec, (round(w * s), round(h * s)), interpolation=cv2.INTER_AREA)
    return np.clip(rec, 0, 255).astype(np.uint8)


def papel(img: np.ndarray, lado: int = 128) -> np.ndarray:
    """Textura del papel: la zona más limpia de una lámina, igualada y en espejo."""
    lab = _lab(img)
    desvio = np.abs(lab - np.median(lab[lab[..., 0] > 215], axis=0)).max(2)
    peor = cv2.dilate(desvio, np.ones((lado + 20, lado + 20), np.uint8))
    m = lado // 2 + 30
    y, x = np.unravel_index(np.argmin(peor[m:-m, m:-m]), peor[m:-m, m:-m].shape)
    y, x = y + m - lado // 2, x + m - lado // 2
    zona = img[y : y + lado, x : x + lado].astype(np.float32)
    zona = zona - cv2.GaussianBlur(zona, (0, 0), 14) + PAPEL
    zona = np.clip(zona, 0, 255).astype(np.uint8)
    fila = np.hstack([zona, zona[:, ::-1]])
    return np.vstack([fila, fila[::-1]])


def main() -> int:
    origen = Path(sys.argv[1])
    raiz = Path(__file__).resolve().parents[2]
    salida = Path(sys.argv[2]) if len(sys.argv) > 2 else raiz / "app/src/main/assets/taller"
    salida.mkdir(parents=True, exist_ok=True)
    for viejo in salida.glob("*.webp"):
        viejo.unlink()
    fichas = []
    for coleccion, piezas in (("minchiate", MINCHIATE), ("egipto", EGIPTO)):
        egipto = coleccion == "egipto"
        for clave, p in piezas.items():
            if p.lamina.startswith("champ/"):
                archivo = f"egipto/m960/{p.lamina[6:]}.jpg"
            else:
                archivo = f"budge/{p.lamina}.png" if egipto else f"m960/{p.lamina}.jpg"
            ruta = origen / archivo
            img = cv2.imread(str(ruta))
            if img is None:
                raise SystemExit(f"falta {ruta}")
            rec = recortar(img, p, img.shape[1] / 400 if egipto else 1.0, egipto)
            cv2.imwrite(str(salida / f"{clave}.webp"), rec, [cv2.IMWRITE_WEBP_QUALITY, 82])
            ficha = {
                "id": clave, "name": p.nombre, "kind": p.clase, "collection": coleccion,
                "origin": p.origen, "card": p.carta, "nodes": list(p.nodos), "scale": p.escala,
                "width": rec.shape[1], "height": rec.shape[0],
            }  # fmt: skip
            fichas.append({k: v for k, v in ficha.items() if v is not None})
    cv2.imwrite(
        str(salida / "papel.webp"),
        papel(cv2.imread(str(origen / "m960/c02.jpg"))),
        [cv2.IMWRITE_WEBP_QUALITY, 85],
    )
    datos = {"schemaVersion": 2, "collections": COLECCIONES, "pieces": fichas}
    texto = json.dumps(datos, ensure_ascii=False, indent=1) + "\n"
    (salida / "piezas.json").write_text(texto, encoding="utf-8", newline="\n")
    peso = sum(f.stat().st_size for f in salida.iterdir()) / 1e6
    print(f"{len(fichas)} piezas, {peso:.1f} MB")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
