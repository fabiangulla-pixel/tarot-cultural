"""Prueba en el PC la estrategia de reconocimiento de la app (OCR de rótulos).

Espejo de OcrTarotRecognitionEngine.kt: OCR por líneas + normalización
fuzzy al arcano canónico. Sirve para validar el enfoque con FOTOS REALES
del mazo del usuario antes de empaquetar para Android.

Uso:
    python probar_ocr.py foto_cartas.jpg [otra.jpg ...]
    python probar_ocr.py --sintetica          # autoprueba con imagen generada

La app usa ML Kit (más robusto en móvil); aquí Tesseract cumple el mismo
papel para validar la cadena rótulo → OCR → arcano canónico.
"""

import argparse
import os
import sys
from pathlib import Path

from arcanos import INDICE_ALIAS, plegar

UMBRAL_DISTANCIA_RELATIVA = 0.34
TESSERACT_POSIBLES = [
    r"C:\Program Files\Tesseract-OCR\tesseract.exe",
    r"C:\Program Files (x86)\Tesseract-OCR\tesseract.exe",
]


def _configurar_tesseract() -> None:
    import pytesseract

    if os.system("tesseract --version >nul 2>nul") != 0:
        for ruta in TESSERACT_POSIBLES:
            if Path(ruta).exists():
                pytesseract.pytesseract.tesseract_cmd = ruta
                return


def levenshtein(a: str, b: str) -> int:
    if a == b:
        return 0
    if not a or not b:
        return len(a) + len(b)
    previa = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        actual = [i]
        for j, cb in enumerate(b, 1):
            costo = 0 if ca == cb else 1
            actual.append(min(actual[j - 1] + 1, previa[j] + 1, previa[j - 1] + costo))
        previa = actual
    return previa[len(b)]


def normalizar_fuzzy(linea: str) -> tuple[str, float] | None:
    """(cardId, score) para una línea de OCR, o None si no coincide."""
    plano = plegar(linea)
    if not plano:
        return None
    if plano in INDICE_ALIAS:
        return INDICE_ALIAS[plano], 1.0
    mejor: tuple[str, float] | None = None
    for alias, card_id in INDICE_ALIAS.items():
        distancia = levenshtein(plano, alias)
        relativa = distancia / max(len(plano), len(alias))
        if relativa <= UMBRAL_DISTANCIA_RELATIVA:
            score = 1.0 - relativa
            if mejor is None or score > mejor[1]:
                mejor = (card_id, score)
    return mejor


def _candidatos(linea: str, max_palabras: int = 4) -> list[str]:
    """La línea completa más sus n-gramas de palabras: varias cartas pueden
    caer en una misma línea de OCR (p. ej. tres cartas alineadas en la mesa)."""
    palabras = linea.split()
    ngramas = [
        " ".join(palabras[i : i + n])
        for n in range(1, max_palabras + 1)
        for i in range(len(palabras) - n + 1)
    ]
    return [linea, *ngramas]


FRACCION_BANDA_ROTULO = 0.80


def _extraer_texto(imagen, idiomas: str, psm: int) -> str:
    import pytesseract

    return pytesseract.image_to_string(imagen, lang=idiomas, config=f"--psm {psm}")


def _lineas_candidatas(imagen, idiomas: str) -> list[str]:
    """Texto de la imagen completa (psm 6, auto) más el de la banda inferior
    donde el mazo RWS imprime el rótulo: la ilustración de la carta ahoga al
    OCR en modo automático, así que recortar esa franja es lo que separa el
    nombre del ruido gráfico."""
    ancho, alto = imagen.size
    banda = imagen.crop((0, int(alto * FRACCION_BANDA_ROTULO), ancho, alto))
    salidas = [
        _extraer_texto(imagen, idiomas, psm=6),
        _extraer_texto(banda, idiomas, psm=6),
    ]
    return [linea for salida in salidas for linea in salida.splitlines()]


def reconocer(ruta_imagen: Path) -> list[tuple[str, str, float]]:
    """[(cardId, texto_ocr, score)] de las cartas detectadas en la imagen."""
    import pytesseract
    from PIL import Image

    _configurar_tesseract()
    disponibles = set(pytesseract.get_languages())
    idiomas = "+".join(x for x in ("spa", "eng", "fra") if x in disponibles) or "eng"
    lineas = _lineas_candidatas(Image.open(ruta_imagen), idiomas)
    mejores: dict[str, tuple[str, str, float]] = {}
    for linea in lineas:
        if not linea.strip():
            continue
        for candidato in _candidatos(linea.strip()):
            resultado = normalizar_fuzzy(candidato)
            if resultado:
                card_id, score = resultado
                if card_id not in mejores or score > mejores[card_id][2]:
                    mejores[card_id] = (card_id, candidato, score)
    return sorted(mejores.values(), key=lambda x: -x[2])


def generar_sintetica(destino: Path) -> Path:
    """Imagen de autoprueba: tres 'cartas' con sus rótulos impresos."""
    from PIL import Image, ImageDraw

    img = Image.new("RGB", (960, 460), "white")
    dibujo = ImageDraw.Draw(img)
    rotulos = ["EL LOCO", "LA TORRE", "LA ESTRELLA"]
    for i, rotulo in enumerate(rotulos):
        x = 30 + i * 310
        dibujo.rectangle([x, 30, x + 280, 430], outline="black", width=3)
        dibujo.text((x + 60, 380), rotulo, fill="black", font_size=28)
    img.save(destino)
    return destino


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("imagenes", nargs="*", help="fotos con una o varias cartas")
    parser.add_argument("--sintetica", action="store_true", help="autoprueba sin fotos")
    args = parser.parse_args()

    rutas = [Path(p) for p in args.imagenes]
    if args.sintetica:
        rutas.append(generar_sintetica(Path(__file__).parent / "_prueba_sintetica.png"))
    if not rutas:
        parser.print_help()
        return 1

    umbral_revision = 0.65
    for ruta in rutas:
        if not ruta.exists():
            print(f"[FALLO] No existe: {ruta}")
            return 1
        print(f"\n== {ruta.name} ==")
        detectadas = reconocer(ruta)
        if not detectadas:
            print("  (ninguna carta reconocida)")
            continue
        for card_id, linea, score in detectadas:
            marca = "" if score >= umbral_revision else "  <- pediria revision manual"
            print(f"  {card_id:22s} {score * 100:5.1f} %  (OCR: {linea!r}){marca}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
