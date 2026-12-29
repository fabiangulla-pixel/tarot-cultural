"""Extrae de Waite (1910) la descripción de cada una de las 78 cartas.

Fuente: A. E. Waite, *The Pictorial Key to the Tarot* (1910), dominio público,
texto de Wikisource. Parte II para los arcanos mayores; parte III para los
menores, de la que se guarda SOLO la descripción de la imagen: lo que viene
desde «Divinatory Meanings» se descarta, porque la app no adivina.

Uso:
    python extraer_waite.py <carpeta con Part_2.txt y Part_3.txt>

Escribe waite_rws.json junto a este script: {id_carta: texto en inglés}.
La lupa (lupa_rws.json) cita frases que deben estar, letra por letra, aquí.
"""

from __future__ import annotations

import html
import json
import re
import sys
from pathlib import Path

MAYORES = {
    "I": "the_magician",
    "II": "the_high_priestess",
    "III": "the_empress",
    "IV": "the_emperor",
    "V": "the_hierophant",
    "VI": "the_lovers",
    "VII": "the_chariot",
    "VIII": "strength",
    "IX": "the_hermit",
    "X": "wheel_of_fortune",
    "XI": "justice",
    "XII": "the_hanged_man",
    "XIII": "death",
    "XIV": "temperance",
    "XV": "the_devil",
    "XVI": "the_tower",
    "XVII": "the_star",
    "XVIII": "the_moon",
    "XIX": "the_sun",
    "XX": "judgement",
    "0ZERO": "the_fool",
    "XXI": "the_world",
}
RANGOS = {
    "King": "king",
    "Queen": "queen",
    "Knight": "knight",
    "Page": "page",
    "Ten": "ten",
    "Nine": "nine",
    "Eight": "eight",
    "Seven": "seven",
    "Six": "six",
    "Five": "five",
    "Four": "four",
    "Three": "three",
    "Two": "two",
    "Ace": "ace",
}
PALOS = ("WANDS", "CUPS", "SWORDS", "PENTACLES")

# Restos de la página de Wikisource que se cuelan en el texto.
_BASURA = re.compile(r"\.mw-parser-output[^\n]*?\}\}?|[\u200b\u00a0]")


def limpiar(texto: str) -> str:
    texto = html.unescape(texto)
    texto = _BASURA.sub(" ", texto)
    return re.sub(r"\s+", " ", texto).strip()


def _bloques(lineas: list[str], cabecera) -> dict[str, str]:
    """Agrupa las líneas que siguen a cada cabecera reconocida."""
    out: dict[str, list[str]] = {}
    actual = None
    for linea in lineas:
        clave = cabecera(linea.strip())
        if clave == "FIN":
            actual = None
            continue
        if clave:
            actual = clave
            out[actual] = []
        elif actual:
            out[actual].append(linea)
    return {k: limpiar(" ".join(v)) for k, v in out.items()}


def mayores(texto: str) -> dict[str, str]:
    pat = re.compile(r"^(0ZERO|[IVX]+)(The |Strength|Wheel|Justice|Death|Temperance)")

    def cab(linea: str):
        if linea.startswith("§ 3"):
            return "FIN"
        m = pat.match(linea)
        return MAYORES.get(m.group(1)) if m and len(linea) < 60 else None

    return _bloques(texto.splitlines(), cab)


def menores(texto: str) -> dict[str, str]:
    def cab(linea: str):
        if len(linea) > 60:
            return None
        if linea.startswith("§") and "3" in linea:
            return "FIN"
        m = re.match(r"^(?:THE SUIT OF )?(WANDS|CUPS|SWORDS|PENTACLES)(\w+)$", linea)
        if m and m.group(2) in RANGOS:
            return f"{RANGOS[m.group(2)]}_of_{m.group(1).lower()}"
        return None

    crudos = _bloques(texto.splitlines(), cab)
    return {k: v.split("Divinatory Meanings")[0].strip() for k, v in crudos.items()}


def main(carpeta: Path) -> None:
    datos = mayores((carpeta / "Part_2.txt").read_text(encoding="utf-8"))
    datos |= menores((carpeta / "Part_3.txt").read_text(encoding="utf-8"))
    faltan = 78 - len(datos)
    if faltan:
        raise SystemExit(f"faltan {faltan} cartas: revise las cabeceras")
    vacias = [k for k, v in datos.items() if len(v) < 20]
    if vacias:
        raise SystemExit(f"sin descripción: {vacias}")
    destino = Path(__file__).with_name("waite_rws.json")
    destino.write_text(json.dumps(datos, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"[OK] {len(datos)} cartas -> {destino.name}")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
