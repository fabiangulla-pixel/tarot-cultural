"""Mazos añadidos desde Wikimedia Commons, con la regla de etiquetado de cada uno.

Las etiquetas salen del título del archivo en Commons y después se revisan a
ojo en hojas de contactos (`hojas.py`). Donde el título no basta para saber la
carta (orden de las figuras 11-14, por ejemplo) la regla lo dice y la hoja lo
confirma. Una carta sin equivalente real en el catálogo de 78 queda sin
`card_id`: no se fuerza a un arcano equivocado.

El Besanzón de Arnoult de Commons NO se añade: son los mismos archivos que el
«marseille» de la base (Lequart, París, c. 1890), y medirlo como mazo aparte
inflaría los resultados.

Uso:
    python mazos_nuevos.py --destino C:/dev/arcanapp_vision/commons
"""

import argparse
import csv
import re
from pathlib import Path

import commons

MAYORES_MARSELLA = [
    "the_fool",
    "the_magician",
    "the_high_priestess",
    "the_empress",
    "the_emperor",
    "the_hierophant",
    "the_lovers",
    "the_chariot",
    "justice",
    "the_hermit",
    "wheel_of_fortune",
    "strength",
    "the_hanged_man",
    "death",
    "temperance",
    "the_devil",
    "the_tower",
    "the_star",
    "the_moon",
    "the_sun",
    "judgement",
    "the_world",
]
RANGOS = {
    1: "ace",
    2: "two",
    3: "three",
    4: "four",
    5: "five",
    6: "six",
    7: "seven",
    8: "eight",
    9: "nine",
    10: "ten",
}
NOMBRE_RANGO = {
    "ace": "ace",
    "two": "two",
    "three": "three",
    "four": "four",
    "five": "five",
    "six": "six",
    "seven": "seven",
    "eight": "eight",
    "nine": "nine",
    "ten": "ten",
    "jack": "page",
    "knave": "page",
    "page": "page",
    "knight": "knight",
    "queen": "queen",
    "king": "king",
}
PALO_INGLES = {
    "batons": "wands",
    "staves": "wands",
    "arrows": "wands",
    "wands": "wands",
    "coins": "pentacles",
    "pentacles": "pentacles",
    "cups": "cups",
    "swords": "swords",
    "sword": "swords",
    "spades": "swords",
}
# Letra de palo de los escaneos franceses: Bâtons, Coupes, Deniers, Épées.
PALO_LETRA = {"B": "wands", "C": "cups", "D": "pentacles", "E": "swords"}


def menor(rango, palo):
    return f"{rango}_of_{palo}"


def figura_por_numero(n, orden):
    """Rango de 1 a 14; `orden` fija qué figura es el 11 y cuál el 12."""
    if n <= 10:
        return RANGOS[n]
    return orden[n - 11]


ORDEN_ESTANDAR = ("page", "knight", "queen", "king")


# --- reglas por mazo -------------------------------------------------------


def minchiate(titulo):
    """Minchiate florentina: 41 triunfos; los que no tienen par quedan fuera."""
    m = re.search(r"Trumps - (?:(\d\d) - )?([^.]+?)\s*-?\.jpg$", titulo)
    if m:
        nombre = m.group(2).strip()
        equivalentes = {
            "Il Matto": ("the_fool", ""),
            "Papa uno": ("the_magician", "Papa uno: el Bagatto de la Minchiate"),
            "Papa cinque": ("the_lovers", "Papa cinque: el Amor de la Minchiate"),
            "La Temperanza": ("temperance", ""),
            "La Forza": ("strength", ""),
            "La Giustizia": ("justice", ""),
            "La Ruota della Fortuna": ("wheel_of_fortune", ""),
            "Il Carro": ("the_chariot", "numerado X en la Minchiate"),
            "Il Gobbo": ("the_hermit", "Il Gobbo: el viejo con muletas y reloj de arena"),
            "L'Impiccato": ("the_hanged_man", ""),
            "La Morte": ("death", ""),
            "Il Diavolo": ("the_devil", ""),
            "La Casa del Diavolo": ("the_tower", "La Casa del Diavolo"),
            "La Stella": ("the_star", ""),
            "La Luna": ("the_moon", ""),
            "Il Sole": ("the_sun", ""),
            "Il Mondo": ("the_world", ""),
            "Le Trombe": ("judgement", "Le Trombe: el Juicio de la Minchiate"),
        }
        if nombre in equivalentes:
            return equivalentes[nombre]
        return None, f"sin equivalencia: triunfo propio de la Minchiate ({nombre})"
    m = re.search(r"- (Batons|Coins|Cups|Swords) - (\d\d)(?: - (\w+))?\.jpg$", titulo)
    if m:
        palo = PALO_INGLES[m.group(1).lower()]
        n = int(m.group(2))
        rango = RANGOS[n] if n <= 10 else NOMBRE_RANGO[m.group(3).lower()]
        if rango == "knight":
            return menor(rango, palo), "Variante: caballero híbrido (centauro o criatura marina)"
        return menor(rango, palo), ""
    return None, "no es una carta (reverso u otro)"


def cary_yale(titulo):
    t = titulo.removeprefix("File:")
    if "detail" in t or not t.startswith("Cary-Yale Tarot deck - "):
        return None, "detalle o archivo ajeno al mazo"
    nombre = t.removeprefix("Cary-Yale Tarot deck - ").removesuffix(".jpg")
    mayores = {
        "Chariot": "the_chariot",
        "Death": "death",
        "Judgement": "judgement",
        "Strength": "strength",
        "The Emperor": "the_emperor",
        "The Empress": "the_empress",
        "The Lovers": "the_lovers",
        "World": "the_world",
    }
    if nombre in mayores:
        return mayores[nombre], ""
    if nombre in ("Faith", "Hope", "Charity"):
        return None, f"sin equivalencia: virtud teologal ({nombre})"
    m = re.fullmatch(r"(\w+) of (\w+)", nombre)
    if not m:
        return None, f"sin regla para {nombre}"
    rango, palo = m.group(1).lower(), PALO_INGLES[m.group(2).lower()]
    if rango == "horsewoman":
        return menor("knight", palo), "Variante: amazona, la figura femenina a caballo"
    if rango == "damsel":
        return menor("page", palo), "Variante: doncella, la figura femenina de a pie"
    return menor(NOMBRE_RANGO[rango], palo), ""


def serie_letras(prefijo, mayor):
    """Dodal y Ben-Dov: B/C/D/E + 01-14 para menores, M o MA + 00-21 para mayores.

    El orden de las figuras 11-14 se confirmó en la hoja de contactos.
    """

    def regla(titulo):
        m = re.fullmatch(rf"File:{prefijo} ({mayor})(\d\d)\.jpg", titulo)
        if m:
            return MAYORES_MARSELLA[int(m.group(2))], ""
        m = re.fullmatch(rf"File:{prefijo} ([BCDE])(\d\d)\.jpg", titulo)
        if m:
            n = int(m.group(2))
            return menor(figura_por_numero(n, ORDEN_ESTANDAR), PALO_LETRA[m.group(1)]), ""
        return None, "duplicado, reverso o archivo ajeno"

    return regla


ROMANOS = {
    "LE MAT": 0,
    "I LE BATELEUR": 1,
    "II LA PAPESSE": 2,
    "II L'IMPÉRATRICE": 3,  # así está en Commons: es la III
    "IIII-L'EMPEREUR": 4,
    "V LE PAPE": 5,
    "VI L'AMOUREUX": 6,
    "VII LE CHARIOT": 7,
    "VIII LA JUSTICE": 8,
    "VIIII L'HERMITE": 9,
    "X LA ROUE DE FORTUNE": 10,
    "XI LA FORCE": 11,
    "XII LE PENDU": 12,
    "13 XIII": 13,
    "XIIII TEMPERANCE": 14,
    "XV LE DIABLE": 15,
    "XVI LA MAISON DE DIEU": 16,
    "XVII L'ETOILE": 17,
    "XVIII LA LUNE": 18,
    "XVIIII LE SOLEIL": 19,
    "XX LE JUGEMENT": 20,
    "XXI LE MONDE": 21,
}


def conver(titulo):
    m = re.fullmatch(r"File:(.+) Nicolas Conver Tarot 1760\.jpg", titulo)
    if not m:
        return None, "reedición o archivo ajeno"
    nombre = m.group(1)
    if nombre in ROMANOS:
        return MAYORES_MARSELLA[ROMANOS[nombre]], ""
    if nombre == "As BATON":
        return "ace_of_wands", ""
    if nombre == "As ÉPÉE":
        return "ace_of_swords", ""
    return None, f"sin regla para {nombre}"


def solesio(titulo):
    m = re.search(r"Solesio - 1865 - (\w+) of (\w+)\.jpg$", titulo)
    if m:
        r = m.group(1).lower()
        rango = RANGOS[int(r)] if r.isdigit() else NOMBRE_RANGO[r]
        return menor(rango, PALO_INGLES[m.group(2).lower()]), ""
    m = re.search(r"Solesio - 1865 - Trump - (\d\d) - ", titulo)
    if m:
        return MAYORES_MARSELLA[int(m.group(1))], ""
    return None, "reverso o archivo sin regla"


def rws_1910(titulo):
    m = re.fullmatch(r"File:RWS Tarot 1910 - (\d\d) [^.]+\.png", titulo)
    if m:
        # Numeración de Waite: VIII es la Fuerza y XI la Justicia.
        n = int(m.group(1))
        n = {8: 11, 11: 8}.get(n, n)
        return MAYORES_MARSELLA[n], ""
    m = re.fullmatch(r"File:RWS Tarot 1910 - (\w+) (\d\d)(?: \((\w+)\))?\.png", titulo)
    if m:
        n = int(m.group(2))
        rango = figura_por_numero(n, ORDEN_ESTANDAR)
        return menor(rango, PALO_INGLES[m.group(1).lower()]), ""
    return None, "archivo ajeno"


MAZOS = {
    "minchiate-florence": {
        "nombre": "Minchiate florentina (1860-1890)",
        "tradicion": "minchiate",
        "categorias": ["Category:Minchiate card deck - Florence - 1860-1890"],
        "regla": minchiate,
        "revisado": True,
    },
    "cary-yale": {
        "nombre": "Cary-Yale Visconti (c. 1440-1450)",
        "tradicion": "italiano",
        "categorias": ["Category:Cary-Yale Visconti Tarot"],
        "regla": cary_yale,
    },
    "dodal": {
        "nombre": "Jean Dodal, Lyon (c. 1701-1715)",
        "tradicion": "marsella",
        "categorias": ["Category:Tarot de Marseille - Jean Dodal"],
        "regla": serie_letras("Jean Dodal", "M"),
    },
    "ben-dov": {
        "nombre": "Tarot de Marsella restaurado por Yoav Ben-Dov (sobre Conver)",
        "tradicion": "marsella",
        "categorias": ["Category:Tarot de Marseille - Yoav Ben-Dov"],
        "regla": serie_letras("Ben-Dov", "MA"),
    },
    "conver-1760": {
        "nombre": "Nicolas Conver, Marsella (1760)",
        "tradicion": "marsella",
        "categorias": ["Category:Tarot de Marseille - Nicolas Conver 1760"],
        "regla": conver,
    },
    "solesio": {
        "nombre": "Tarot piamontés, Solesio (1865)",
        "tradicion": "piamontés",
        "categorias": ["Category:Piedmontese tarot deck - Solesio - 1865"],
        "regla": solesio,
    },
    "rws-1910": {
        "nombre": "Rider-Waite-Smith, otra impresión (1910)",
        "tradicion": "waite",
        "categorias": ["Category:Tarot cards"],
        "regla": rws_1910,
    },
}

COLUMNAS = [
    "mazo",
    "archivo",
    "card_id",
    "arcano",
    "variante",
    "estado",
    "licencia",
    "url_fuente",
]


def nombre_local(titulo):
    base = titulo.removeprefix("File:")
    return re.sub(r"[^\w.-]+", "_", base)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--destino", required=True)
    p.add_argument("--catalogo", default=None, help="CSV de salida")
    p.add_argument("--mazos", nargs="*", default=list(MAZOS))
    a = p.parse_args()
    destino = Path(a.destino)
    salida = Path(a.catalogo or destino / "catalogo_commons.csv")
    filas = []
    for mazo_id in a.mazos:
        mazo = MAZOS[mazo_id]
        titulos = []
        for cat in mazo["categorias"]:
            titulos += commons.miembros(cat)
        etiquetadas = [(t, *mazo["regla"](t)) for t in titulos]
        utiles = [t for t, c, _ in etiquetadas if c]
        meta = commons.info(utiles)
        for t, card_id, variante in etiquetadas:
            if not card_id:
                continue
            m = meta[t]
            archivo = nombre_local(t)
            commons.descargar(m["url"], destino / mazo_id / archivo)
            filas.append(
                {
                    "mazo": mazo_id,
                    "archivo": archivo,
                    "card_id": card_id,
                    "arcano": "menor" if "_of_" in card_id else "mayor",
                    "variante": variante,
                    "estado": (
                        "etiquetada por título de Commons; revisada en hoja de contactos"
                        if mazo.get("revisado")
                        else "etiquetada por título de Commons; pendiente hoja de contactos"
                    ),
                    "licencia": m["licencia"],
                    "url_fuente": m["pagina"],
                }
            )
        n = sum(1 for f in filas if f["mazo"] == mazo_id)
        sin = len(titulos) - n
        print(f"{mazo_id:20s} {n:3d} cartas etiquetadas, {sin} archivos fuera")
        # Punto de control tras cada mazo: la descarga dura horas y un corte
        # no debe perder el catálogo de los mazos ya terminados.
        escribir(salida, filas)
    print(f"{len(filas)} filas -> {salida}")


def escribir(salida, filas):
    temporal = salida.with_suffix(".tmp")
    with open(temporal, "w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, COLUMNAS)
        w.writeheader()
        w.writerows(filas)
    temporal.replace(salida)


if __name__ == "__main__":
    main()
