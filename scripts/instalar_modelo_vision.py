"""Copia el modelo de visión a los assets de la app y verifica su huella.

El modelo (96 MB) no se versiona: vive en C:\\dev\\arcanapp_vision. La huella
esperada está en app/src/main/assets/vision/clases.json, que sí se versiona.
Sin el modelo la app compila igual y solo lee el rótulo de la carta.

Uso:
    python scripts/instalar_modelo_vision.py [ruta_del_modelo.onnx]
"""

import hashlib
import json
import shutil
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
ASSETS = RAIZ / "app/src/main/assets/vision"
ORIGEN = Path(r"C:/dev/arcanapp_vision/codex_vision/menores_pesos.onnx")


def huella(ruta):
    h = hashlib.sha256()
    with open(ruta, "rb") as f:
        for bloque in iter(lambda: f.read(1 << 20), b""):
            h.update(bloque)
    return h.hexdigest().upper()


def main():
    origen = Path(sys.argv[1]) if len(sys.argv) > 1 else ORIGEN
    spec = json.loads((ASSETS / "clases.json").read_text(encoding="utf-8"))
    if not origen.is_file():
        sys.exit(f"[FALLO] no existe {origen}")
    if huella(origen) != spec["sha256"]:
        sys.exit("[FALLO] el modelo no coincide con la huella de clases.json")
    destino = ASSETS / spec["modelo"]
    shutil.copyfile(origen, destino)
    if huella(destino) != spec["sha256"]:
        sys.exit("[FALLO] la copia quedó distinta del original")
    print(f"[OK] {destino} ({destino.stat().st_size / 1e6:.1f} MB)")


if __name__ == "__main__":
    main()
