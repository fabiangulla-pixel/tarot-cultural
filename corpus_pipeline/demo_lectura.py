"""Demo de lectura en el PC: simula la salida de la app antes de empaquetar.

Uso:
    python demo_lectura.py "El Loco"                      # ficha individual
    python demo_lectura.py "El Loco" "La Torre" "La Estrella"   # narrativa

Acepta nombres en español, inglés, francés o italiano (mismo normalizador
que la app). Lee la misma base semilla que usará la app Android.
"""

import argparse
import json
import sys
from pathlib import Path

from arcanos import INDICE_ALIAS, plegar
from lexico import NUMERO_POR_ARCANO
from narrador import construir_narrativa

RUTA_SEMILLA = Path(__file__).resolve().parent.parent / ("app/src/main/assets/seed_knowledge.json")


def cargar_fichas() -> dict[str, dict]:
    datos = json.loads(RUTA_SEMILLA.read_text(encoding="utf-8"))
    return {f["cardId"]: f for f in datos}


def imprimir_ficha(ficha: dict) -> None:
    numero = NUMERO_POR_ARCANO.get(ficha["cardId"], "?")
    print("=" * 70)
    print(f"{ficha['canonicalName']}  (Arcano {numero})")
    otros = " · ".join(ficha.get("alternativeNames", []))
    if otros:
        print(f"También: {otros}")
    print("=" * 70)
    print(f"\n{ficha['longDescription']}\n")
    secciones = [
        ("Símbolos", " · ".join(ficha.get("symbolicKeywords", []))),
        ("Historia cultural", "\n  - ".join(ficha.get("historicalContexts", []))),
        ("Tradición pictórica", "\n  - ".join(ficha.get("pictorialContexts", []))),
        ("Ecos literarios", "\n  - ".join(ficha.get("literaryContexts", []))),
        ("Contexto social", "\n  - ".join(ficha.get("socialContexts", []))),
        ("Resumen interpretativo", ficha.get("academicSummary", "")),
        ("Fuentes", ", ".join(ficha.get("sourceSegments", []))),
    ]
    for titulo, contenido in secciones:
        if contenido:
            print(f"[{titulo}]")
            print(f"  {'- ' if chr(10) in contenido else ''}{contenido}\n")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cartas", nargs="+", help="nombres de cartas (cualquier idioma)")
    args = parser.parse_args()

    fichas_por_id = cargar_fichas()
    seleccion = []
    for nombre in args.cartas:
        card_id = INDICE_ALIAS.get(plegar(nombre))
        if not card_id:
            print(f"[FALLO] No reconozco la carta: {nombre!r}")
            return 1
        seleccion.append(fichas_por_id[card_id])

    for ficha in seleccion:
        imprimir_ficha(ficha)

    if len(seleccion) >= 2:
        n = construir_narrativa(seleccion)
        print("#" * 70)
        print("NARRATIVA RELACIONAL (lo que generará la app con estas cartas)")
        print("#" * 70)
        print(f"\nTítulo:  {n['titulo']}")
        print(f"Resumen: {n['resumen']}")
        print(f"Temas conectivos: {', '.join(n['temas_conectivos'])}\n")
        print(n["narrativa"])

    return 0


if __name__ == "__main__":
    sys.exit(main())
