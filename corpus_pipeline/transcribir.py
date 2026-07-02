"""Transcribe videos o audios de clases con Whisper LOCAL (faster-whisper).

Costo de IA: $0. Todo corre en el PC; ninguna API externa recibe el corpus.

Uso:
    python transcribir.py clase1.mp4 clase2.mp3 -o salida/ --modelo small
    python transcribir.py "I:/clases/*.mp4" -o salida/

Produce por cada archivo un JSON de segmentos crudos:
    [{"text": "...", "start_ms": 0, "end_ms": 5300}, ...]
que luego se enriquece con segmentar.py (asignación de cartas).

Requiere: pip install faster-whisper  (y tener ffmpeg no es necesario:
faster-whisper decodifica el audio de los videos con PyAV).
"""

import argparse
import glob
import json
import sys
import time
from pathlib import Path


def transcribir_archivo(ruta: Path, modelo: str, idioma: str) -> list[dict]:
    from faster_whisper import WhisperModel

    model = WhisperModel(modelo, device="auto", compute_type="auto")
    segments, info = model.transcribe(str(ruta), language=idioma, vad_filter=True)
    print(f"  idioma detectado: {info.language} (p={info.language_probability:.2f})")
    resultado = []
    for seg in segments:
        resultado.append(
            {
                "text": seg.text.strip(),
                "start_ms": int(seg.start * 1000),
                "end_ms": int(seg.end * 1000),
            }
        )
    return resultado


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("entradas", nargs="+", help="videos/audios o globs")
    parser.add_argument("-o", "--salida", default="salida", help="carpeta de salida")
    parser.add_argument(
        "--modelo",
        default="small",
        help="tiny/base/small/medium/large-v3 (small: buen balance en CPU)",
    )
    parser.add_argument("--idioma", default="es")
    args = parser.parse_args()

    archivos: list[Path] = []
    for patron in args.entradas:
        expandidos = glob.glob(patron)
        archivos.extend(Path(p) for p in (expandidos or [patron]))

    faltantes = [a for a in archivos if not a.exists()]
    if faltantes:
        print(f"[FALLO] No existen: {', '.join(map(str, faltantes))}")
        return 1

    salida = Path(args.salida)
    salida.mkdir(parents=True, exist_ok=True)

    # Estimación honesta: en CPU, small ≈ 0.3-0.5x tiempo real.
    print(f"Archivos: {len(archivos)} | modelo {args.modelo} | costo API: $0 (local)")
    print("Estimación: ~30-50 min de proceso por hora de clase con 'small' en CPU.\n")

    for archivo in archivos:
        print(f"Transcribiendo {archivo.name} ...")
        inicio = time.time()
        try:
            segmentos = transcribir_archivo(archivo, args.modelo, args.idioma)
        except ImportError:
            print("[FALLO] Falta faster-whisper: pip install faster-whisper")
            return 1
        destino = salida / (archivo.stem + ".transcripcion.json")
        destino.write_text(json.dumps(segmentos, ensure_ascii=False, indent=2), encoding="utf-8")
        minutos = (time.time() - inicio) / 60
        print(f"  [OK] {len(segmentos)} segmentos -> {destino} ({minutos:.1f} min)")

    print("\nSiguiente paso: python segmentar.py salida/*.transcripcion.json")
    return 0


if __name__ == "__main__":
    sys.exit(main())
