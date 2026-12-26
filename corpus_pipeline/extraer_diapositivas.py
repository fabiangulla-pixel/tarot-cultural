"""Extrae las diapositivas distintas que aparecen en las grabaciones de clase.

Lee el video a 1 fotograma por segundo (ffmpeg -> tubería, sin escribir
fotogramas a disco), ignora las zonas que cambian solas (miniatura de la
cámara de la docente arriba a la derecha y reloj abajo a la derecha) y guarda
una imagen por cada pantalla nueva que se mantiene estable un mínimo de
segundos. Descarta repeticiones (volver a una diapositiva ya vista) con un
hash perceptual.

Costo de IA: $0 (no usa modelos).

Uso:
    python extraer_diapositivas.py C:/dev/arcanapp_corpus/videos/Tarot_s1.mp4 \
        -o C:/dev/arcanapp_corpus/diapositivas

Produce, por video, una carpeta <stem>/ con slide_0001.jpg… y un índice
<stem>/diapositivas.json:
    [{"id": "Tarot_s1#d0001", "archivo": "slide_0001.jpg",
      "inicio_ms": 61000, "fin_ms": 125000}, ...]
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np

ANCHO, ALTO = 1280, 720  # resolución a la que se guardan las diapositivas
FPS = 1

# Zonas a ignorar, en fracciones del cuadro (x0, y0, x1, y1).
ZONAS_MOVILES = [
    (0.82, 0.00, 1.00, 0.18),  # miniatura de la cámara de la docente
    (0.84, 0.94, 1.00, 1.00),  # reloj de la grabación
]

UMBRAL_CAMBIO = 6.0  # diferencia media (0-255) que cuenta como pantalla nueva
UMBRAL_QUIETO = 2.0  # diferencia media que cuenta como "pantalla quieta"
SEGUNDOS_ESTABLE = 2  # tiempo mínimo quieta para aceptar una diapositiva
DISTANCIA_DUPLICADO = 6  # bits de diferencia del dHash para considerar repetida


def ruta_ffmpeg() -> str:
    try:
        import imageio_ffmpeg

        return imageio_ffmpeg.get_ffmpeg_exe()
    except ImportError:
        return "ffmpeg"


def mascara(alto: int, ancho: int) -> np.ndarray:
    m = np.ones((alto, ancho), dtype=bool)
    for x0, y0, x1, y1 in ZONAS_MOVILES:
        m[int(y0 * alto) : int(y1 * alto), int(x0 * ancho) : int(x1 * ancho)] = False
    return m


def reducir(frame: np.ndarray) -> np.ndarray:
    """Gris a 160x90: suficiente para comparar pantallas, barato de calcular."""
    import cv2

    gris = cv2.cvtColor(frame, cv2.COLOR_RGB2GRAY)
    return cv2.resize(gris, (160, 90), interpolation=cv2.INTER_AREA).astype(np.int16)


def dhash(frame: np.ndarray, m: np.ndarray) -> int:
    import cv2

    gris = cv2.cvtColor(frame, cv2.COLOR_RGB2GRAY)
    gris = gris.copy()
    gris[~m] = 0  # las zonas móviles no deben influir en el hash
    peq = cv2.resize(gris, (17, 16), interpolation=cv2.INTER_AREA)
    bits = (peq[:, 1:] > peq[:, :-1]).flatten()
    return int("".join("1" if b else "0" for b in bits), 2)


def distancia(a: int, b: int) -> int:
    return (a ^ b).bit_count()


def leer_fotogramas(video: Path):
    """Genera (segundo, fotograma RGB) a FPS fotogramas por segundo."""
    cmd = [
        ruta_ffmpeg(),
        "-v",
        "error",
        "-i",
        str(video),
        "-vf",
        f"fps={FPS},scale={ANCHO}:{ALTO}",
        "-f",
        "rawvideo",
        "-pix_fmt",
        "rgb24",
        "-",
    ]
    tam = ANCHO * ALTO * 3
    with subprocess.Popen(cmd, stdout=subprocess.PIPE, bufsize=tam * 4) as proc:
        segundo = 0
        while True:
            datos = proc.stdout.read(tam)
            if len(datos) < tam:
                break
            yield segundo, np.frombuffer(datos, dtype=np.uint8).reshape(ALTO, ANCHO, 3)
            segundo += 1


def extraer(video: Path, salida_raiz: Path) -> dict:
    import cv2

    destino = salida_raiz / video.stem
    indice_path = destino / "diapositivas.json"
    if indice_path.exists():
        return {"video": video.name, "omitido": True}
    destino.mkdir(parents=True, exist_ok=True)

    m_peq = mascara(90, 160)
    m_full = mascara(ALTO, ANCHO)

    diapositivas: list[dict] = []
    hashes: list[int] = []
    referencia = None  # última pantalla aceptada (reducida)
    candidata = None  # pantalla nueva esperando estabilizarse
    cand_inicio = 0
    anterior = None
    quieta = 0
    ultimo_segundo = 0

    def cerrar_ultima(fin_s: int) -> None:
        if diapositivas and diapositivas[-1]["fin_ms"] is None:
            diapositivas[-1]["fin_ms"] = fin_s * 1000

    for seg, frame in leer_fotogramas(video):
        ultimo_segundo = seg
        peq = reducir(frame)
        if anterior is None:
            anterior = peq
            candidata, cand_inicio, quieta = peq, seg, 0
            continue

        mov = float(np.abs(peq - anterior)[m_peq].mean())
        anterior = peq
        quieta = quieta + 1 if mov < UMBRAL_QUIETO else 0

        if candidata is None:
            if (
                referencia is not None
                and float(np.abs(peq - referencia)[m_peq].mean()) > UMBRAL_CAMBIO
            ):
                candidata, cand_inicio, quieta = peq, seg, 0
            continue

        if quieta == 0:
            # sigue cambiando (transición o animación): reinicia la candidata
            candidata, cand_inicio = peq, seg
            continue

        if quieta >= SEGUNDOS_ESTABLE:
            # la pantalla se asentó: se toma el fotograma actual, ya estable
            h = dhash(frame, m_full)
            referencia = peq
            candidata = None
            cerrar_ultima(cand_inicio)
            if any(distancia(h, x) <= DISTANCIA_DUPLICADO for x in hashes):
                continue
            hashes.append(h)
            n = len(diapositivas) + 1
            archivo = f"slide_{n:04d}.jpg"
            cv2.imwrite(
                str(destino / archivo),
                cv2.cvtColor(frame, cv2.COLOR_RGB2BGR),
                [cv2.IMWRITE_JPEG_QUALITY, 90],
            )
            diapositivas.append(
                {
                    "id": f"{video.stem}#d{n:04d}",
                    "archivo": archivo,
                    "inicio_ms": cand_inicio * 1000,
                    "fin_ms": None,
                }
            )

    cerrar_ultima(ultimo_segundo)
    temporal = indice_path.with_suffix(".json.tmp")
    temporal.write_text(json.dumps(diapositivas, ensure_ascii=False, indent=2), encoding="utf-8")
    temporal.replace(indice_path)
    return {"video": video.name, "diapositivas": len(diapositivas), "segundos": ultimo_segundo}


def main() -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawTextHelpFormatter
    )
    parser.add_argument("videos", nargs="+", type=Path)
    parser.add_argument("-o", "--salida", type=Path, default=Path("diapositivas"))
    parser.add_argument("--procesos", type=int, default=3, help="videos en paralelo")
    args = parser.parse_args()

    faltan = [v for v in args.videos if not v.exists()]
    if faltan:
        print(f"[FALLO] No existen: {', '.join(map(str, faltan))}")
        return 1
    args.salida.mkdir(parents=True, exist_ok=True)

    with ProcessPoolExecutor(max_workers=args.procesos) as pool:
        for r in pool.map(extraer, args.videos, [args.salida] * len(args.videos)):
            if r.get("omitido"):
                print(f"Ya extraído, se salta: {r['video']}")
            else:
                print(
                    f"[OK] {r['video']}: {r['diapositivas']} diapositivas"
                    f" en {r['segundos'] // 60} min",
                    flush=True,
                )
    return 0


if __name__ == "__main__":
    sys.exit(main())
