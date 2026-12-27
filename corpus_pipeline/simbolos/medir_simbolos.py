"""Reconocer mayores por sus símbolos: índice visual de símbolos + fichas.

1. Índice: los recuadros de símbolos de los mazos canónicos (propuestas.json,
   sin los que ocupan casi toda la carta) se guardan como vectores de OWLv2.
2. Consulta: en la carta nueva, cada símbolo puntúa por lo más parecido que
   aparezca (contra el índice) y por su nombre (texto).
3. Razonamiento: cada carta suma los puntajes de los símbolos de su ficha
   (esenciales pesan doble); gana la mejor tradición.

Desarrollo: mayores de los mazos de la base que no son de las familias del
índice (ni reservados). Prueba: las fotos del usuario (etiquetas.csv).

Uso:
    python medir_simbolos.py C:/dev/arcanapp_vision/simbolos \
        C:/dev/arcanapp_vision/fotos_reales/etiquetas.csv
"""

import csv
import json
import sys
from pathlib import Path

import numpy as np
import torch
from PIL import Image

AQUI = Path(__file__).parent
sys.path.insert(0, str(AQUI))
sys.path.insert(0, str(AQUI.parent / "vision"))
from anotar import Detector, a_pixeles, lado_cuadrado  # noqa: E402
from comparar import RESERVADOS, SOLO_PRUEBA, es_menor, leer_catalogo  # noqa: E402
from fichas import MAYORES, TRADICIONES, fichas, tesauro  # noqa: E402

# Familias del índice: medirlas sería medir el mazo con el que se construyó.
FUERA_DEV = {"rider-waite", "rws-1910", "dodal", "conver-1760", "ben-dov", "marseille"}
MAX_AREA = 0.6


def iou(a, b):
    x1, y1, x2, y2 = max(a[0], b[0]), max(a[1], b[1]), min(a[2], b[2]), min(a[3], b[3])
    i = max(0, x2 - x1) * max(0, y2 - y1)
    return i / ((a[2] - a[0]) * (a[3] - a[1]) + (b[2] - b[0]) * (b[3] - b[1]) - i + 1e-9)


def construir_indice(det, propuestas):
    """{simbolo: tensor (n, d)} con los vectores de los recuadros aceptados."""
    por_imagen = {}
    for p in propuestas:
        por_imagen.setdefault(p["archivo"], []).append(p)
    indice, descartados = {}, 0
    for archivo, ps in por_imagen.items():
        im = Image.open(archivo).convert("RGB")
        cajas, emb, _, _ = det.mapa(im)
        lado = lado_cuadrado(im)
        px = [a_pixeles(c, lado) for c in cajas]
        area = im.size[0] * im.size[1]
        for p in ps:
            c = p["caja"]
            if (c[2] - c[0]) * (c[3] - c[1]) > MAX_AREA * area:
                descartados += 1
                continue
            i = max(range(len(px)), key=lambda k: iou(px[k], c))
            indice.setdefault(p["simbolo"], []).append(emb[i])
    print(
        f"índice: {sum(map(len, indice.values()))} recuadros, {descartados} descartados por grandes"
    )
    return {s: torch.stack(v) for s, v in indice.items()}


def puntajes_simbolos(det, imagen, indice, simbolos, q_texto):
    """(imagen, texto): mejor parecido de cada símbolo en la carta."""
    _, emb, feats, _ = det.mapa(imagen)
    img = np.array([float((emb @ indice[s].T).max()) if s in indice else np.nan for s in simbolos])
    txt = det.puntaje_texto(feats, q_texto).max(0).values.numpy()
    return img, txt


def puntaje_cartas(S, simbolos, f, alfa, peso_esencial):
    """S: (n_imagenes, n_simbolos) ya normalizado. Devuelve (n_imagenes, 22)."""
    pos = {s: k for k, s in enumerate(simbolos)}
    out = np.full((len(S), len(MAYORES)), -np.inf)
    for j, c in enumerate(MAYORES):
        for trad in TRADICIONES:
            ks = [pos[s] for s, _ in f[c][trad]]
            w = np.array([peso_esencial if e else 1.0 for _, e in f[c][trad]])
            out[:, j] = np.maximum(out[:, j], (S[:, ks] * w).sum(1) / w.sum())
    return out


def main(carpeta, etiquetas):
    carpeta = Path(carpeta)
    det = Detector()
    t, f = tesauro(), fichas()
    simbolos = sorted({s for c in MAYORES for trad in TRADICIONES for s, _ in f[c][trad]})
    q = det.textos([t[s]["en"] for s in simbolos])
    propuestas = json.loads((carpeta / "propuestas.json").read_text("utf-8"))
    indice = construir_indice(det, propuestas)

    def medir_lote(items):
        imgs, txts = [], []
        for im in items:
            a, b = puntajes_simbolos(det, im, indice, simbolos, q)
            imgs.append(a)
            txts.append(b)
        return np.array(imgs), np.array(txts)

    dev = [
        x
        for x in leer_catalogo()
        if not es_menor(x["card_id"]) and x["mazo"] not in FUERA_DEV | RESERVADOS | SOLO_PRUEBA
    ]
    print(f"desarrollo: {len(dev)} mayores de {sorted({x['mazo'] for x in dev})}")
    Id, Td = medir_lote(Image.open(x["ruta"]).convert("RGB") for x in dev)
    vd = np.array([x["card_id"] for x in dev])

    with open(etiquetas, encoding="utf-8") as fh:
        fotos = [x for x in csv.DictReader(fh) if x["card_id"] and not es_menor(x["card_id"])]
    rec = Path(etiquetas).parent / "recortes"
    vistas = {
        g: [Image.open(rec / x["archivo"]).convert("RGB").rotate(g) for x in fotos]
        for g in (0, 180)
    }
    Ip = {g: medir_lote(v) for g, v in vistas.items()}
    vp = np.array([x["card_id"] for x in fotos])

    # Normalización por símbolo con la base de desarrollo (no usa etiquetas).
    def norm(img, txt, ref_I, ref_T):
        zi = (img - np.nanmean(ref_I, 0)) / (np.nanstd(ref_I, 0) + 1e-6)
        zt = (txt - ref_T.mean(0)) / (ref_T.std(0) + 1e-6)
        return np.nan_to_num(zi), zt

    def acierto(P, v):
        top = np.array(MAYORES)[np.argsort(-P, 1)[:, :3]]
        return (top[:, 0] == v).mean(), (top == v[:, None]).any(1).mean()

    zi_d, zt_d = norm(Id, Td, Id, Td)
    mejor = None
    print("\nDESARROLLO (elige parámetros)")
    for alfa in (0.0, 0.25, 0.5, 0.75, 1.0):
        for pe in (1.0, 2.0, 3.0):
            S = alfa * zi_d + (1 - alfa) * zt_d
            a1, a3 = acierto(puntaje_cartas(S, simbolos, f, alfa, pe), vd)
            print(f"  imagen {alfa:.2f}  esencial x{pe:.0f}:  {a1:6.1%} / {a3:6.1%}")
            if mejor is None or a1 > mejor[0]:
                mejor = (a1, alfa, pe)
    _, alfa, pe = mejor
    print(f"  elegido: imagen {alfa}, esencial x{pe}")

    P = {}
    for g in (0, 180):
        zi, zt = norm(*Ip[g], Id, Td)
        P[g] = puntaje_cartas(alfa * zi + (1 - alfa) * zt, simbolos, f, alfa, pe)
    elegida = np.where((P[0].max(1) >= P[180].max(1))[:, None], P[0], P[180])
    print("\nFOTOS DEL USUARIO (prueba)")
    for nombre, M in (("orientación automática", elegida), ("solo derecho", P[0])):
        a1, a3 = acierto(M, vp)
        print(f"  {nombre:24s} {a1:6.1%} / {a3:6.1%}  (n={len(vp)})")
    np.savez(
        carpeta / "puntajes_simbolos.npz",
        P0=P[0],
        P180=P[180],
        verdad=vp,
        archivos=[x["archivo"] for x in fotos],
        Pdev=puntaje_cartas(alfa * zi_d + (1 - alfa) * zt_d, simbolos, f, alfa, pe),
        vdev=vd,
        mazodev=[x["mazo"] for x in dev],
    )


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
