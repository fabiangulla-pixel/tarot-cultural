"""Escribe la referencia que compara el bicúbico de Pillow con PilBicubic.kt.

Dos casos sintéticos (una fórmula por píxel, sin decodificar JPEG): una
reducción de 413 x 701 a 97 x 161 y una ampliación de 61 x 89 a 97 x 161.
Cada línea del archivo es un caso: los bytes RGB en hexadecimal.

Uso:
    python referencia_bicubico.py
"""

from pathlib import Path

import numpy as np
from PIL import Image

CASOS = [((413, 701), (97, 161)), ((61, 89), (97, 161))]
SALIDA = Path(__file__).resolve().parents[2] / "app/src/test/resources/vision/bicubico_ref.txt"


def imagen(ancho, alto):
    """Misma fórmula que PilBicubicTest.kt: bordes duros y degradados."""
    y, x = np.mgrid[0:alto, 0:ancho]
    r = (x * 7 + y * 3) % 256
    g = ((x // 9 + y // 13) % 2) * 255
    b = (x * y) % 256
    return np.stack([r, g, b], -1).astype("uint8")


def caso(origen, destino):
    im = Image.fromarray(imagen(*origen)).resize(destino, Image.BICUBIC)
    return np.asarray(im).tobytes().hex()


if __name__ == "__main__":
    SALIDA.write_text("\n".join(caso(o, d) for o, d in CASOS) + "\n", encoding="utf-8")
