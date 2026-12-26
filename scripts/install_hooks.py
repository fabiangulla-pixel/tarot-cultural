"""Instala el hook de pre-commit que corre scripts/check.py --rapido.

Ejecutarlo con el python que tenga ruff (el venv del proyecto):
    C:\\venvs\\arcanapp\\Scripts\\python.exe scripts/install_hooks.py

El hook llama a ese python directamente. NO usa `cmd.exe /c check.bat`: desde
el sh de Git Bash eso termina con éxito sin ejecutar nada y el commit pasa en
falso verde. Tras instalar, el instalador hace una prueba negativa: el
verificador debe FALLAR ante un archivo con errores de ruff.
"""

import subprocess
import sys
import tempfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent

HOOK = """#!/bin/sh
# Generado por scripts/install_hooks.py: aborta el commit si check.py falla.
# Sin lint de Android (--rapido) para que el commit no tarde varios minutos;
# check.bat corre la verificación completa.
exec "{python}" scripts/check.py --rapido
"""


def prueba_negativa() -> bool:
    """ruff debe rechazar código roto con el mismo python que usará el hook."""
    with tempfile.TemporaryDirectory() as tmp:
        roto = Path(tmp) / "roto.py"
        roto.write_text("import os\n", encoding="utf-8")  # F401: import sin usar
        resultado = subprocess.run(
            [sys.executable, "-m", "ruff", "check", "--isolated", "--select", "F", str(roto)],
            capture_output=True,
        )
    return resultado.returncode != 0


def main() -> None:
    hooks = RAIZ / ".git" / "hooks"
    if not hooks.is_dir():
        print("[FALLO] No hay repositorio git aqui.")
        raise SystemExit(1)
    if not prueba_negativa():
        print(f"[FALLO] {sys.executable} no detecta errores con ruff: el hook daria falso verde.")
        raise SystemExit(1)
    destino = hooks / "pre-commit"
    python = Path(sys.executable).as_posix()
    destino.write_text(HOOK.format(python=python), encoding="utf-8", newline="\n")
    print(f"[OK] Hook instalado en {destino} (python: {python})")


if __name__ == "__main__":
    main()
