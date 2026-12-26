"""Describe cada diapositiva extraída con un modelo de visión LOCAL (Ollama).

Para cada slide_NNNN.jpg pide una ficha estructurada: tipo de pantalla,
título, texto visible, arcanos que aparecen, obras/barajas citadas con su
rótulo literal y una descripción visual breve. Luego normaliza los arcanos a
los ids canónicos de la app (the_fool, the_sun…) con el mismo catálogo de
alias que usa segmentar.py.

Costo de IA: $0 (modelo local vía Ollama, nada sale del PC).

Uso:
    python describir_diapositivas.py C:/dev/arcanapp_corpus/diapositivas --modelo qwen3.5:9b

Escribe junto a cada diapositivas.json un descripciones.json (se reanuda:
las diapositivas ya descritas no se repiten).
"""

from __future__ import annotations

import argparse
import base64
import json
import sys
import time
from pathlib import Path

import requests
from arcanos import cartas_mencionadas

OLLAMA = "http://localhost:11434/api/chat"

ESQUEMA = {
    "type": "object",
    "properties": {
        "tipo": {
            "type": "string",
            "enum": ["contenido", "logistica", "camara", "editor_o_escritorio", "otro"],
        },
        "titulo": {"type": "string"},
        "texto_visible": {"type": "string"},
        "arcanos": {"type": "array", "items": {"type": "string"}},
        "obras": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "rotulo": {"type": "string"},
                    "que_muestra": {"type": "string"},
                    "baraja_o_autor": {"type": "string"},
                    "epoca": {"type": "string"},
                },
                "required": ["rotulo", "que_muestra", "baraja_o_autor", "epoca"],
            },
        },
        "descripcion_visual": {"type": "string"},
    },
    "required": ["tipo", "titulo", "texto_visible", "arcanos", "obras", "descripcion_visual"],
}

INSTRUCCIONES = """Eres un catalogador de una clase universitaria sobre historia cultural del tarot.
Analiza la captura de pantalla de la clase y responde SOLO con el JSON pedido.

- tipo: "contenido" si es una diapositiva de la clase (tarot, historia, arte, símbolos);
  "logistica" si trata de horarios, asistencia, plataforma, encuestas, WhatsApp o normas;
  "camara" si se ve sobre todo a personas por videollamada;
  "editor_o_escritorio" si se ve PowerPoint en modo edición, un navegador o el escritorio;
  "otro" en cualquier otro caso.
- titulo: el título de la diapositiva tal como está escrito ("" si no tiene).
- texto_visible: transcribe literalmente el texto legible de la diapositiva (sin inventar),
  como máximo unas 120 palabras; ignora la barra de Zoom y el reloj de la grabación.
- arcanos: nombres de las cartas de tarot que se VEN, tal como se identifican por su rótulo
  o por la clase (p. ej. "El Sol", "The Tower", "La Justicia"). Lista vacía si no hay cartas
  identificables. No adivines cartas que no puedes reconocer.
- obras: cada imagen con un rótulo o pie (carta, pintura, grabado, mapa, foto).
  rotulo = el pie de imagen literal; que_muestra = qué se ve; baraja_o_autor = baraja, artista
  o autor si el rótulo o la diapositiva lo dicen ("" si no);
  epoca = siglo o año si aparece ("" si no).
- descripcion_visual: 1 a 3 frases en español sobre lo que se ve (composición, figuras, colores).
Escribe todo en español, salvo los rótulos, que van literales."""


def describir(imagen: Path, modelo: str, timeout: int = 300) -> dict:
    b64 = base64.b64encode(imagen.read_bytes()).decode("ascii")
    cuerpo = {
        "model": modelo,
        "stream": False,
        "think": False,
        "format": ESQUEMA,
        # tope de salida: pantallas llenas de texto hacían que el modelo se enredara
        "options": {"temperature": 0, "num_ctx": 8192, "num_predict": 1800, "repeat_penalty": 1.1},
        "messages": [
            {"role": "user", "content": INSTRUCCIONES, "images": [b64]},
        ],
    }
    r = requests.post(OLLAMA, json=cuerpo, timeout=timeout)
    r.raise_for_status()
    return json.loads(r.json()["message"]["content"])


def ids_canonicos(desc: dict) -> list[str]:
    """Arcanos normalizados desde lo que el modelo nombró y lo que se lee en la diapositiva."""
    fuentes = list(desc.get("arcanos", []))
    fuentes += [o.get("rotulo", "") for o in desc.get("obras", [])]
    fuentes.append(desc.get("titulo", ""))
    vistos: list[str] = []
    for texto in fuentes:
        for cid in cartas_mencionadas(texto):
            if cid not in vistos:
                vistos.append(cid)
    return vistos


def renormalizar_carpeta(carpeta: Path) -> int:
    """Recalcula arcanos_ids con el catálogo actual, sin volver a llamar al modelo."""
    destino = carpeta / "descripciones.json"
    if not destino.exists():
        return 0
    descs = json.loads(destino.read_text(encoding="utf-8"))
    cambios = 0
    for d in descs:
        nuevos = ids_canonicos(d)
        if nuevos != d.get("arcanos_ids"):
            d["arcanos_ids"] = nuevos
            cambios += 1
    tmp = destino.with_suffix(".json.tmp")
    tmp.write_text(json.dumps(descs, ensure_ascii=False, indent=2), encoding="utf-8")
    tmp.replace(destino)
    return cambios


def procesar_carpeta(carpeta: Path, modelo: str) -> tuple[int, int]:
    indice = json.loads((carpeta / "diapositivas.json").read_text(encoding="utf-8"))
    destino = carpeta / "descripciones.json"
    hechas: dict[str, dict] = {}
    if destino.exists():
        hechas = {d["id"]: d for d in json.loads(destino.read_text(encoding="utf-8"))}

    nuevas = 0
    for entrada in indice:
        if entrada["id"] in hechas:
            continue
        inicio = time.time()
        try:
            desc = describir(carpeta / entrada["archivo"], modelo)
        except (requests.RequestException, json.JSONDecodeError, KeyError) as e:
            print(f"  [AVISO] {entrada['id']}: {e}", flush=True)
            continue
        registro = {
            **entrada,
            **desc,
            "arcanos_ids": ids_canonicos(desc),
            "fuente": f"vlm:{modelo}",
        }
        hechas[entrada["id"]] = registro
        nuevas += 1
        # guardado tras cada diapositiva: un corte no pierde lo ya descrito
        orden = [hechas[e["id"]] for e in indice if e["id"] in hechas]
        tmp = destino.with_suffix(".json.tmp")
        tmp.write_text(json.dumps(orden, ensure_ascii=False, indent=2), encoding="utf-8")
        tmp.replace(destino)
        print(
            f"  {entrada['id']} [{desc['tipo']}] {desc['titulo'][:50]!r} "
            f"{registro['arcanos_ids']} ({time.time() - inicio:.1f}s)",
            flush=True,
        )
    return nuevas, len(indice)


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawTextHelpFormatter
    )
    parser.add_argument("raiz", type=Path, help="carpeta con una subcarpeta por video")
    parser.add_argument("--modelo", default="qwen3.5:9b")
    parser.add_argument("--solo", nargs="*", help="nombres de subcarpeta a procesar")
    parser.add_argument(
        "--renormalizar",
        action="store_true",
        help="solo recalcular arcanos_ids con el catálogo actual (sin modelo)",
    )
    args = parser.parse_args()

    carpetas = sorted(
        (p.parent for p in args.raiz.glob("*/diapositivas.json")),
        key=lambda p: (len(p.name), p.name),
    )
    if args.solo:
        carpetas = [c for c in carpetas if c.name in args.solo]
    if not carpetas:
        print(f"[FALLO] No hay diapositivas.json bajo {args.raiz}")
        return 1
    if args.renormalizar:
        for c in carpetas:
            print(f"{c.name}: {renormalizar_carpeta(c)} diapositivas con arcanos actualizados")
        return 0
    print(f"Modelo {args.modelo} (local, costo $0) | {len(carpetas)} videos")
    for c in carpetas:
        print(f"== {c.name}", flush=True)
        nuevas, total = procesar_carpeta(c, args.modelo)
        print(f"   {nuevas} nuevas, {total} en total", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
