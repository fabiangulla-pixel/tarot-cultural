"""Añade a seed_knowledge.json (los 22 mayores, redactados a mano) la capa de
mitología, tradición esotérica y lecturas externas de ``capa_esoterica.py``.

Es idempotente: reescribe solo los tres campos de la capa y deja intacto el
resto de cada ficha. Uso, desde corpus_pipeline:

    python -m fuentes.enriquecer_mayores
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

from .capa_esoterica import MAYORES, capa_mayor

RAIZ = Path(__file__).resolve().parents[2]
DESTINO = RAIZ / "app" / "src" / "main" / "assets" / "seed_knowledge.json"


def enriquecer(fichas: list[dict]) -> list[dict]:
    ids = [f["cardId"] for f in fichas]
    if sorted(ids) != sorted(MAYORES):
        raise ValueError(f"La semilla no coincide con la capa: {sorted(set(ids) ^ set(MAYORES))}")
    return [{**f, **capa_mayor(f["cardId"])} for f in fichas]


def serializar(fichas: list[dict]) -> str:
    return json.dumps(fichas, ensure_ascii=False, indent=2) + "\n"


def main() -> int:
    fichas = json.loads(DESTINO.read_text(encoding="utf-8"))
    DESTINO.write_text(serializar(enriquecer(fichas)), encoding="utf-8", newline="\n")
    print(f"[OK] 22 mayores enriquecidos -> {DESTINO}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
