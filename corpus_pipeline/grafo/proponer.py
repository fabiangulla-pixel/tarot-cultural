"""Propone relaciones a partir de los fragmentos del corpus, SIN publicarlas.

Lee el índice RAG (``rag.sqlite``, tabla ``docs``) y propone
``comentadas_juntas`` entre dos cartas cuando un mismo fragmento las menciona
(solo fragmentos con 2 a 4 cartas: una diapositiva con los 22 mayores no dice
nada de cada par). Cada propuesta lleva su fragmento como evidencia, con la
marca de tiempo como localizador, y nace con ``status: "propuesta"``.

El material de las clases es privado: los fragmentos se marcan
``rights: "privado"`` y el archivo de salida va por defecto FUERA del
repositorio. ``grafo.construir`` rechaza cualquier afirmación que cite material
privado, así que una propuesta nunca llega sola al grafo publicado: alguien
debe revisarla, cambiar su estado y, si se quiere publicar, respaldarla con
una fuente pública.

Uso, desde corpus_pipeline:

    python -m grafo.proponer [ruta/rag.sqlite] [ruta/salida.json]
"""

from __future__ import annotations

import itertools
import json
import sqlite3
import sys
from collections import defaultdict
from pathlib import Path

from .modelo import SCHEMA_VERSION

RAG = Path("C:/dev/arcanapp_corpus/rag.sqlite")
SALIDA = Path("C:/dev/arcanapp_corpus/grafo/propuestas.json")
MAX_CARTAS = 4


def marca(ms: int | None) -> str | None:
    if ms is None:
        return None
    s = ms // 1000
    return (
        f"{s // 3600}:{s % 3600 // 60:02d}:{s % 60:02d}" if s >= 3600 else f"{s // 60}:{s % 60:02d}"
    )


def proponer(filas: list[tuple[str, str, int | None, list[str]]]) -> dict:
    """filas: (id_fragmento, clase, inicio_ms, cartas). Devuelve un grafo de propuestas."""
    evidencias: dict[tuple[str, str], list[dict]] = defaultdict(list)
    nodos: dict[str, dict] = {}
    for fid, clase, inicio, cartas in filas:
        cartas = sorted(set(cartas))
        if not 2 <= len(cartas) <= MAX_CARTAS:
            continue
        nid = "fragment:" + "".join(c if c.isalnum() else "_" for c in fid.lower())
        nodos[nid] = {
            "id": nid,
            "type": "fragment",
            "label": f"Clase {clase}" + (f", {marca(inicio)}" if inicio is not None else ""),
            "rights": "privado",
        }
        for a, b in itertools.combinations(cartas, 2):
            evidencias[(a, b)].append({"work": nid, "locator": marca(inicio)})
    afirmaciones = [
        {
            "id": f"corpus:comentadas_juntas:card:{a}->card:{b}",
            "type": "comentadas_juntas",
            "from": f"card:{a}",
            "to": f"card:{b}",
            "directed": False,
            "tradition": None,
            "deck": None,
            "evidence": ev,
            "status": "propuesta",
            "origin": "inferencia",
            "version": 1,
            "note": f"{len(ev)} fragmento(s) las mencionan juntas; no dice qué relación las une.",
        }
        for (a, b), ev in sorted(evidencias.items(), key=lambda kv: -len(kv[1]))
    ]
    return {
        "schemaVersion": SCHEMA_VERSION,
        "generatedBy": "corpus_pipeline/grafo/proponer.py",
        "nodes": sorted(nodos.values(), key=lambda n: n["id"]),
        "assertions": afirmaciones,
    }


def leer_rag(ruta: Path) -> list[tuple[str, str, int | None, list[str]]]:
    con = sqlite3.connect(f"file:{ruta}?mode=ro", uri=True)
    try:
        return [
            (fid, clase, inicio, json.loads(arcanos or "[]"))
            for fid, clase, inicio, arcanos in con.execute(
                "select id, clase, inicio_ms, arcanos from docs"
            )
        ]
    finally:
        con.close()


def main(argv: list[str]) -> int:
    rag = Path(argv[0]) if argv else RAG
    salida = Path(argv[1]) if len(argv) > 1 else SALIDA
    if not rag.exists():
        print(f"[AVISO] no existe {rag}: nada que proponer")
        return 0
    grafo = proponer(leer_rag(rag))
    salida.parent.mkdir(parents=True, exist_ok=True)
    salida.write_text(json.dumps(grafo, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"[OK] {len(grafo['assertions'])} propuestas (sin publicar) -> {salida}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
