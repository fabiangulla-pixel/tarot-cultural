"""Construye el índice RAG del corpus de clases (transcripción + diapositivas).

Une dos fuentes por clase:
- la transcripción de Whisper, agrupada en fragmentos de ~45 s;
- las diapositivas descritas por el modelo de visión (solo las de contenido).

Cada fragmento hablado queda ligado a la diapositiva que estaba en pantalla
(mayor solape temporal) y hereda sus arcanos: así lo que se dice y lo que se
muestra quedan unidos. Todo va a una base SQLite con:
- FTS5 (búsqueda por palabras, BM25);
- embeddings multilingual-e5-large normalizados (búsqueda por significado).

Costo de IA: $0 (embeddings locales, sin red).

Uso:
    python indexar_rag.py --corpus C:/dev/arcanapp_corpus
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sqlite3
import sys
from pathlib import Path

from arcanos import cartas_mencionadas

MODELO_EMB = "intfloat/multilingual-e5-large"
VENTANA_MS = 45_000
# Una diapositiva con más cartas que esto es panorámica (p. ej. las 22 mayores):
# no contagia sus arcanos a lo que se dice mientras está en pantalla.
MAX_ARCANOS_HEREDABLES = 3

# Ruido que el modelo de visión copia de la pantalla y no es contenido.
_RUIDO = re.compile(
    r"\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}|app\.zoom\.us est[aá] compartiendo tu pantalla"
    r"|Dejar de compartir|Ocultar",
    re.IGNORECASE,
)


def clase_de(nombre: str) -> str:
    """'Tarot_s10.transcripcion' -> 's10'."""
    m = re.search(r"s(\d+)", nombre)
    return f"s{m.group(1)}" if m else nombre


def mmss(ms: int | None) -> str:
    if ms is None:
        return "?"
    s = ms // 1000
    return (
        f"{s // 3600}:{s % 3600 // 60:02d}:{s % 60:02d}" if s >= 3600 else f"{s // 60}:{s % 60:02d}"
    )


def fragmentar(segmentos: list[dict], ventana_ms: int = VENTANA_MS) -> list[dict]:
    """Agrupa segmentos de Whisper en ventanas; el último segmento se repite
    al inicio de la siguiente para no cortar ideas en seco."""
    fragmentos: list[dict] = []
    actual: list[dict] = []
    for seg in segmentos:
        if not seg.get("text", "").strip():
            continue
        actual.append(seg)
        if actual[-1]["end_ms"] - actual[0]["start_ms"] >= ventana_ms:
            fragmentos.append(_cerrar(actual))
            actual = [actual[-1]]
    if actual and (not fragmentos or actual[-1]["end_ms"] > fragmentos[-1]["fin_ms"]):
        fragmentos.append(_cerrar(actual))
    return fragmentos


def _cerrar(segs: list[dict]) -> dict:
    return {
        "inicio_ms": segs[0]["start_ms"],
        "fin_ms": segs[-1]["end_ms"],
        "texto": " ".join(s["text"].strip() for s in segs),
    }


def diapositiva_en_pantalla(inicio: int, fin: int, diapositivas: list[dict]) -> dict | None:
    mejor, solape_max = None, 0
    for d in diapositivas:
        a, b = d["inicio_ms"], d.get("fin_ms") or d["inicio_ms"]
        solape = min(fin, b) - max(inicio, a)
        if solape > solape_max:
            mejor, solape_max = d, solape
    return mejor


def texto_diapositiva(d: dict) -> str:
    partes = [d.get("titulo", ""), _RUIDO.sub("", d.get("texto_visible", ""))]
    for o in d.get("obras", []):
        trozo = "; ".join(
            x for x in (o.get("rotulo"), o.get("baraja_o_autor"), o.get("epoca")) if x
        )
        if trozo:
            partes.append(trozo)
    partes.append(d.get("descripcion_visual", ""))
    return " | ".join(" ".join(p.split()) for p in partes if p and p.strip())


def recolectar(corpus: Path) -> list[dict]:
    docs: list[dict] = []
    diapos_por_clase: dict[str, list[dict]] = {}
    for f in sorted((corpus / "diapositivas").glob("*/descripciones.json")):
        clase = clase_de(f.parent.name)
        todas = json.loads(f.read_text(encoding="utf-8"))
        contenido = [d for d in todas if d.get("tipo") == "contenido"]
        diapos_por_clase[clase] = contenido
        for d in contenido:
            docs.append(
                {
                    "id": d["id"],
                    "tipo": "diapositiva",
                    "clase": clase,
                    "inicio_ms": d["inicio_ms"],
                    "fin_ms": d.get("fin_ms"),
                    "texto": texto_diapositiva(d),
                    "arcanos": d.get("arcanos_ids", []),
                    "diapositiva": f"{f.parent.name}/{d['archivo']}",
                }
            )

    for f in sorted((corpus / "transcripciones").glob("*.transcripcion.json")):
        clase = clase_de(f.stem)
        segmentos = json.loads(f.read_text(encoding="utf-8"))
        video = f.name.split(".")[0]
        for i, frag in enumerate(fragmentar(segmentos), start=1):
            d = diapositiva_en_pantalla(
                frag["inicio_ms"], frag["fin_ms"], diapos_por_clase.get(clase, [])
            )
            # en lo hablado, "el mundo" o "la luna" solo cuentan si se habla de cartas
            arcanos = cartas_mencionadas(frag["texto"], aceptar_ambiguos=False)
            heredables = (d or {}).get("arcanos_ids", [])
            if len(heredables) > MAX_ARCANOS_HEREDABLES:
                heredables = []
            for a in heredables:
                if a not in arcanos:
                    arcanos.append(a)
            docs.append(
                {
                    "id": f"{video}#t{i:04d}",
                    "tipo": "habla",
                    "clase": clase,
                    "inicio_ms": frag["inicio_ms"],
                    "fin_ms": frag["fin_ms"],
                    "texto": frag["texto"],
                    "arcanos": arcanos,
                    "diapositiva": f"{video}/{d['archivo']}" if d else None,
                }
            )
    return docs


def embeber(textos: list[str], prefijo: str):
    os.environ.setdefault("HF_HUB_OFFLINE", "1")  # el modelo ya está en caché; no tocar la red
    from sentence_transformers import SentenceTransformer

    modelo = SentenceTransformer(MODELO_EMB)
    return modelo.encode(
        [f"{prefijo}: {t}" for t in textos],
        batch_size=16,
        normalize_embeddings=True,
        show_progress_bar=True,
        convert_to_numpy=True,
    ).astype("float16")


def construir(corpus: Path, destino: Path) -> int:
    docs = recolectar(corpus)
    if not docs:
        print("[FALLO] No hay transcripciones ni descripciones en el corpus.")
        return 0
    vectores = embeber([d["texto"] for d in docs], "passage")

    tmp = destino.with_suffix(".tmp")
    tmp.unlink(missing_ok=True)
    con = sqlite3.connect(tmp)
    con.executescript(
        """
        CREATE TABLE docs (
            rowid INTEGER PRIMARY KEY, id TEXT UNIQUE, tipo TEXT, clase TEXT,
            inicio_ms INTEGER, fin_ms INTEGER, texto TEXT, arcanos TEXT,
            diapositiva TEXT, emb BLOB
        );
        CREATE VIRTUAL TABLE docs_fts USING fts5(texto, content='docs', content_rowid='rowid',
            tokenize='unicode61 remove_diacritics 2');
        CREATE TABLE meta (clave TEXT PRIMARY KEY, valor TEXT);
        """
    )
    con.executemany(
        "INSERT INTO docs (id, tipo, clase, inicio_ms, fin_ms, texto, arcanos, diapositiva, emb)"
        " VALUES (?,?,?,?,?,?,?,?,?)",
        [
            (
                d["id"],
                d["tipo"],
                d["clase"],
                d["inicio_ms"],
                d["fin_ms"],
                d["texto"],
                json.dumps(d["arcanos"]),
                d["diapositiva"],
                v.tobytes(),
            )
            for d, v in zip(docs, vectores, strict=True)
        ],
    )
    con.execute("INSERT INTO docs_fts(docs_fts) VALUES ('rebuild')")
    con.executemany(
        "INSERT INTO meta VALUES (?,?)",
        [
            ("modelo_emb", MODELO_EMB),
            ("dimension", str(vectores.shape[1])),
            ("corpus", str(corpus)),
        ],
    )
    con.commit()
    con.close()
    tmp.replace(destino)
    return len(docs)


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawTextHelpFormatter
    )
    parser.add_argument("--corpus", type=Path, required=True)
    parser.add_argument("--db", type=Path, help="por defecto <corpus>/rag.sqlite")
    args = parser.parse_args()
    destino = args.db or args.corpus / "rag.sqlite"
    n = construir(args.corpus, destino)
    if not n:
        return 1
    con = sqlite3.connect(destino)
    por_tipo = dict(con.execute("SELECT tipo, COUNT(*) FROM docs GROUP BY tipo").fetchall())
    print(f"[OK] {n} documentos indexados en {destino}: {por_tipo}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
