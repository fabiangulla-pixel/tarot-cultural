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
import os
import sys
import time
from pathlib import Path

# Vocabulario que orienta a Whisper con los nombres propios del dominio.
PROMPT_TAROT = (
    "Clase de historia del tarot. Arcanos mayores y menores: el Loco, el Mago, "
    "la Papisa, la Emperatriz, el Emperador, el Papa, los Enamorados, el Carro, "
    "la Justicia, el Ermitaño, la Rueda de la Fortuna, la Fuerza, el Colgado, "
    "la Muerte, la Templanza, el Diablo, la Torre, la Estrella, la Luna, el Sol, "
    "el Juicio, el Mundo. Visconti-Sforza, tarot de Marsella, Rider-Waite-Smith, "
    "Pamela Colman Smith, Arthur Edward Waite, Aleister Crowley, Thoth, "
    "Golden Dawn, Court de Gébelin, Etteilla, Éliphas Lévi, cábala, tarocchi."
)

_modelo_cache: dict = {}


def _registrar_dlls_cuda() -> None:
    """En Windows, expone las DLL de CUDA instaladas por pip (nvidia-*-cu12)."""
    if os.name != "nt":
        return
    import importlib.util

    for paquete in ("nvidia.cublas", "nvidia.cudnn"):
        spec = importlib.util.find_spec(paquete)
        if spec and spec.submodule_search_locations:
            binarios = Path(list(spec.submodule_search_locations)[0]) / "bin"
            if binarios.is_dir():
                os.add_dll_directory(str(binarios))
                os.environ["PATH"] = str(binarios) + os.pathsep + os.environ["PATH"]


def _cargar_modelo(modelo: str, dispositivo: str):
    from faster_whisper import WhisperModel

    if modelo not in _modelo_cache:
        _registrar_dlls_cuda()
        tipo = "float16" if dispositivo == "cuda" else "auto"
        _modelo_cache[modelo] = WhisperModel(modelo, device=dispositivo, compute_type=tipo)
    return _modelo_cache[modelo]


def transcribir_archivo(
    ruta: Path, modelo: str, idioma: str, dispositivo: str = "auto", prompt: str | None = None
) -> list[dict]:
    model = _cargar_modelo(modelo, dispositivo)
    segments, info = model.transcribe(
        str(ruta),
        language=idioma,
        vad_filter=True,
        initial_prompt=prompt,
        condition_on_previous_text=False,  # evita bucles de repetición en clases largas
    )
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
    parser.add_argument("--dispositivo", default="auto", help="auto/cuda/cpu")
    parser.add_argument(
        "--sin-prompt", action="store_true", help="no orientar con vocabulario de tarot"
    )
    parser.add_argument(
        "--rehacer", action="store_true", help="retranscribir aunque ya exista la salida"
    )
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

    prompt = None if args.sin_prompt else PROMPT_TAROT
    for archivo in archivos:
        destino = salida / (archivo.stem + ".transcripcion.json")
        if destino.exists() and not args.rehacer:
            print(f"Ya transcrito, se salta: {archivo.name}")
            continue
        print(f"Transcribiendo {archivo.name} ...", flush=True)
        inicio = time.time()
        try:
            segmentos = transcribir_archivo(
                archivo, args.modelo, args.idioma, args.dispositivo, prompt
            )
        except ImportError:
            print("[FALLO] Falta faster-whisper: pip install faster-whisper")
            return 1
        # Escritura atómica: un corte a mitad no deja un JSON truncado que luego se salte.
        temporal = destino.with_suffix(".json.tmp")
        temporal.write_text(json.dumps(segmentos, ensure_ascii=False, indent=2), encoding="utf-8")
        temporal.replace(destino)
        minutos = (time.time() - inicio) / 60
        print(f"  [OK] {len(segmentos)} segmentos -> {destino} ({minutos:.1f} min)", flush=True)

    print("\nSiguiente paso: python segmentar.py salida/*.transcripcion.json")
    return 0


if __name__ == "__main__":
    sys.exit(main())
