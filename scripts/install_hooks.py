"""Instala el hook de pre-commit que ejecuta check.bat antes de cada commit."""

from pathlib import Path

HOOK = """#!/bin/sh
# Hook generado por scripts/install_hooks.py: aborta el commit si check.bat falla.
cmd.exe /c check.bat
"""


def main() -> None:
    raiz = Path(__file__).resolve().parent.parent
    hooks = raiz / ".git" / "hooks"
    if not hooks.is_dir():
        print("[FALLO] No hay repositorio git aqui.")
        raise SystemExit(1)
    destino = hooks / "pre-commit"
    destino.write_text(HOOK, encoding="utf-8", newline="\n")
    print(f"[OK] Hook instalado en {destino}")


if __name__ == "__main__":
    main()
