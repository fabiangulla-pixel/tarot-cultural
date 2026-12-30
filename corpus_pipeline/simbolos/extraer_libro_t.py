"""Extrae del *Libro T* de la Golden Dawn el título de cada carta numerada (2 a 10).

Fuente: «A Description of the Cards of the Tarot», en *The Equinox*, vol. I,
n.º 8 (Londres, 1912), dominio público. Texto OCR del Internet Archive
(oto-equinox-vol-1-no-01-10, «Equinox Vol 1 No 08_djvu.txt»).

Cada carta se abre con su título en mayúsculas y, debajo, su nombre:

    THE LORD OF STRIFE
    Five of Wands

El OCR confunde letras («Exght», «Chatices», «Pentactes»): se toleran.
Los símbolos de planetas y signos salen ilegibles, así que el decanato no se
lee: se calcula con el orden que el propio texto declara («This Decan hath
its beginning from the Royal Star of Leo») y la serie caldea de planetas.

Uso:
    python extraer_libro_t.py <Equinox Vol 1 No 08_djvu.txt>

Escribe libro_t.json junto a este script.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

AQUI = Path(__file__).parent
NUMEROS = ["two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"]
PALOS_OCR = {
    "wands": "wands",
    "torches": "wands",
    "cups": "cups",
    "chalices": "cups",
    "chatices": "cups",
    "swords": "swords",
    "pentacles": "pentacles",
    "pentactes": "pentacles",
    "disks": "pentacles",
}
TITULO = re.compile(
    r"THE LORD OF ([A-Z' ]+?)\s*\n\s*(\w+) of (\w+)",
)

# Los 36 decanatos desde el 0° de Leo, en el orden del zodiaco.
SIGNOS = [
    ("Leo", "wands", [5, 6, 7]),
    ("Virgo", "pentacles", [8, 9, 10]),
    ("Libra", "swords", [2, 3, 4]),
    ("Escorpio", "cups", [5, 6, 7]),
    ("Sagitario", "wands", [8, 9, 10]),
    ("Capricornio", "pentacles", [2, 3, 4]),
    ("Acuario", "swords", [5, 6, 7]),
    ("Piscis", "cups", [8, 9, 10]),
    ("Aries", "wands", [2, 3, 4]),
    ("Tauro", "pentacles", [5, 6, 7]),
    ("Géminis", "swords", [8, 9, 10]),
    ("Cáncer", "cups", [2, 3, 4]),
]
CALDEOS = ["Saturno", "Júpiter", "Marte", "el Sol", "Venus", "Mercurio", "la Luna"]

TITULOS_ES = {
    "DOMINION": "Señor del Dominio",
    "ESTABLISHED STRENGTH": "Señor de la Fuerza Establecida",
    "PERFECTED WORK": "Señor de la Obra Perfecta",
    "STRIFE": "Señor de la Contienda",
    "VICTORY": "Señor de la Victoria",
    "VALOUR": "Señor del Valor",
    "SWIFTNESS": "Señor de la Rapidez",
    "GREAT STRENGTH": "Señor de la Gran Fuerza",
    "OPPRESSION": "Señor de la Opresión",
    "LOVE": "Señor del Amor",
    "ABUNDANCE": "Señor de la Abundancia",
    "BLENDED PLEASURE": "Señor del Placer Mezclado",
    "LOSS IN PLEASURE": "Señor de la Pérdida en el Placer",
    "PLEASURE": "Señor del Placer",
    "ILLUSIONARY SUCCESS": "Señor del Éxito Ilusorio",
    "ABANDONED SUCCESS": "Señor del Éxito Abandonado",
    "MATERIAL HAPPINESS": "Señor de la Dicha Material",
    "PERFECTED SUCCESS": "Señor del Éxito Perfecto",
    "PEACE RESTORED": "Señor de la Paz Restaurada",
    "SORROW": "Señor del Dolor",
    "REST FROM STRIFE": "Señor del Descanso de la Contienda",
    "DEFEAT": "Señor de la Derrota",
    "EARNED SUCCESS": "Señor del Éxito Merecido",
    "UNSTABLE EFFORT": "Señor del Esfuerzo Inestable",
    "SHORTENED FORCE": "Señor de la Fuerza Acortada",
    "DESPAIR AND CRUELTY": "Señor de la Desesperación y la Crueldad",
    "RUIN": "Señor de la Ruina",
    "HARMONIOUS CHANGE": "Señor del Cambio Armonioso",
    "MATERIAL WORKS": "Señor de las Obras Materiales",
    "EARTHLY POWER": "Señor del Poder Terrenal",
    "MATERIAL TROUBLE": "Señor de la Aflicción Material",
    "MATERIAL SUCCESS": "Señor del Éxito Material",
    "SUCCESS UNFULFILLED": "Señor del Éxito Incumplido",
    "PRUDENCE": "Señor de la Prudencia",
    "MATERIAL GAIN": "Señor de la Ganancia Material",
    "WEALTH": "Señor de la Riqueza",
}


def _titulo(mayusculas: str) -> str:
    """«LOSS IN PLEASURE» → «Loss in Pleasure»."""
    menores = {"in", "and", "of", "from"}
    palabras = mayusculas.lower().split()
    return " ".join(p if (i and p in menores) else p.capitalize() for i, p in enumerate(palabras))


def decanatos() -> dict[str, tuple[str, str]]:
    """card_id → (planeta, signo). Marte se repite al cerrar el año (Piscis → Aries)."""
    out = {}
    k = 0
    for signo, palo, numeros in SIGNOS:
        for n in numeros:
            if signo == "Aries" and n == 2:
                k -= 1  # Marte rige el último de Piscis y el primero de Aries
            out[f"{NUMEROS[n - 2]}_of_{palo}"] = (CALDEOS[k % 7], signo)
            k += 1
    return out


def extraer(texto: str) -> dict[str, dict]:
    texto = texto.replace("Exght", "Eight").replace("’", "'").replace('"', "")
    dec = decanatos()
    out = {}
    for m in TITULO.finditer(texto):
        nombre, numero, palo = m.group(1).strip(), m.group(2).lower(), m.group(3).lower()
        if numero not in NUMEROS or palo not in PALOS_OCR:
            continue
        cid = f"{numero}_of_{PALOS_OCR[palo]}"
        planeta, signo = dec[cid]
        out[cid] = {
            "titulo_en": "The Lord of " + _titulo(nombre),
            "titulo_es": TITULOS_ES[nombre],
            "planeta": planeta,
            "signo": signo,
        }
    return out


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    datos = extraer(Path(sys.argv[1]).read_text(encoding="utf-8"))
    if len(datos) != 36:
        faltan = sorted(set(decanatos()) - set(datos))
        raise SystemExit(f"[FALLO] {len(datos)} de 36 cartas; faltan {faltan}")
    ordenado = dict(sorted(datos.items()))
    (AQUI / "libro_t.json").write_text(
        json.dumps(ordenado, ensure_ascii=False, indent=1) + "\n", encoding="utf-8"
    )
    print(f"[OK] 36 títulos -> {AQUI / 'libro_t.json'}")


if __name__ == "__main__":
    main()
