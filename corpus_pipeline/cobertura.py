"""Mide cuánto material tiene cada uno de los 78 arcanos en el RAG de clases.

Cuenta, por carta, los fragmentos hablados y las diapositivas que la tocan, y
en qué clases aparece. Sirve para decidir qué fichas pueden salir de las
clases y cuáles necesitan otras fuentes.

Uso:
    python cobertura.py --db C:/dev/arcanapp_corpus/rag.sqlite -o cobertura.md
"""

from __future__ import annotations

import argparse
import json
import sqlite3
import sys
from collections import defaultdict
from pathlib import Path

from arcanos import ALIAS_POR_ARCANO, IDS_MAYORES, IDS_MENORES

# Umbrales orientativos para clasificar la cobertura de una ficha
SUFICIENTE = 8  # fragmentos hablados: material para una ficha propia
ESCASO = 1


def medir(con: sqlite3.Connection) -> dict[str, dict]:
    datos: dict[str, dict] = {
        c: {"habla": 0, "diapositivas": 0, "clases": set()} for c in ALIAS_POR_ARCANO
    }
    for tipo, clase, arcanos in con.execute("SELECT tipo, clase, arcanos FROM docs"):
        for a in json.loads(arcanos):
            if a not in datos:
                continue
            datos[a]["habla" if tipo == "habla" else "diapositivas"] += 1
            datos[a]["clases"].add(clase)
    return datos


def nivel(d: dict) -> str:
    if d["habla"] >= SUFICIENTE:
        return "suficiente"
    if d["habla"] >= ESCASO or d["diapositivas"]:
        return "escaso"
    return "sin material"


def informe(datos: dict[str, dict]) -> str:
    def orden_clase(c: str) -> int:
        return int(c[1:]) if c[1:].isdigit() else 99

    lineas = ["# Cobertura de los 78 arcanos en las clases", ""]
    resumen = defaultdict(lambda: defaultdict(int))
    for grupo, ids in (("Mayores", IDS_MAYORES), ("Menores", IDS_MENORES)):
        for c in ids:
            resumen[grupo][nivel(datos[c])] += 1
    for grupo in ("Mayores", "Menores"):
        r = resumen[grupo]
        total = len(IDS_MAYORES if grupo == "Mayores" else IDS_MENORES)
        lineas.append(
            f"- **{grupo}** ({total}): {r['suficiente']} con material suficiente, "
            f"{r['escaso']} con material escaso, {r['sin material']} sin material."
        )
    lineas += [
        "",
        f"Suficiente = al menos {SUFICIENTE} fragmentos hablados (~45 s cada uno).",
        "",
    ]
    for grupo, ids in (("Mayores", IDS_MAYORES), ("Menores", IDS_MENORES)):
        lineas += [
            f"## {grupo}",
            "",
            "| Carta | Fragmentos hablados | Diapositivas | Clases | Nivel |",
            "|---|---:|---:|---|---|",
        ]
        for c in sorted(ids, key=lambda x: -datos[x]["habla"]):
            d = datos[c]
            clases = ", ".join(sorted(d["clases"], key=orden_clase))
            nombre = ALIAS_POR_ARCANO[c][0]
            lineas.append(
                f"| {nombre} | {d['habla']} | {d['diapositivas']} | {clases} | {nivel(d)} |"
            )
        lineas.append("")
    return "\n".join(lineas)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--db", type=Path, default=Path("C:/dev/arcanapp_corpus/rag.sqlite"))
    parser.add_argument("-o", "--salida", type=Path)
    args = parser.parse_args()
    if not args.db.exists():
        print(f"[FALLO] No existe {args.db}")
        return 1
    texto = informe(medir(sqlite3.connect(args.db)))
    if args.salida:
        args.salida.write_text(texto, encoding="utf-8")
        print(f"[OK] {args.salida}")
    print("\n".join(texto.splitlines()[:6]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
