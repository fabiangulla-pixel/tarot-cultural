"""Conteo de los objetos del palo por ejemplar (OWLv2), para distinguir los números.

Para cada carta y cada palo: OWLv2 propone recuadros; el que mejor responde al texto
del palo («a cup», «a gold coin»…) es el ejemplar, y se cuentan los recuadros de la
misma carta que se le parecen (similitud de sus vectores de clase), de tamaño parecido,
tras suprimir solapes. Es el conteo «por ejemplar» de la literatura de conteo sin
clases fijas (Ranjan et al., 2021): los objetos de un número son copias del mismo
motivo, y la autosimilitud pesa más que el texto solo.

Guarda K[fila, palo, umbral] para las referencias, la validación y las fotos, en el
orden de sus CSV. Uso:

    python contar.py
"""

import csv
import sys
from pathlib import Path

import numpy as np
import torch
from PIL import Image
from torchvision.ops import nms

sys.path.insert(0, str(Path(__file__).parent))
sys.path.insert(0, str(Path(__file__).parents[1] / "simbolos"))
from anotar import Detector  # noqa: E402
from comparar import RESERVADOS, leer_catalogo  # noqa: E402

RAIZ = Path("C:/dev/arcanapp_vision")
PALOS = ["cups", "pentacles", "swords", "wands"]
CONSULTAS = {
    "cups": ["a cup", "a chalice"],
    "pentacles": ["a gold coin", "a pentacle disc"],
    "swords": ["a sword", "a dagger"],
    "wands": ["a wooden staff", "a wand"],
}
UMBRALES = (0.5, 0.6, 0.7, 0.8, 0.9)
LADO = 960


def filas_validacion():
    """Mismo filtro y orden que afinar.cargar_validacion."""
    out = []
    with open(RAIZ / "validacion_hf/etiquetas_validacion.csv", encoding="utf-8") as f:
        for x in csv.DictReader(f):
            corte = x["card_id"].split("_of_")[0] in {"page", "knight", "queen", "king"}
            if x["mazo"] == "golden-dawn-iniciatico" and corte:
                continue
            out.append((x["mazo"], x["card_id"], RAIZ / "validacion_hf" / x["archivo"]))
    return out


def filas_fotos():
    """Mismo filtro y orden que afinar.cargar_fotos."""
    out = []
    with open(RAIZ / "fotos_reales/etiquetas.csv", encoding="utf-8") as f:
        for x in csv.DictReader(f):
            if x["card_id"]:
                out.append((x["mazo"], x["card_id"], RAIZ / "fotos_reales/recortes" / x["archivo"]))
    return out


def filas_referencia():
    return [
        (x["mazo"], x["card_id"], Path(x["ruta"]))
        for x in leer_catalogo()
        if x["mazo"] not in RESERVADOS
    ]


def contar(det, q, ruta):
    """(4 palos × umbrales) conteos de una carta."""
    im = Image.open(ruta).convert("RGB")
    f = LADO / max(im.size)
    im = im.resize((round(im.width * f), round(im.height * f)), Image.BICUBIC)
    ancho, alto = im.width / LADO, im.height / LADO  # la carta dentro del cuadrado
    cajas, emb, feats, _ = det.mapa(im)
    texto = det.puntaje_texto(feats, q)  # (cajas, 8)
    area = cajas[:, 2] * cajas[:, 3] / (ancho * alto)
    dentro = (cajas[:, 0] < ancho) & (cajas[:, 1] < alto)
    xyxy = torch.cat([cajas[:, :2] - cajas[:, 2:] / 2, cajas[:, :2] + cajas[:, 2:] / 2], 1)
    emb = emb.float().cpu()
    K = np.zeros((len(PALOS), len(UMBRALES)), "int16")
    for p in range(len(PALOS)):
        s = texto[:, 2 * p : 2 * p + 2].max(1).values
        apto = dentro & (area > 0.002) & (area < 0.2)
        if not apto.any():
            continue
        ej = int(torch.where(apto, s, torch.tensor(-1.0)).argmax())
        sim = emb @ emb[ej]
        parecido = dentro & (area > area[ej] / 3) & (area < area[ej] * 3)
        for u, um in enumerate(UMBRALES):
            sel = parecido & (sim > um)
            if sel.any():
                K[p, u] = len(nms(xyxy[sel], sim[sel], 0.3))
    return K


def main():
    det = Detector()
    frases = [c for p in PALOS for c in CONSULTAS[p]]
    q = det.textos(frases)
    for nombre, filas in (
        ("fotos", filas_fotos()),
        ("validacion", filas_validacion()),
        ("referencia", filas_referencia()),
    ):
        K = np.stack([contar(det, q, r) for _, _, r in filas])
        np.savez(
            RAIZ / "afinado" / f"conteos_{nombre}.npz",
            K=K,
            mazo=np.array([m for m, _, _ in filas]),
            carta=np.array([c for _, c, _ in filas]),
            umbrales=np.array(UMBRALES),
        )
        print(f"{nombre}: {len(filas)} cartas", flush=True)


if __name__ == "__main__":
    main()
