"""Consulta el RAG de las clases: búsqueda híbrida + respuesta citada opcional.

Combina BM25 (FTS5, palabras exactas: nombres propios, barajas) con similitud
de embeddings (significado) mediante fusión por rangos recíprocos (RRF).
Con --responder, un modelo LOCAL de Ollama redacta una respuesta usando SOLO
la evidencia recuperada y citando [clase minuto]; si no hay evidencia, lo dice.

Costo de IA: $0 (todo local).

Uso:
    python consultar.py "¿de dónde viene la iconografía de la Torre?"
    python consultar.py "Visconti-Sforza" --arcano the_sun -k 5
    python consultar.py "qué se dijo de la Rueda de la Fortuna" --responder
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sqlite3
import sys
from functools import lru_cache
from pathlib import Path

import numpy as np
from indexar_rag import MODELO_EMB, mmss

DB_POR_DEFECTO = Path("C:/dev/arcanapp_corpus/rag.sqlite")
K_RRF = 60
_ORIGEN = {"diapositiva": "diapositiva", "habla": "lo dicho en clase"}


@lru_cache(maxsize=1)
def _modelo():
    os.environ.setdefault("HF_HUB_OFFLINE", "1")
    from sentence_transformers import SentenceTransformer

    return SentenceTransformer(MODELO_EMB)


def _consulta_fts(pregunta: str) -> str:
    palabras = [p for p in re.findall(r"\w+", pregunta.lower()) if len(p) > 2]
    return " OR ".join(f'"{p}"' for p in palabras)


def buscar(
    con: sqlite3.Connection,
    pregunta: str,
    k: int = 8,
    arcano: str | None = None,
    tipo: str | None = None,
) -> list[dict]:
    filas = con.execute(
        "SELECT rowid, id, tipo, clase, inicio_ms, fin_ms, texto, arcanos, diapositiva, emb"
        " FROM docs"
    ).fetchall()
    docs = {
        f[0]: {
            "rowid": f[0],
            "id": f[1],
            "tipo": f[2],
            "clase": f[3],
            "inicio_ms": f[4],
            "fin_ms": f[5],
            "texto": f[6],
            "arcanos": json.loads(f[7]),
            "diapositiva": f[8],
        }
        for f in filas
    }
    validos = {
        r
        for r, d in docs.items()
        if (arcano is None or arcano in d["arcanos"]) and (tipo is None or d["tipo"] == tipo)
    }
    if not validos:
        return []

    # 1) por significado
    matriz = np.frombuffer(b"".join(f[9] for f in filas), dtype=np.float16).reshape(len(filas), -1)
    q = _modelo().encode([f"query: {pregunta}"], normalize_embeddings=True)[0].astype(np.float32)
    sims = matriz.astype(np.float32) @ q
    orden_sem = [filas[i][0] for i in np.argsort(-sims) if filas[i][0] in validos][:50]

    # 2) por palabras
    orden_lex: list[int] = []
    consulta = _consulta_fts(pregunta)
    if consulta:
        for (rowid,) in con.execute(
            "SELECT rowid FROM docs_fts WHERE docs_fts MATCH ? ORDER BY bm25(docs_fts) LIMIT 200",
            (consulta,),
        ):
            if rowid in validos:
                orden_lex.append(rowid)
                if len(orden_lex) >= 50:
                    break

    puntaje: dict[int, float] = {}
    for orden in (orden_sem, orden_lex):
        for pos, rowid in enumerate(orden):
            puntaje[rowid] = puntaje.get(rowid, 0.0) + 1.0 / (K_RRF + pos + 1)
    mejores = sorted(puntaje, key=puntaje.get, reverse=True)[:k]
    return [{**docs[r], "puntaje": round(puntaje[r], 4)} for r in mejores]


def cita(d: dict) -> str:
    return f"[{d['clase']} {mmss(d['inicio_ms'])}]"


def citas_invalidas(respuesta: str, evidencia: list[dict]) -> list[str]:
    """Citas [clase minuto] de la respuesta que no corresponden a ninguna evidencia."""
    validas = {cita(d) for d in evidencia}
    return [c for c in dict.fromkeys(re.findall(r"\[s\d+ [\d:]+\]", respuesta)) if c not in validas]


def responder(pregunta: str, evidencia: list[dict], modelo: str) -> str:
    import requests

    if not evidencia:
        return "No hay evidencia en las clases para responder esto."
    bloques = "\n\n".join(f"{cita(d)} ({_ORIGEN[d['tipo']]}): {d['texto']}" for d in evidencia)
    instrucciones = (
        "Responde en español a la pregunta usando EXCLUSIVAMENTE la evidencia de las clases. "
        "Después de cada afirmación pon la cita entre corchetes tal como aparece, "
        "p. ej. [s1 63:10]. "
        "Si la evidencia no alcanza, dilo explícitamente. "
        "No agregues datos que no estén en la evidencia. "
        "Las descripciones visuales de diapositivas son automáticas: úsalas con cautela.\n\n"
        f"EVIDENCIA:\n{bloques}\n\nPREGUNTA: {pregunta}"
    )
    r = requests.post(
        "http://localhost:11434/api/chat",
        json={
            "model": modelo,
            "stream": False,
            "think": False,
            "options": {"temperature": 0.2, "num_ctx": 16384},
            "messages": [{"role": "user", "content": instrucciones}],
        },
        timeout=600,
    )
    r.raise_for_status()
    texto = r.json()["message"]["content"].strip()
    malas = citas_invalidas(texto, evidencia)
    if malas:
        texto += (
            f"\n\n[AVISO] Citas que no coinciden con la evidencia recuperada: {', '.join(malas)}."
            " Verificar antes de usar."
        )
    return texto


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawTextHelpFormatter
    )
    parser.add_argument("pregunta")
    parser.add_argument("--db", type=Path, default=DB_POR_DEFECTO)
    parser.add_argument("-k", type=int, default=8)
    parser.add_argument("--arcano", help="filtrar por id canónico (the_tower, ace_of_cups…)")
    parser.add_argument("--tipo", choices=["habla", "diapositiva"])
    parser.add_argument("--responder", action="store_true", help="redactar respuesta citada")
    parser.add_argument("--modelo", default="qwen3.5:9b")
    args = parser.parse_args()

    if not args.db.exists():
        print(f"[FALLO] No existe {args.db}: corre primero indexar_rag.py")
        return 1
    con = sqlite3.connect(args.db)
    evidencia = buscar(con, args.pregunta, args.k, args.arcano, args.tipo)
    for d in evidencia:
        print(f"{cita(d)} {d['tipo']:<11} {d['id']}  arcanos={d['arcanos']}")
        print(f"    {d['texto'][:300]}")
        if d["diapositiva"]:
            print(f"    diapositiva: {d['diapositiva']}")
    if args.responder:
        print("\n=== Respuesta (modelo local, solo con la evidencia de arriba) ===")
        print(responder(args.pregunta, evidencia, args.modelo))
    return 0


if __name__ == "__main__":
    sys.exit(main())
