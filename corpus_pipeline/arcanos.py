"""Catálogo de los 78 arcanos para el pipeline de corpus.

Los 22 mayores son espejo del catálogo canónico de la app (CanonicalArcana.kt),
que es la fuente de verdad: si se agrega un alias allí, replicarlo aquí.
Los 56 menores (ids como ``ace_of_cups``, ``knight_of_wands``) se generan por
combinación de rango y palo; la app todavía no los incluye.
"""

import unicodedata

ALIAS_POR_ARCANO: dict[str, list[str]] = {
    "the_fool": ["El Loco", "The Fool", "Le Mat", "Le Fou", "Il Matto", "El Bufón"],
    "the_magician": ["El Mago", "The Magician", "Le Bateleur", "Il Bagatto", "El Prestidigitador"],
    "the_high_priestess": [
        "La Sacerdotisa",
        "The High Priestess",
        "La Papesse",
        "La Papisa",
        "La Papessa",
    ],
    "the_empress": ["La Emperatriz", "The Empress", "L'Impératrice"],
    "the_emperor": ["El Emperador", "The Emperor", "L'Empereur"],
    "the_hierophant": [
        "El Papa",
        "The Hierophant",
        "Le Pape",
        "El Sumo Sacerdote",
        "El Hierofante",
    ],
    "the_lovers": ["Los Enamorados", "The Lovers", "L'Amoureux", "Los Amantes", "El Enamorado"],
    "the_chariot": ["El Carro", "The Chariot", "Le Chariot", "El Carruaje"],
    "justice": ["La Justicia", "Justice", "La Justice"],
    "the_hermit": ["El Ermitaño", "The Hermit", "L'Hermite", "El Eremita"],
    "wheel_of_fortune": [
        "La Rueda de la Fortuna",
        "Wheel of Fortune",
        "La Roue de Fortune",
        "La Rueda",
    ],
    "strength": ["La Fuerza", "Strength", "La Force", "La Fortaleza"],
    "the_hanged_man": ["El Colgado", "The Hanged Man", "Le Pendu", "El Ahorcado"],
    "death": ["La Muerte", "Death", "La Mort", "El Arcano Sin Nombre"],
    "temperance": ["La Templanza", "Temperance", "Tempérance"],
    "the_devil": ["El Diablo", "The Devil", "Le Diable", "El Demonio"],
    "the_tower": ["La Torre", "The Tower", "La Maison Dieu", "La Casa de Dios"],
    "the_star": ["La Estrella", "The Star", "L'Étoile"],
    "the_moon": ["La Luna", "The Moon", "La Lune"],
    "the_sun": ["El Sol", "The Sun", "Le Soleil"],
    "judgement": ["El Juicio", "Judgement", "Le Jugement", "El Ángel"],
    "the_world": ["El Mundo", "The World", "Le Monde"],
}


IDS_MAYORES: list[str] = list(ALIAS_POR_ARCANO)

# --- Arcanos menores (56): rango x palo, con variantes por idioma y tradición ---
# Las formas se pliegan (sin acentos ni apóstrofos), así que "Deux d'Épée" y
# "deux d epee" son la misma clave.
RANGOS: dict[str, dict[str, list[str]]] = {
    "ace": {"es": ["As"], "en": ["Ace"], "fr": ["As"], "it": ["Asso"]},
    "two": {"es": ["Dos"], "en": ["Two"], "fr": ["Deux"], "it": ["Due"]},
    "three": {"es": ["Tres"], "en": ["Three"], "fr": ["Trois"], "it": ["Tre"]},
    "four": {"es": ["Cuatro"], "en": ["Four"], "fr": ["Quatre"], "it": ["Quattro"]},
    "five": {"es": ["Cinco"], "en": ["Five"], "fr": ["Cinq"], "it": ["Cinque"]},
    "six": {"es": ["Seis"], "en": ["Six"], "fr": ["Six"], "it": ["Sei"]},
    "seven": {"es": ["Siete"], "en": ["Seven"], "fr": ["Sept"], "it": ["Sette"]},
    "eight": {"es": ["Ocho"], "en": ["Eight"], "fr": ["Huit"], "it": ["Otto"]},
    "nine": {"es": ["Nueve"], "en": ["Nine"], "fr": ["Neuf"], "it": ["Nove"]},
    "ten": {"es": ["Diez"], "en": ["Ten"], "fr": ["Dix"], "it": ["Dieci"]},
    "page": {
        "es": ["Sota", "Paje", "Princesa"],
        "en": ["Page", "Princess", "Knave"],
        "fr": ["Valet"],
        "it": ["Fante"],
    },
    "knight": {
        "es": ["Caballo", "Caballero"],
        "en": ["Knight"],
        "fr": ["Cavalier"],
        "it": ["Cavallo", "Cavaliere"],
    },
    "queen": {"es": ["Reina"], "en": ["Queen"], "fr": ["Reine"], "it": ["Regina"]},
    "king": {"es": ["Rey"], "en": ["King"], "fr": ["Roi"], "it": ["Re"]},
}

PALOS: dict[str, dict[str, list[str]]] = {
    "cups": {
        "es": ["Copas"],
        "en": ["Cups", "Chalices"],
        "fr": ["Coupe", "Coupes"],
        "it": ["Coppe"],
    },
    "swords": {"es": ["Espadas"], "en": ["Swords"], "fr": ["Épée", "Épées"], "it": ["Spade"]},
    "pentacles": {
        "es": ["Oros", "Pentáculos", "Monedas", "Discos"],
        "en": ["Pentacles", "Coins", "Disks", "Discs"],
        "fr": ["Denier", "Deniers"],
        "it": ["Denari"],
    },
    "wands": {
        "es": ["Bastos", "Varas"],
        "en": ["Wands", "Rods", "Staves", "Batons"],
        "fr": ["Bâton", "Bâtons"],
        "it": ["Bastoni"],
    },
}

_UNION = {"es": ["de"], "en": ["of"], "fr": ["de", "d"], "it": ["di", "de"]}


def _alias_menores() -> dict[str, list[str]]:
    resultado: dict[str, list[str]] = {}
    for rango, por_idioma in RANGOS.items():
        for palo, palos_idioma in PALOS.items():
            alias: list[str] = []
            for idioma, nombres_rango in por_idioma.items():
                for r in nombres_rango:
                    for p in palos_idioma[idioma]:
                        for union in _UNION[idioma]:
                            alias.append(f"{r} {union} {p}")
            resultado[f"{rango}_of_{palo}"] = alias
    return resultado


ALIAS_MENORES: dict[str, list[str]] = _alias_menores()
IDS_MENORES: list[str] = list(ALIAS_MENORES)
ALIAS_POR_ARCANO.update(ALIAS_MENORES)


def palo_de(card_id: str) -> str | None:
    """Palo de un arcano menor ('cups', 'swords'…), o None si es mayor."""
    # ojo: "wheel_of_fortune" también contiene "_of_" y es un mayor
    return card_id.rsplit("_of_", 1)[1] if card_id in ALIAS_MENORES else None


def plegar(texto: str) -> str:
    """Pliega acentos, mayúsculas y puntuación (mismo criterio que la app)."""
    sin_acentos = "".join(
        c for c in unicodedata.normalize("NFD", texto) if unicodedata.category(c) != "Mn"
    )
    limpio = "".join(c if c.isalnum() or c.isspace() else " " for c in sin_acentos.lower())
    return " ".join(limpio.split())


INDICE_ALIAS: dict[str, str] = {
    plegar(alias): card_id for card_id, aliases in ALIAS_POR_ARCANO.items() for alias in aliases
}


# Nombres de arcanos que en el habla corriente son frases comunes ("el mundo es
# mutable", "la luna llena"). En texto hablado solo cuentan si el fragmento
# habla de cartas; en rótulos y títulos se aceptan siempre.
ALIAS_AMBIGUOS: frozenset[str] = frozenset(
    plegar(a)
    for a in (
        "El Mundo", "The World", "El Sol", "The Sun", "La Luna", "The Moon",
        "La Muerte", "Death", "La Fuerza", "Strength", "La Justicia", "Justice",
        "El Juicio", "La Estrella", "La Torre", "El Carro", "El Papa", "La Rueda",
        "El Loco", "El Diablo", "El Demonio", "El Ángel", "La Fortaleza",
        "La Templanza", "Los Amantes", "El Enamorado",
    )
)  # fmt: skip

_PALABRAS_DE_CARTA = (
    " carta", " cartas", " arcano", " arcanos", " triunfo", " triunfos",
    " trionfi", " naipe", " naipes", " lamina",
)  # fmt: skip
# "tarot" y "baraja" no cuentan como contexto: en estas clases aparecen en casi
# todo fragmento ("el tarot entra en otro mundo…") y dejaban pasar falsos.


_RAICES_DE_CARTA = frozenset(p.strip() for p in _PALABRAS_DE_CARTA)
DISTANCIA_CONTEXTO = 6  # palabras
_ARTICULOS = frozenset({"el", "la", "los", "las", "the"})


def _con_contexto_de_carta(tokens: list[str], alias: str) -> bool:
    """¿Alguna aparición del alias tiene una palabra de carta a pocas palabras?"""
    partes = alias.split()
    n = len(partes)
    for i in range(len(tokens) - n + 1):
        if tokens[i : i + n] == partes:
            ventana = tokens[max(0, i - DISTANCIA_CONTEXTO) : i + n + DISTANCIA_CONTEXTO]
            if any(t in _RAICES_DE_CARTA for t in ventana):
                return True
    return False


def cartas_mencionadas(texto: str, aceptar_ambiguos: bool = True) -> list[str]:
    """IDs canónicos de los arcanos mencionados en un texto.

    Con ``aceptar_ambiguos=False`` (texto hablado), los nombres que también son
    frases comunes (ver ``ALIAS_AMBIGUOS``) solo cuentan si cerca aparece una
    palabra de carta: "la carta del mundo" sí, "el mundo antiguo" no.
    """
    plegado = plegar(texto)
    plano = f" {plegado} "
    tokens = plegado.split()
    encontradas = []
    for alias, card_id in INDICE_ALIAS.items():
        if card_id in encontradas:
            continue
        if not aceptar_ambiguos and alias in ALIAS_AMBIGUOS:
            # se busca el núcleo sin artículo: "la carta DEL mundo" no contiene
            # "el mundo", pero sí "mundo" junto a "carta"
            partes = alias.split()
            nucleo = " ".join(partes[1:]) if partes[0] in _ARTICULOS and len(partes) > 1 else alias
            if _con_contexto_de_carta(tokens, nucleo):
                encontradas.append(card_id)
        elif f" {alias} " in plano:
            encontradas.append(card_id)
    return encontradas
