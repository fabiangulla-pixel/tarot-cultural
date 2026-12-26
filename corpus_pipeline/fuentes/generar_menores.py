"""Genera app/src/main/assets/seed_minors.json: las fichas de los 56 menores.

Combina dos capas editables:
- ``menores_es.py``: lo propio de cada carta (escena, motivos, claves, ganchos),
  redactado en español a partir de las descripciones de la imagen de Waite
  (*The Pictorial Key to the Tarot*, 1910-1911, dominio público);
- ``capa_palos.py``: lo común a cada palo y a cada tipo de carta (origen
  histórico, tradición pictórica, Marsella);
- ``capa_esoterica.py``: mitología, correspondencias de la Golden Dawn y lecturas
  externas.

El resultado sigue exactamente el esquema de ``MajorArcanaKnowledge`` (el mismo
de seed_knowledge.json). Uso, desde corpus_pipeline:

    python -m fuentes.generar_menores
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

from arcanos import IDS_MENORES

from .capa_esoterica import capa_menor
from .capa_palos import HISTORIA_TIPO, LITERATURA_COMUN, PALOS, PINTURA_RWS, RANGOS, tipo_de
from .menores_es import MENORES

RAIZ = Path(__file__).resolve().parents[2]
DESTINO = RAIZ / "app" / "src" / "main" / "assets" / "seed_minors.json"

CAMPOS = [
    "cardId", "canonicalName", "alternativeNames", "symbolicKeywords", "visualMotifs",
    "literaryContexts", "pictorialContexts", "historicalContexts", "socialContexts",
    "longDescription", "academicSummary", "narrativeHooks", "sourceSegments",
    "mythologicalContexts", "esotericContexts", "furtherReading",
]  # fmt: skip


def _nombres(rango: str, palo: str) -> tuple[str, list[str]]:
    r, p = RANGOS[rango], PALOS[palo]
    canonico = f"{r['es']} de {p['nombre']}"
    union = p["fr_union"]
    frances = (
        f"{r['fr']} {union}{p['fr']}" if union.endswith("'") else f"{r['fr']} {union} {p['fr']}"
    )
    alternativos = [f"{r['en']} of {p['en']}", frances, f"{r['it']} di {p['it']}"]
    if "es_alt" in r:
        alternativos.append(f"{r['es_alt']} de {p['nombre']}")
    return canonico, alternativos


def ficha(card_id: str) -> dict:
    rango, palo = card_id.split("_of_")
    datos, capa, tipo = MENORES[card_id], PALOS[palo], tipo_de(rango)
    canonico, alternativos = _nombres(rango, palo)

    literatura = list(datos.get("literatura", []))
    if capa.get("literatura"):
        literatura.append(capa["literatura"])
    literatura.append(LITERATURA_COMUN)

    pintura = list(datos.get("pintura", [])) + [PINTURA_RWS[tipo], capa["marsella"]]

    resultado = {
        "cardId": card_id,
        "canonicalName": canonico,
        "alternativeNames": alternativos,
        "symbolicKeywords": list(datos["claves"]),
        "visualMotifs": list(datos["motivos"]),
        "literaryContexts": literatura,
        "pictorialContexts": pintura,
        "historicalContexts": [capa["origen"], HISTORIA_TIPO[tipo], capa["elemento"]],
        "socialContexts": [capa["social"]],
        "longDescription": f"{datos['escena']} {capa['cierre']}",
        "academicSummary": datos["resumen"],
        "narrativeHooks": list(datos["ganchos"]),
        "sourceSegments": ["waite_1911:pictorial_key", f"capa_palo:{palo}", f"capa_tipo:{tipo}"],
        **capa_menor(card_id),
    }
    assert list(resultado) == CAMPOS
    return resultado


def generar() -> list[dict]:
    faltan = [c for c in IDS_MENORES if c not in MENORES]
    if faltan:
        raise ValueError(f"Faltan fichas: {faltan}")
    return [ficha(c) for c in IDS_MENORES]


def serializar(fichas: list[dict]) -> str:
    return json.dumps(fichas, ensure_ascii=False, indent=2) + "\n"


def main() -> int:
    texto = serializar(generar())
    DESTINO.write_text(texto, encoding="utf-8", newline="\n")
    print(f"[OK] 56 fichas -> {DESTINO}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
