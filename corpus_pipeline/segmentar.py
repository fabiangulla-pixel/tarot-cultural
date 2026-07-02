"""Segmenta y asigna transcripciones de clases a los arcanos mayores.

Toma los JSON crudos de transcribir.py (o .txt / .srt) y produce el JSON
que la app Android importa en la pantalla Corpus:

    [{"text": "...", "start_ms": 0, "end_ms": 40000, "cards": ["the_fool"]}, ...]

Reglas (las mismas que TranscriptSegmenter.kt en la app):
- agrupa segmentos cortos en ventanas de ~40 s;
- detecta menciones de arcanos por alias multilingüe;
- ventana de arrastre: un bloque sin mención hereda la última carta
  mencionada (hasta 3 bloques).

Uso:
    python segmentar.py salida/clase1.transcripcion.json -o salida/
"""

import argparse
import glob
import json
import re
import sys
from pathlib import Path

from arcanos import cartas_mencionadas

VENTANA_FUSION_MS = 40_000
VENTANA_ARRASTRE = 3


def _bloques_desde_json(contenido: str) -> list[dict]:
    datos = json.loads(contenido)
    return [
        {
            "text": d["text"],
            "start_ms": d.get("start_ms"),
            "end_ms": d.get("end_ms"),
        }
        for d in datos
        if d.get("text", "").strip()
    ]


def _bloques_desde_txt(contenido: str) -> list[dict]:
    parrafos = re.split(r"\r?\n\s*\r?\n", contenido)
    return [
        {"text": " ".join(p.split()), "start_ms": None, "end_ms": None}
        for p in parrafos
        if p.strip()
    ]


def _bloques_desde_srt(contenido: str) -> list[dict]:
    patron = re.compile(
        r"(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})"
    )
    bloques = []
    for trozo in re.split(r"\r?\n\s*\r?\n", contenido):
        m = patron.search(trozo)
        if not m:
            continue
        h1, m1, s1, ms1, h2, m2, s2, ms2 = map(int, m.groups())
        texto = " ".join(linea.strip() for linea in trozo[m.end() :].splitlines() if linea.strip())
        if texto:
            bloques.append(
                {
                    "text": texto,
                    "start_ms": ((h1 * 60 + m1) * 60 + s1) * 1000 + ms1,
                    "end_ms": ((h2 * 60 + m2) * 60 + s2) * 1000 + ms2,
                }
            )
    return bloques


def fusionar_bloques(bloques: list[dict], ventana_ms: int = VENTANA_FUSION_MS) -> list[dict]:
    """Agrupa bloques breves consecutivos en ventanas temporales analizables."""
    if not bloques:
        return []
    resultado = []
    actual = dict(bloques[0])
    for bloque in bloques[1:]:
        if (
            actual["start_ms"] is not None
            and bloque["start_ms"] is not None
            and bloque["start_ms"] - actual["start_ms"] < ventana_ms
        ):
            actual["text"] += " " + bloque["text"]
            actual["end_ms"] = bloque["end_ms"]
        else:
            resultado.append(actual)
            actual = dict(bloque)
    resultado.append(actual)
    return resultado


def asignar_cartas(bloques: list[dict], ventana_arrastre: int = VENTANA_ARRASTRE) -> list[dict]:
    """Asigna a cada bloque las cartas mencionadas, con ventana de arrastre."""
    ultimas: list[str] = []
    sin_mencion = ventana_arrastre + 1
    salida = []
    for bloque in bloques:
        mencionadas = cartas_mencionadas(bloque["text"])
        if mencionadas:
            ultimas = mencionadas
            sin_mencion = 0
        else:
            sin_mencion += 1
        cartas = mencionadas or (ultimas if sin_mencion <= ventana_arrastre else [])
        salida.append({**bloque, "cards": cartas})
    return salida


def procesar(contenido: str, nombre: str) -> list[dict]:
    if nombre.endswith(".json"):
        bloques = _bloques_desde_json(contenido)
    elif nombre.endswith(".srt"):
        bloques = _bloques_desde_srt(contenido)
    else:
        bloques = _bloques_desde_txt(contenido)
    return asignar_cartas(fusionar_bloques(bloques))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("entradas", nargs="+", help="transcripciones (.json/.srt/.txt) o globs")
    parser.add_argument("-o", "--salida", default="salida")
    args = parser.parse_args()

    archivos: list[Path] = []
    for patron in args.entradas:
        expandidos = glob.glob(patron)
        archivos.extend(Path(p) for p in (expandidos or [patron]))

    salida = Path(args.salida)
    salida.mkdir(parents=True, exist_ok=True)

    for archivo in archivos:
        if not archivo.exists():
            print(f"[FALLO] No existe: {archivo}")
            return 1
        segmentos = procesar(archivo.read_text(encoding="utf-8"), archivo.name)
        asignados = sum(1 for s in segmentos if s["cards"])
        destino = salida / (archivo.stem.replace(".transcripcion", "") + ".corpus.json")
        destino.write_text(json.dumps(segmentos, ensure_ascii=False, indent=2), encoding="utf-8")
        print(
            f"[OK] {archivo.name}: {len(segmentos)} segmentos ({asignados} con carta) -> {destino}"
        )

    print("\nImporta los .corpus.json en la app (pantalla Corpus).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
