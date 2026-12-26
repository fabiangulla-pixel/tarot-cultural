"""Descarga las fuentes de dominio público y extrae las descripciones de Waite.

Fuente: A. E. Waite, *The Pictorial Key to the Tarot* (Londres, Rider, 1910-1911),
en la edición facsimilar de L. W. de Laurence (1916), Project Gutenberg n.º 43548:
https://www.gutenberg.org/ebooks/43548

Solo se conserva la **descripción de la imagen** de cada arcano menor (el texto
anterior a "_Divinatory Meanings_"); los significados adivinatorios se descartan
porque ArcanApp es mediación cultural, no adivinación.

La descarga usa curl: en este PC el antivirus intercepta el TLS de Python.

Uso (desde corpus_pipeline):
    python -m fuentes.descargar_fuentes
"""

from __future__ import annotations

import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
TEXTOS = CARPETA / "textos"
URL_WAITE = "https://www.gutenberg.org/cache/epub/43548/pg43548.txt"
ARCHIVO_WAITE = TEXTOS / "pg43548.txt"
SHA256_WAITE = "59de3a882905c1b7a989f1a508711c25dfed1bcfbf60fec318c1c059d2342d9c"
SALIDA_DESCRIPCIONES = TEXTOS / "waite_menores_imagen.json"

PALOS = {"WANDS": "wands", "CUPS": "cups", "SWORDS": "swords", "PENTACLES": "pentacles"}
RANGOS = {
    "ACE": "ace", "TWO": "two", "THREE": "three", "FOUR": "four", "FIVE": "five",
    "SIX": "six", "SEVEN": "seven", "EIGHT": "eight", "NINE": "nine", "TEN": "ten",
    "PAGE": "page", "KNIGHT": "knight", "QUEEN": "queen", "KING": "king",
}  # fmt: skip

_ENCABEZADO = re.compile(
    r"^(?:THE SUIT OF )?(WANDS|CUPS|SWORDS|PENTACLES)\. "
    r"(ACE|TWO|THREE|FOUR|FIVE|SIX|SEVEN|EIGHT|NINE|TEN|PAGE|KNIGHT|QUEEN|KING)\.\s*$",
    re.MULTILINE,
)


def descargar(url: str, destino: Path) -> None:
    destino.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        ["curl", "-sSfL", "--retry", "3", "-o", str(destino), url],
        check=True,
    )


def sha256(ruta: Path) -> str:
    return hashlib.sha256(ruta.read_bytes()).hexdigest()


def extraer_descripciones(texto: str) -> dict[str, str]:
    """{card_id: descripción de la imagen en inglés} para los 56 menores."""
    texto = texto.replace("\r\n", "\n")
    encabezados = list(_ENCABEZADO.finditer(texto))
    resultado: dict[str, str] = {}
    for i, m in enumerate(encabezados):
        fin = encabezados[i + 1].start() if i + 1 < len(encabezados) else len(texto)
        cuerpo = texto[m.end() : fin]
        # el rótulo puede venir partido por un salto de línea en el texto de Gutenberg
        imagen = re.split(r"_Divinatory\s+Meanings_", cuerpo)[0]
        imagen = re.sub(r"\[Illustration[^\]]*\]", " ", imagen)
        card_id = f"{RANGOS[m.group(2)]}_of_{PALOS[m.group(1)]}"
        resultado[card_id] = " ".join(imagen.split())
    return resultado


def main() -> int:
    if not ARCHIVO_WAITE.exists():
        print(f"Descargando {URL_WAITE}")
        descargar(URL_WAITE, ARCHIVO_WAITE)
    huella = sha256(ARCHIVO_WAITE)
    if huella != SHA256_WAITE:
        print(f"[AVISO] El texto de Gutenberg cambió (sha256 {huella}); revisar la extracción.")
    descripciones = extraer_descripciones(ARCHIVO_WAITE.read_text(encoding="utf-8"))
    if len(descripciones) != 56:
        print(f"[FALLO] Se esperaban 56 descripciones y salieron {len(descripciones)}")
        return 1
    SALIDA_DESCRIPCIONES.write_text(
        json.dumps(descripciones, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(f"[OK] 56 descripciones de Waite -> {SALIDA_DESCRIPCIONES}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
