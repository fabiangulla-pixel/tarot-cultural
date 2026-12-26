"""Comprueba que cada enlace de capa_esoterica.REFERENCIAS responde 200.

Usa curl (en este equipo el TLS de Python falla por el antivirus) y espera
entre consultas para no disparar el límite de Wikipedia. No corre en CI: los
enlaces dependen de la red. Uso, desde corpus_pipeline:

    python -m fuentes.verificar_enlaces
"""

from __future__ import annotations

import subprocess
import sys
import time

from .capa_esoterica import REFERENCIAS

AGENTE = "ArcanApp-verificador-de-enlaces/1.0"


def estado(url: str) -> str:
    salida = subprocess.run(
        ["curl", "-s", "-o", "NUL" if sys.platform == "win32" else "/dev/null",
         "-L", "-w", "%{http_code}", "-A", AGENTE, "--max-time", "30", url],
        capture_output=True, text=True, check=False,
    )  # fmt: skip
    return salida.stdout.strip() or "sin respuesta"


def main() -> int:
    fallos = 0
    for clave, (_, url) in REFERENCIAS.items():
        if not url:
            continue
        codigo = estado(url)
        marca = "[OK]" if codigo == "200" else "[FALLO]"
        fallos += codigo != "200"
        print(f"{marca} {codigo} {clave} {url}")
        time.sleep(1.5)
    print(f"{fallos} enlaces con problemas")
    return 1 if fallos else 0


if __name__ == "__main__":
    sys.exit(main())
