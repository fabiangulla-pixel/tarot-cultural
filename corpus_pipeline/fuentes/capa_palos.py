"""Capa común de los arcanos menores: por palo y por tipo de carta.

Solo hechos de historia de los naipes ampliamente establecidos, redactados con
cautela. Referencias generales (para quien edite estos textos):
- Mazo mameluco del palacio de Topkapi (Estambul), estudiado por L. A. Mayer (1939):
  cuatro palos —copas, monedas, espadas y palos de polo— y tres figuras.
- Noticias de naipes en Florencia y en el alto Rin en 1377.
- Primeras menciones de "trionfi" en cortes del norte de Italia hacia 1440.
- Mazo Sola Busca (c. 1490, Pinacoteca di Brera): el mazo antiguo completo más
  temprano con escenas figuradas en todos los menores.
- Rider-Waite-Smith (Londres, Rider, 1909): dibujos de Pamela Colman Smith bajo
  la dirección de A. E. Waite, ambos miembros de la Golden Dawn.
"""

from __future__ import annotations

PALOS: dict[str, dict] = {
    "cups": {
        "nombre": "Copas",
        "en": "Cups",
        "fr": "Coupe",
        "fr_union": "de",
        "it": "Coppe",
        "origen": (
            "La copa ya era uno de los cuatro palos de los naipes mamelucos, de los que se "
            "conserva un mazo en el palacio de Topkapi; en los palos latinos de Italia y "
            "España se mantuvo casi intacta: coppe, copas."
        ),
        "elemento": (
            "En la tradición ocultista de fines del siglo XIX, a la que pertenecían Waite y "
            "Smith, las copas se asociaron al agua; Waite lo recuerda a propósito del rey del "
            "palo, en cuyas figuras el agua aparece siempre."
        ),
        "social": (
            "La copa remite al banquete y a la liturgia: el vaso de la mesa cortesana y el "
            "cáliz del altar compartían forma y prestigio en la Europa medieval."
        ),
        "marsella": (
            "En el tarot de Marsella las copas numeradas no tienen escena: se apilan en "
            "columnas simétricas entre follaje."
        ),
        "literatura": None,
        "cierre": (
            "En el mazo de Waite y Smith, las copas ponen en escena vínculos, fiestas, "
            "duelos e imaginación."
        ),
    },
    "swords": {
        "nombre": "Espadas",
        "en": "Swords",
        "fr": "Épée",
        "fr_union": "d'",
        "it": "Spade",
        "origen": (
            "Las espadas proceden de los naipes mamelucos, donde eran hojas curvas; en Italia "
            "se dibujaron como largas hojas curvas que se entrecruzan y en España como "
            "espadas rectas."
        ),
        "elemento": (
            "En la tradición ocultista de fines del siglo XIX, a la que pertenecían Waite y "
            "Smith, las espadas se asociaron al aire."
        ),
        "social": (
            "La espada era el arma y el signo de la nobleza caballeresca: ceñirla en la "
            "ceremonia de investidura marcaba el ingreso en el estamento guerrero."
        ),
        "marsella": (
            "En el tarot de Marsella las espadas numeradas se dibujan como hojas curvas que "
            "forman un óvalo entrelazado; en los números impares, una espada recta ocupa el "
            "centro."
        ),
        "literatura": (
            "El romance caballeresco, de los ciclos artúricos a las novelas de caballerías, "
            "es el gran archivo literario de la espada como signo de rango y de prueba."
        ),
        "cierre": (
            "En el mazo de Waite y Smith, las espadas concentran las escenas de conflicto, "
            "juicio, duelo y decisión."
        ),
    },
    "pentacles": {
        "nombre": "Oros",
        "en": "Pentacles",
        "fr": "Denier",
        "fr_union": "de",
        "it": "Denari",
        "origen": (
            "Las monedas de los naipes mamelucos pasaron a Italia como denari y a España como "
            "oros; Waite las convirtió en pentáculos, discos con una estrella de cinco puntas "
            "grabada, y advierte que en los mazos antiguos este palo representaba el dinero."
        ),
        "elemento": (
            "En la tradición ocultista de fines del siglo XIX, a la que pertenecían Waite y "
            "Smith, los oros se asociaron a la tierra."
        ),
        "social": (
            "La moneda alude al comercio y a la banca de las ciudades italianas donde se "
            "difundieron los naipes; el denaro era la moneda corriente de la Italia medieval."
        ),
        "marsella": (
            "En el tarot de Marsella los oros (deniers) son discos ornamentados, con una flor "
            "en el centro, repartidos entre tallos y hojas."
        ),
        "literatura": None,
        "cierre": (
            "En el mazo de Waite y Smith, los oros reúnen las escenas del oficio, la casa, "
            "la riqueza y la pobreza."
        ),
    },
    "wands": {
        "nombre": "Bastos",
        "en": "Wands",
        "fr": "Bâton",
        "fr_union": "de",
        "it": "Bastoni",
        "origen": (
            "Los palos de polo de los naipes mamelucos, juego desconocido en la Europa de la "
            "época, se transformaron en bastones y garrotes: bastoni en Italia, bastos en "
            "España."
        ),
        "elemento": (
            "En la tradición ocultista de fines del siglo XIX, a la que pertenecían Waite y "
            "Smith, los bastos se asociaron al fuego; Waite insiste en que siempre tienen "
            "hojas porque es un palo de vida y de animación."
        ),
        "social": (
            "El basto es el instrumento del campo, del pastor y del caminante, y también la "
            "maza tosca: en la baraja quedó como el palo más rústico."
        ),
        "marsella": (
            "En el tarot de Marsella los bastos numerados se cruzan en haces entrelazados; en "
            "los números impares, un basto vertical ocupa el centro."
        ),
        "literatura": None,
        "cierre": (
            "En el mazo de Waite y Smith, los bastos ponen en escena el impulso, el viaje, la "
            "rivalidad y la carga."
        ),
    },
}

# Nombres de los rangos por idioma.
RANGOS: dict[str, dict[str, str]] = {
    "ace": {"es": "As", "en": "Ace", "fr": "As", "it": "Asso"},
    "two": {"es": "Dos", "en": "Two", "fr": "Deux", "it": "Due"},
    "three": {"es": "Tres", "en": "Three", "fr": "Trois", "it": "Tre"},
    "four": {"es": "Cuatro", "en": "Four", "fr": "Quatre", "it": "Quattro"},
    "five": {"es": "Cinco", "en": "Five", "fr": "Cinq", "it": "Cinque"},
    "six": {"es": "Seis", "en": "Six", "fr": "Six", "it": "Sei"},
    "seven": {"es": "Siete", "en": "Seven", "fr": "Sept", "it": "Sette"},
    "eight": {"es": "Ocho", "en": "Eight", "fr": "Huit", "it": "Otto"},
    "nine": {"es": "Nueve", "en": "Nine", "fr": "Neuf", "it": "Nove"},
    "ten": {"es": "Diez", "en": "Ten", "fr": "Dix", "it": "Dieci"},
    "page": {"es": "Sota", "en": "Page", "fr": "Valet", "it": "Fante", "es_alt": "Paje"},
    "knight": {"es": "Caballo", "en": "Knight", "fr": "Cavalier", "it": "Cavallo",
               "es_alt": "Caballero"},
    "queen": {"es": "Reina", "en": "Queen", "fr": "Reine", "it": "Regina"},
    "king": {"es": "Rey", "en": "King", "fr": "Roi", "it": "Re"},
}  # fmt: skip

FIGURAS = {"page", "knight", "queen", "king"}

# Contexto histórico según el tipo de carta.
HISTORIA_TIPO: dict[str, str] = {
    "ace": (
        "En las barajas de palos latinos el as presenta un único signo del palo en gran "
        "tamaño; Waite y Smith lo convirtieron en una mano que surge de una nube."
    ),
    "numero": (
        "Los números son la parte más antigua del tarot: la baraja de cuatro palos circulaba "
        "en Europa desde fines del siglo XIV, y los triunfos —los futuros arcanos mayores— se "
        "le añadieron en las cortes del norte de Italia hacia 1440."
    ),
    "figura": (
        "Los naipes mamelucos tenían tres figuras por palo; en Italia se fijaron el rey, el "
        "caballo y la sota, y el tarot añadió la reina, de modo que cada palo tiene cuatro. "
        "La baraja española conserva las tres antiguas: sota, caballo y rey."
    ),
}

PINTURA_RWS: dict[str, str] = {
    "numero": (
        "Pamela Colman Smith dio una escena con figuras a cada carta numerada, algo raro "
        "antes de 1909; el gran precedente es el mazo Sola Busca (c. 1490), el primero "
        "conservado completo con escenas en todos los menores."
    ),
    "ace": (
        "Los ases de Pamela Colman Smith (1909) comparten una misma fórmula: una mano que "
        "surge de una nube y presenta el signo del palo sobre un paisaje."
    ),
    "figura": (
        "En el mazo de Pamela Colman Smith (1909) las figuras de corte aparecen en paisajes "
        "propios de su palo: el agua para las copas, el viento y las nubes para las espadas, "
        "el jardín y el campo para los oros, el desierto para los bastos."
    ),
}

LITERATURA_COMUN = (
    "Italo Calvino, en *El castillo de los destinos cruzados* (1973), usa las cartas del "
    "tarot —menores incluidos— como piezas para combinar relatos: una figura de corte o un "
    "número pueden volverse personaje, objeto o giro de la historia."
)


def tipo_de(rango: str) -> str:
    if rango == "ace":
        return "ace"
    return "figura" if rango in FIGURAS else "numero"
