"""Etiqueta Sola Busca y Grand Etteilla del catálogo base y escribe la versión 2.

El catálogo original (ArcanApp_catalogo_cartas.csv) no se modifica. Las reglas
salen de mirar las cartas en hojas de contactos (hojas.py), no del nombre del
archivo: se contaron los objetos de cada carta numerada y se miró la escena
de cada figura.

Sola Busca (c. 1491): 00 Mato = el Loco; 01-21 son triunfos con figuras de la
Antigüedad, sin equivalente. Menores: 22-35 copas, 36-49 oros, 50-63 bastos,
64-77 espadas; en cada palo as, 2...10, sota, caballero, reina, rey.

Grand Etteilla: 22-35 bastos, 36-49 copas, 50-63 espadas, 64-77 oros; en cada
palo rey, reina, caballero, sota y luego 10...1 (la fuente no trae el as de
copas, 49, ni el de espadas, 63). De los mayores solo entran los que tienen la
misma escena que el arcano; los dudosos (Mariage, Prudence, Éclaircissement,
Etteilla, Nuit, Appui) quedan sin equivalencia.

Uso:
    python etiquetas_extra.py
"""

import csv
from pathlib import Path

RAIZ = Path("C:/dev/arcanapp_vision")
ORIGEN = RAIZ / "ArcanApp_catalogo_cartas.csv"
DESTINO = RAIZ / "catalogo_base_v2.csv"
REVISADA = "etiquetada por contenido; revisada en hoja de contactos"

RANGOS = ["ace", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"]
FIGURAS_SB = ["page", "knight", "queen", "king"]
PALOS_SB = {22: "cups", 36: "pentacles", 50: "wands", 64: "swords"}
PALOS_ET = {22: "wands", 36: "cups", 50: "swords", 64: "pentacles"}
MAYORES_ET = {
    3: ("the_moon", "Propos: dos perros entre torres bajo la luna"),
    4: ("the_star", "Dépouillement: la mujer que vierte agua bajo las estrellas"),
    5: ("the_world", "Voyage: figura en una guirnalda con los cuatro vivientes"),
    9: ("justice", "La Justice"),
    10: ("temperance", "La Tempérance"),
    11: ("strength", "La Force"),
    14: ("the_devil", "Force Majeure: el diablo con dos figuras encadenadas"),
    15: ("the_magician", "Maladie: el hombre ante la mesa"),
    16: ("judgement", "Le Jugement"),
    17: ("death", "Mortalité"),
    18: ("the_hermit", "Traître: el monje encapuchado con linterna"),
    19: ("the_tower", "Misère: la torre en ruinas"),
    20: ("wheel_of_fortune", "Fortune: la rueda con figuras"),
    21: ("the_chariot", "Dissension: el rey en un carro de caballos"),
}


PALOS = ("_of_cups", "_of_pentacles", "_of_swords", "_of_wands")


def sola_busca(n):
    if n == 0:
        return "the_fool", "Mato, el Loco del Sola Busca"
    if n < 22:
        return None, "sin equivalencia: triunfo con una figura de la Antigüedad"
    base = max(b for b in PALOS_SB if b <= n)
    k = n - base
    rango = RANGOS[k] if k < 10 else FIGURAS_SB[k - 10]
    return f"{rango}_of_{PALOS_SB[base]}", ""


def etteilla(n):
    if n < 22:
        if n in MAYORES_ET:
            card, nombre = MAYORES_ET[n]
            return card, f"Etteilla {n}, {nombre}"
        return None, "sin equivalencia: carta propia del Etteilla"
    base = max(b for b in PALOS_ET if b <= n)
    k = n - base  # 0 rey, 1 reina, 2 caballero, 3 sota, 4 diez ... 13 as
    rango = ["king", "queen", "knight", "page"][k] if k < 4 else RANGOS[13 - k]
    return f"{rango}_of_{PALOS_ET[base]}", f"Etteilla {n}"


def main():
    with open(ORIGEN, encoding="utf-8-sig", newline="") as f:
        lector = csv.DictReader(f)
        columnas, filas = lector.fieldnames, list(lector)
    cambios = 0
    for x in filas:
        regla = {"sola-busca": sola_busca, "etteilla": etteilla}.get(x["mazo"])
        if not regla:
            continue
        n = int(x["archivo"][:2])
        card, nota = regla(n)
        if card:
            x["card_id"] = card
            x["arcano"] = "menor" if card.endswith(PALOS) else "mayor"
            x["variante"] = nota
            x["estado"] = REVISADA
            cambios += 1
        else:
            x["variante"] = nota
    with open(DESTINO, "w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, columnas)
        w.writeheader()
        w.writerows(filas)
    print(f"{cambios} cartas etiquetadas -> {DESTINO}")


if __name__ == "__main__":
    main()
