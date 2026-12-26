"""Arma ``app/src/main/assets/seed_academia.json`` con las notas «Según la
academia», redactadas a partir del material del curso.

El material es privado: las notas viven fuera del repositorio (por defecto en
``C:/dev/arcanapp_corpus/academia/notas``, un ``<cardId>.json`` por carta) y el
archivo generado está en ``.gitignore``, así que solo viaja dentro del APK.

Uso, desde corpus_pipeline:

    python -m fuentes.cargar_academia [carpeta_de_notas]
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
ASSETS = RAIZ / "app" / "src" / "main" / "assets"
DESTINO = ASSETS / "seed_academia.json"
NOTAS = Path("C:/dev/arcanapp_corpus/academia/notas")

# Lo que no puede colarse en una nota publicada en la app.
PROHIBIDO = [
    (re.compile(r"\b\d{3}[ -]?\d{3}[ -]?\d{4}\b"), "número de teléfono"),
    (re.compile(r"[\w.+-]+@[\w-]+\.\w+"), "correo"),
    (re.compile(r"\b(minuto|min\.)\s*\d", re.I), "cita de minuto"),
    (re.compile(r"\bclase\s+\d+\b", re.I), "cita de número de clase"),
    (re.compile(r"\b(vos|tenés|podés|sabés|querés|mirá)\b", re.I), "voseo"),
]


def ids_validos() -> set[str]:
    ids = set()
    for nombre in ("seed_knowledge.json", "seed_minors.json"):
        ids |= {f["cardId"] for f in json.loads((ASSETS / nombre).read_text(encoding="utf-8"))}
    return ids


def validar(nota: dict, validos: set[str]) -> list[str]:
    errores = []
    card = nota.get("cardId")
    if card not in validos:
        errores.append(f"cardId desconocido: {card!r}")
    parrafos = nota.get("classNotes")
    if (
        not isinstance(parrafos, list)
        or not parrafos
        or not all(isinstance(p, str) and p.strip() for p in parrafos)
    ):
        errores.append(f"{card}: classNotes debe ser una lista de párrafos no vacíos")
        return errores
    for p in parrafos:
        for patron, motivo in PROHIBIDO:
            if patron.search(p):
                errores.append(f"{card}: contiene {motivo}: {patron.search(p).group(0)!r}")
    return errores


def cargar(carpeta: Path, validos: set[str]) -> list[dict]:
    notas, errores = [], []
    for archivo in sorted(carpeta.glob("*.json")):
        nota = json.loads(archivo.read_text(encoding="utf-8"))
        if nota.get("cardId") != archivo.stem:
            errores.append(f"{archivo.name}: cardId {nota.get('cardId')!r} no coincide")
        errores += validar(nota, validos)
        notas.append({"cardId": nota["cardId"], "classNotes": nota["classNotes"]})
    if errores:
        raise ValueError("\n".join(errores))
    return notas


def main(argv: list[str]) -> int:
    carpeta = Path(argv[0]) if argv else NOTAS
    if not carpeta.is_dir():
        print(f"[AVISO] no existe {carpeta}: no se genera {DESTINO.name}")
        return 0
    notas = cargar(carpeta, ids_validos())
    DESTINO.write_text(
        json.dumps(notas, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n"
    )
    print(f"[OK] {len(notas)} notas de la academia -> {DESTINO}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
