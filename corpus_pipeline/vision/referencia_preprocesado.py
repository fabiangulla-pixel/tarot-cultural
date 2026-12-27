"""Escribe la referencia que compara el preprocesado de Python con el de Kotlin.

La imagen es sintética (una fórmula por píxel), así que no hay decodificación
de por medio: VisualPreprocessorTest.kt la reconstruye igual.

Uso:
    python referencia_preprocesado.py
"""

from pathlib import Path

import numpy as np
from preprocesado import preparar

ANCHO, ALTO, TAM = 97, 161, 24
MEDIA, DESV = [0.48145466, 0.4578275, 0.40821073], [0.26862954, 0.26130258, 0.27577711]
SALIDA = Path(__file__).resolve().parents[2] / "app/src/test/resources/vision/preprocesado_ref.txt"


def imagen():
    y, x = np.mgrid[0:ALTO, 0:ANCHO]
    r = (x * 7 + y * 3) % 256
    g = (x * x + 2 * y) % 256
    b = (x * y) % 256
    return np.stack([r, g, b], -1).astype("uint8")


if __name__ == "__main__":
    v = preparar(imagen(), TAM, MEDIA, DESV).reshape(-1)
    SALIDA.write_text("\n".join(f"{x:.7f}" for x in v) + "\n", encoding="utf-8")
    print(f"{v.size} valores -> {SALIDA}")
