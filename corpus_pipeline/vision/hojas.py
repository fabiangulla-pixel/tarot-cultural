"""Hojas de contactos para revisar etiquetas a ojo: miniaturas con su card_id.

Uso:
    python hojas.py --catalogo catalogo.csv --imagenes CARPETA --mazo dodal --salida hojas/
"""

import argparse
import csv
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ANCHO, ALTO, COLUMNAS = 150, 255, 8


def hoja(filas, raiz, salida, titulo):
    fuente = ImageFont.load_default(13)
    n_filas = (len(filas) + COLUMNAS - 1) // COLUMNAS
    lienzo = Image.new("RGB", (COLUMNAS * ANCHO, n_filas * (ALTO + 30) + 24), "white")
    d = ImageDraw.Draw(lienzo)
    d.text((6, 4), titulo, fill="black", font=fuente)
    for i, f in enumerate(filas):
        x, y = (i % COLUMNAS) * ANCHO, 24 + (i // COLUMNAS) * (ALTO + 30)
        ruta = Path(raiz) / f["mazo"] / f["archivo"]
        try:
            im = Image.open(ruta).convert("RGB")
            im.thumbnail((ANCHO - 6, ALTO - 6))
            lienzo.paste(im, (x + 3, y + 3))
        except OSError:
            d.text((x + 5, y + 100), "sin imagen", fill="red", font=fuente)
        d.text((x + 3, y + ALTO), (f["card_id"] or "-")[:22], fill="black", font=fuente)
    lienzo.save(salida, quality=85)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--catalogo", required=True)
    p.add_argument("--imagenes", required=True)
    p.add_argument("--mazo", required=True)
    p.add_argument("--salida", required=True)
    p.add_argument("--por_hoja", type=int, default=40)
    a = p.parse_args()
    with open(a.catalogo, encoding="utf-8-sig", newline="") as f:
        filas = [x for x in csv.DictReader(f) if x["mazo"] == a.mazo]
    Path(a.salida).mkdir(parents=True, exist_ok=True)
    for k in range(0, len(filas), a.por_hoja):
        nombre = Path(a.salida) / f"{a.mazo}_{k // a.por_hoja + 1}.jpg"
        hoja(filas[k : k + a.por_hoja], a.imagenes, nombre, f"{a.mazo} {k + 1}-")
        print(nombre)


if __name__ == "__main__":
    main()
