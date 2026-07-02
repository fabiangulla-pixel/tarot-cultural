"""Catálogo de arcanos mayores para el pipeline de corpus.

Espejo del catálogo canónico de la app (CanonicalArcana.kt), que es la
fuente de verdad. Si se agrega un alias allí, replicarlo aquí.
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


def cartas_mencionadas(texto: str) -> list[str]:
    """IDs canónicos de los arcanos mencionados en un texto."""
    plano = f" {plegar(texto)} "
    encontradas = []
    for alias, card_id in INDICE_ALIAS.items():
        if f" {alias} " in plano and card_id not in encontradas:
            encontradas.append(card_id)
    return encontradas
