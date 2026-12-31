"""Capa de mitología, tradición esotérica y lecturas externas para las 78 fichas.

Criterio editorial (el mismo del resto de ArcanApp): se cuenta la HISTORIA de las
lecturas mitológicas y esotéricas del tarot (quién asoció qué, cuándo y con qué
fundamento), no se usan para adivinar. Las correspondencias cabalísticas y
astrológicas no vienen de los naipes del siglo XV: las inventaron autores de los
siglos XVIII y XIX (Court de Gébelin, Lévi, la Golden Dawn), y así se dice.

Las correspondencias salen de TABLAS (no se escriben a mano carta por carta) para
que no haya erratas entre fichas. Las referencias externas viven en REFERENCIAS;
sus enlaces se comprueban con ``python -m fuentes.verificar_enlaces``.

Formato de una lectura externa: «cita» o «cita <url>». La app muestra la cita y,
si trae url, la abre al tocarla.
"""

from __future__ import annotations

# ---------------------------------------------------------------------------
# Referencias externas
# ---------------------------------------------------------------------------

W = "https://es.wikipedia.org/wiki/"

REFERENCIAS: dict[str, tuple[str, str | None]] = {
    # Fuentes primarias (dominio público, con facsímil o texto completo)
    "waite": (
        "A. E. Waite, The Pictorial Key to the Tarot (1910). Texto completo en inglés",
        "https://www.gutenberg.org/ebooks/43548",
    ),
    "levi": (
        "Éliphas Lévi, Dogme et rituel de la haute magie (1854-1856), t. II, ed. de 1861. Facsímil",
        "https://archive.org/details/dogmeetrituelde01lvgoog",
    ),
    "gebelin": (
        "Antoine Court de Gébelin, Monde primitif, t. VIII (1781): el ensayo que inventó "
        "el origen egipcio del tarot. Facsímil",
        "https://archive.org/details/mondeprimitifana08cour",
    ),
    "papus": (
        "Papus, Le Tarot des bohémiens (1889), trad. inglesa de 1896",
        "https://sacred-texts.com/tarot/tob/index.htm",
    ),
    "mathers": (
        "S. L. MacGregor Mathers, The Tarot (1888), folleto de uno de los fundadores de la "
        "Golden Dawn",
        "https://sacred-texts.com/tarot/mathers/index.htm",
    ),
    "yetzira": (
        "Séfer Yetzirá, trad. inglesa de W. W. Westcott (1887): el libro de las 22 letras "
        "que la tradición ocultista unió a los triunfos",
        "https://sacred-texts.com/jud/yetzirah.htm",
    ),
    "ripa": (
        "Cesare Ripa, Iconologia (ed. 1611): el gran repertorio de alegorías del Barroco. Facsímil",
        "https://archive.org/details/bub_gb_04fGx0rKtX4C",
    ),
    "boecio": (
        "Boecio, La consolación de la filosofía (c. 524), libro II: la rueda de Fortuna. "
        "Trad. inglesa",
        "https://www.gutenberg.org/ebooks/14328",
    ),
    "westcott": (
        "Sepher Yetzirah, trad. de W. Wynn Westcott (Londres, 1893), con los treinta y dos "
        "senderos de la sabiduría. Facsímil",
        "https://archive.org/details/sepheryetzirahb00rittgoog",
    ),
    "kabbalah_unveiled": (
        "S. L. MacGregor Mathers, The Kabbalah Unveiled (Londres, 1887), introducción",
        "https://archive.org/details/KabbalahUnveiled",
    ),
    "equinox": (
        "«A Description of the Cards of the Tarot» (Libro T), en The Equinox, vol. I, n.º 8 "
        "(Londres, 1912)",
        "https://archive.org/details/oto-equinox-vol-1-no-01-10",
    ),
    "falconnier": (
        "R. Falconnier, Les XXII lames hermétiques du tarot divinatoire (París, 1896): la "
        "primera baraja dibujada como si fuera egipcia",
        None,
    ),
    "budge": (
        "E. A. Wallis Budge, The Gods of the Egyptians (Londres, 1904), 2 tomos",
        "https://archive.org/details/cu31924092320500",
    ),
    # Estudios (sin enlace: libros con derechos vigentes)
    "dummett": (
        "Michael Dummett, The Game of Tarot (Londres: Duckworth, 1980): el estudio que "
        "estableció el origen del tarot como juego de naipes",
        None,
    ),
    "wicked": (
        "Ronald Decker, Thierry Depaulis y Michael Dummett, A Wicked Pack of Cards: The "
        "Origins of the Occult Tarot (1996)",
        None,
    ),
    "farley": ("Helen Farley, A Cultural History of Tarot (Londres: I. B. Tauris, 2009)", None),
    "seznec": (
        "Jean Seznec, Los dioses de la Antigüedad en la Edad Media y el Renacimiento "
        "(Madrid: Taurus)",
        None,
    ),
    "scholem": (
        "Gershom Scholem, Las grandes tendencias de la mística judía (Madrid: Siruela)",
        None,
    ),
    "regardie": (
        "Israel Regardie, The Golden Dawn (1937-1940): publica el «Libro T» con las "
        "correspondencias de la orden",
        None,
    ),
    "crowley": ("Aleister Crowley, The Book of Thoth (1944)", None),
    "weston": (
        "Jessie L. Weston, From Ritual to Romance (1920): relaciona los cuatro palos con los "
        "objetos de la leyenda del Grial",
        None,
    ),
    # Enciclopedia (es.wikipedia), para una primera consulta
    "w_tarot": ("Wikipedia: Tarot", W + "Tarot"),
    "w_mayores": ("Wikipedia: Arcanos mayores", W + "Arcanos_mayores"),
    "w_menores": ("Wikipedia: Arcanos menores", W + "Arcanos_menores"),
    "w_marsella": ("Wikipedia: Tarot de Marsella", W + "Tarot_de_Marsella"),
    "w_rws": ("Wikipedia: Tarot Rider-Waite", W + "Tarot_Rider-Waite"),
    "w_visconti": ("Wikipedia: Tarot Visconti-Sforza", W + "Tarot_Visconti-Sforza"),
    "w_solabusca": ("Wikipedia: Tarot Sola Busca", W + "Tarot_Sola_Busca"),
    "w_thoth": ("Wikipedia: Tarot Thoth", W + "Tarot_Thoth"),
    "w_levi": ("Wikipedia: Éliphas Lévi", W + "Eliphas_L%C3%A9vi"),
    "w_papus": ("Wikipedia: Papus", W + "Papus"),
    "w_etteilla": ("Wikipedia: Etteilla", W + "Etteilla"),
    "w_wirth": ("Wikipedia: Oswald Wirth", W + "Oswald_Wirth"),
    "w_crowley": ("Wikipedia: Aleister Crowley", W + "Aleister_Crowley"),
    "w_waite": ("Wikipedia: Arthur Edward Waite", W + "Arthur_Edward_Waite"),
    "w_smith": ("Wikipedia: Pamela Colman Smith", W + "Pamela_Colman_Smith"),
    "w_cabala": ("Wikipedia: Cábala (judaísmo)", W + "Cabala_(judaismo)"),
    "w_arbol": ("Wikipedia: Árbol de la vida (Cábala)", W + "Arbol_de_la_vida_(Cabala)"),
    "w_sefirot": ("Wikipedia: Sefirot", W + "Sefirot"),
    "w_yetzira": ("Wikipedia: Séfer Ietzirá", W + "S%C3%A9fer_Ietzir%C3%A1"),
    "w_hebreo": ("Wikipedia: Alfabeto hebreo", W + "Alfabeto_hebreo"),
    "w_hermetismo": ("Wikipedia: Hermetismo", W + "Hermetismo"),
    "w_fortuna": ("Wikipedia: Fortuna (diosa)", W + "Fortuna_(diosa)"),
    "w_rueda": ("Wikipedia: Rueda de la Fortuna", W + "Rueda_de_la_Fortuna"),
    "w_boecio": ("Wikipedia: La consolación de la filosofía", W + "Consolacion_de_la_filosofia"),
    "w_virtudes": ("Wikipedia: Virtudes cardinales", W + "Virtudes_cardinales"),
    "w_astrea": ("Wikipedia: Astrea", W + "Astrea"),
    "w_hecate": ("Wikipedia: Hécate", W + "Hecate"),
    "w_ishtar": ("Wikipedia: Ishtar", W + "Ishtar"),
    "w_babel": ("Wikipedia: Torre de Babel", W + "Torre_de_Babel"),
    "w_danza": ("Wikipedia: Danza de la muerte", W + "Danza_de_la_muerte"),
    "w_baphomet": ("Wikipedia: Baphomet", W + "Baphomet"),
    "w_juana": ("Wikipedia: Papisa Juana", W + "Papisa_Juana"),
    "w_tetramorfos": ("Wikipedia: Tetramorfos", W + "Tetramorfos"),
    "w_hermanubis": ("Wikipedia: Hermanubis", W + "Hermanubis"),
    "w_grial": ("Wikipedia: Grial", W + "Grial"),
    "w_naipe": ("Wikipedia: Naipe", W + "Naipe"),
}


def ordenar(claves: list[str]) -> list[str]:
    """Fuentes de época primero, luego estudios y al final la enciclopedia."""

    def grupo(clave: str) -> int:
        if clave.startswith("w_"):
            return 2
        return 1 if REFERENCIAS[clave][1] is None else 0

    return sorted(dict.fromkeys(claves), key=grupo)


def lectura(clave: str) -> str:
    cita, url = REFERENCIAS[clave]
    return f"{cita} <{url}>" if url else cita


# ---------------------------------------------------------------------------
# Tablas de correspondencias
# ---------------------------------------------------------------------------

SEFIROT = {
    "Kéter": "la corona",
    "Jojmá": "la sabiduría",
    "Biná": "el entendimiento",
    "Jésed": "la misericordia",
    "Guevurá": "el rigor",
    "Tiféret": "la belleza",
    "Nétsaj": "la victoria",
    "Hod": "el esplendor",
    "Yesod": "el fundamento",
    "Maljut": "el reino",
}

# Golden Dawn (Libro T): letra hebrea, atribución y sendero del Árbol de la Vida.
# El sendero n une las dos séfiras indicadas (numeración 11-32 de la orden).
GOLDEN_DAWN: dict[str, tuple[str, str, int, str, str]] = {
    "the_fool": ("Álef", "el elemento aire", 11, "Kéter", "Jojmá"),
    "the_magician": ("Bet", "el planeta Mercurio", 12, "Kéter", "Biná"),
    "the_high_priestess": ("Guímel", "la Luna", 13, "Kéter", "Tiféret"),
    "the_empress": ("Dálet", "el planeta Venus", 14, "Jojmá", "Biná"),
    "the_emperor": ("He", "el signo de Aries", 15, "Jojmá", "Tiféret"),
    "the_hierophant": ("Vav", "el signo de Tauro", 16, "Jojmá", "Jésed"),
    "the_lovers": ("Zayin", "el signo de Géminis", 17, "Biná", "Tiféret"),
    "the_chariot": ("Jet", "el signo de Cáncer", 18, "Biná", "Guevurá"),
    "strength": ("Tet", "el signo de Leo", 19, "Jésed", "Guevurá"),
    "the_hermit": ("Yod", "el signo de Virgo", 20, "Jésed", "Tiféret"),
    "wheel_of_fortune": ("Kaf", "el planeta Júpiter", 21, "Jésed", "Nétsaj"),
    "justice": ("Lámed", "el signo de Libra", 22, "Guevurá", "Tiféret"),
    "the_hanged_man": ("Mem", "el elemento agua", 23, "Guevurá", "Hod"),
    "death": ("Nun", "el signo de Escorpio", 24, "Tiféret", "Nétsaj"),
    "temperance": ("Sámej", "el signo de Sagitario", 25, "Tiféret", "Yesod"),
    "the_devil": ("Ayin", "el signo de Capricornio", 26, "Tiféret", "Hod"),
    "the_tower": ("Pe", "el planeta Marte", 27, "Nétsaj", "Hod"),
    "the_star": ("Tsadi", "el signo de Acuario", 28, "Nétsaj", "Yesod"),
    "the_moon": ("Qof", "el signo de Piscis", 29, "Nétsaj", "Maljut"),
    "the_sun": ("Resh", "el Sol", 30, "Hod", "Yesod"),
    "judgement": ("Shin", "el elemento fuego", 31, "Hod", "Maljut"),
    "the_world": ("Tav", "el planeta Saturno", 32, "Yesod", "Maljut"),
}

# Sistema francés de Lévi (1856), seguido por Papus y Oswald Wirth: el Mago abre
# el alfabeto y el Loco va entre el XX y el XXI.
LEVI: dict[str, str] = {
    "the_magician": "Álef",
    "the_high_priestess": "Bet",
    "the_empress": "Guímel",
    "the_emperor": "Dálet",
    "the_hierophant": "He",
    "the_lovers": "Vav",
    "the_chariot": "Zayin",
    "justice": "Jet",
    "the_hermit": "Tet",
    "wheel_of_fortune": "Yod",
    "strength": "Kaf",
    "the_hanged_man": "Lámed",
    "death": "Mem",
    "temperance": "Nun",
    "the_devil": "Sámej",
    "the_tower": "Ayin",
    "the_star": "Pe",
    "the_moon": "Tsadi",
    "the_sun": "Qof",
    "judgement": "Resh",
    "the_fool": "Shin",
    "the_world": "Tav",
}

NOMBRE_MAYOR = {
    "the_fool": "El Loco",
    "the_magician": "El Mago",
    "the_high_priestess": "La Sacerdotisa",
    "the_empress": "La Emperatriz",
    "the_emperor": "El Emperador",
    "the_hierophant": "El Papa",
    "the_lovers": "Los Enamorados",
    "the_chariot": "El Carro",
    "justice": "La Justicia",
    "the_hermit": "El Ermitaño",
    "wheel_of_fortune": "La Rueda de la Fortuna",
    "strength": "La Fuerza",
    "the_hanged_man": "El Colgado",
    "death": "La Muerte",
    "temperance": "La Templanza",
    "the_devil": "El Diablo",
    "the_tower": "La Torre",
    "the_star": "La Estrella",
    "the_moon": "La Luna",
    "the_sun": "El Sol",
    "judgement": "El Juicio",
    "the_world": "El Mundo",
}


def _minuscula(nombre: str) -> str:
    """«La Torre» → «la Torre», para usar el nombre dentro de una frase."""
    return nombre[0].lower() + nombre[1:]


def esoterico_mayor(card_id: str) -> list[str]:
    """Las dos correspondencias cabalísticas canónicas, generadas por tabla."""
    nombre = NOMBRE_MAYOR[card_id]
    letra_gd, atribucion, sendero, s1, s2 = GOLDEN_DAWN[card_id]
    if card_id == "the_fool":
        levi = (
            "Éliphas Lévi (1856) unió los 22 triunfos a las 22 letras del alfabeto hebreo, "
            "que el Séfer Yetzirá presenta como los materiales de la creación. Como el Loco "
            "no lleva número, Lévi lo colocó entre el XX y el XXI, con la letra Shin; Papus "
            "y Oswald Wirth siguieron ese orden."
        )
    else:
        levi = (
            "Éliphas Lévi (1856) unió los 22 triunfos a las 22 letras del alfabeto hebreo, "
            "que el Séfer Yetzirá presenta como los materiales de la creación. En su "
            f"sistema, que siguieron Papus y Oswald Wirth, {_minuscula(nombre)} lleva la letra "
            f"{LEVI[card_id]}."
        )
    destinatario = "Al " + nombre[3:] if nombre.startswith("El ") else "A " + _minuscula(nombre)
    gd = (
        "La Golden Dawn (Londres, 1888) rehízo esa correspondencia empezando por el Loco. "
        f"{destinatario} le asignó la letra {letra_gd}, {atribucion} y "
        f"el sendero {sendero} del Árbol de la Vida, que une {s1} ({SEFIROT[s1]}) con "
        f"{s2} ({SEFIROT[s2]}). Waite conocía "
        "ese sistema, pero en 1910 escribió que no adoptaba las letras hebreas porque «casi todas "
        "las atribuciones son erróneas»."
    )
    return [levi, gd]


# ---------------------------------------------------------------------------
# Mayores: mitología, notas esotéricas propias y lecturas
# ---------------------------------------------------------------------------

MAYORES: dict[str, dict[str, list[str]]] = {
    "the_fool": {
        "mito": [
            "El loco de corte y la Fiesta de los Locos medieval, en la que por un día se "
            "invertían las jerarquías, son el trasfondo más cercano de la figura.",
            "Erasmo dio voz a la Locura (Moria) en su Elogio de la locura (1511): una diosa "
            "que se jacta de mover el mundo. El naipe comparte esa ambigüedad entre la "
            "necedad y una sabiduría que no cabe en las reglas.",
        ],
        "eso": [
            "Para Court de Gébelin (1781) era «la Locura», sin número porque no tiene lugar "
            "fijo. Esa falta de número es la que obligó a cada sistema esotérico a decidir "
            "dónde ponerlo: al final (Lévi) o al principio (Golden Dawn).",
        ],
        "lecturas": ["w_mayores", "gebelin", "levi", "wicked"],
    },
    "the_magician": {
        "mito": [
            "En los mazos antiguos es un prestidigitador de feria (bagatto, bateleur) con "
            "cubiletes sobre la mesa. La lectura ocultista lo convirtió en mago y lo puso "
            "bajo el signo de Hermes-Mercurio, dios de los caminos, del comercio y de los "
            "tramposos.",
            "Hermes Trismegisto, el sabio legendario al que se atribuyeron los textos "
            "herméticos, es la figura que los ocultistas del siglo XIX quisieron ver detrás "
            "del naipe.",
        ],
        "eso": [
            "Waite y Smith le dieron los cuatro emblemas de los palos sobre la mesa (copa, "
            "espada, oro y vara) y el gesto de una mano hacia el cielo y otra hacia la "
            "tierra, que la tradición hermética resume en «lo que está arriba es como lo "
            "que está abajo».",
        ],
        "lecturas": ["w_mayores", "w_hermetismo", "waite", "levi", "seznec"],
    },
    "the_high_priestess": {
        "mito": [
            "La Papisa de Marsella remite a la leyenda de la papisa Juana, una mujer que "
            "habría llegado al papado disfrazada; la recogió Martín de Opava en el siglo "
            "XIII. Gertrude Moakley propuso en 1966 otra fuente: Manfreda Visconti, elegida "
            "«papisa» por la secta de los guillermitas y quemada hacia 1300.",
            "Waite la vistió como Isis velada, la diosa de la que Plutarco cuenta que nadie "
            "había levantado su velo, y la sentó entre las dos columnas del templo de "
            "Salomón, Boaz y Jaquín (1 Reyes 7, 21).",
        ],
        "eso": [
            "Court de Gébelin la rebautizó «la Gran Sacerdotisa»; de ahí viene el High "
            "Priestess de Waite. Waite la relacionó además con la Shejiná, la presencia "
            "divina de la Cábala.",
        ],
        "lecturas": ["w_juana", "w_visconti", "waite", "gebelin", "scholem"],
    },
    "the_empress": {
        "mito": [
            "Las figuras imperiales del tarot copian el ceremonial del Sacro Imperio: el "
            "águila del escudo es el ave de Júpiter que Roma heredó a los emperadores.",
            "Waite le dio un escudo con el signo de Venus y la sentó en un campo de trigo: "
            "suma a la emperatriz los atributos de Venus y de Ceres, diosa de la cosecha.",
        ],
        "eso": [
            "En el sendero que une la sabiduría y el entendimiento, la Golden Dawn la leyó "
            "como la unión de los principios masculino y femenino, de la que nace todo lo "
            "demás.",
        ],
        "lecturas": ["w_mayores", "waite", "seznec", "farley"],
    },
    "the_emperor": {
        "mito": [
            "El Emperador del tarot es el del Sacro Imperio Romano Germánico, cuyo poder se "
            "presentaba como continuación del de Roma; el águila del escudo es el ave de "
            "Júpiter.",
            "Waite y Smith pusieron cabezas de carnero en su trono para señalar el signo de "
            "Aries: el carnero es también el del vellocino de oro que buscaron los argonautas.",
        ],
        "eso": [
            "Crowley, en el Libro de Thoth (1944), intercambió las letras del Emperador y de "
            "la Estrella: dio Tsadi al Emperador y He a la Estrella, apoyándose en un "
            "versículo de su Libro de la Ley.",
        ],
        "lecturas": ["w_mayores", "waite", "crowley", "w_thoth"],
    },
    "the_hierophant": {
        "mito": [
            "Court de Gébelin lo llamó «el Hierofante», el sacerdote que en los misterios "
            "de Eleusis mostraba los objetos sagrados a los iniciados; Waite adoptó el "
            "nombre (The Hierophant).",
            "Las dos llaves cruzadas a sus pies son las que Cristo entrega a Pedro "
            "(Mateo 16, 19), emblema del papado.",
        ],
        "eso": [
            "Para los ocultistas del siglo XIX dejó de ser el papa de Roma y pasó a ser el "
            "maestro de una tradición secreta: el que transmite lo que no está escrito.",
        ],
        "lecturas": ["w_mayores", "gebelin", "waite", "wicked"],
    },
    "the_lovers": {
        "mito": [
            "En Marsella, sobre la escena, un Cupido apunta su flecha: el Eros de los "
            "griegos, que elige por los amantes.",
            "La figura del joven entre dos mujeres recuerda a Hércules en la encrucijada, "
            "que según Pródico debió elegir entre la Virtud y el Vicio; el tema fue "
            "frecuente en la pintura del Renacimiento.",
        ],
        "eso": [
            "Waite cambió la escena por Adán y Eva desnudos bajo un ángel, con el árbol de "
            "la vida tras él y el de la ciencia, con la serpiente, tras ella. Así convirtió "
            "un naipe de cortejo en una lectura del Génesis.",
        ],
        "lecturas": ["w_mayores", "w_marsella", "waite", "seznec"],
    },
    "the_chariot": {
        "mito": [
            "El carro es el del triunfo romano, el desfile del general victorioso, que los "
            "Triunfos de Petrarca convirtieron en procesión alegórica: carros del Amor, la "
            "Castidad, la Muerte, la Fama, el Tiempo y la Eternidad.",
            "A menudo se lo compara con el carro alado del Fedro de Platón, cuyo auriga "
            "debe dominar dos caballos de naturaleza opuesta.",
        ],
        "eso": [
            "Lévi sustituyó los caballos por dos esfinges, una blanca y otra negra; Waite y "
            "Smith copiaron esa solución, que se volvió la imagen moderna de la carta.",
        ],
        "lecturas": ["w_mayores", "levi", "waite", "farley"],
    },
    "justice": {
        "mito": [
            "Es una de las cuatro virtudes cardinales. Su balanza y su espada vienen de la "
            "iconografía de la justicia antigua y medieval.",
            "Ovidio cuenta que Astrea, la virgen de la justicia, fue la última inmortal en "
            "abandonar la tierra cuando terminó la edad de oro; los poetas la identificaron "
            "con la constelación de Virgo.",
        ],
        "eso": [
            "La Golden Dawn intercambió la Justicia (VIII en Marsella) y la Fuerza (XI) para "
            "que sus signos, Libra y Leo, siguieran el orden del zodíaco. Waite adoptó el "
            "cambio, y por eso los mazos modernos numeran la Justicia con el XI.",
        ],
        "lecturas": ["w_virtudes", "w_astrea", "ripa", "mathers"],
    },
    "the_hermit": {
        "mito": [
            "En los mazos milaneses del siglo XV es un anciano con reloj de arena: el "
            "Tiempo, que se asimilaba a Saturno-Cronos. El farol que lleva en Marsella "
            "acabó por imponerse.",
            "Con el farol, la figura evoca a Diógenes el cínico, que según Diógenes Laercio "
            "buscaba de día y con una lámpara a un hombre verdadero.",
        ],
        "eso": [
            "Waite hizo del farol una estrella de seis puntas encerrada, la luz del que ha "
            "llegado a la cima y la sostiene para los que vienen detrás.",
        ],
        "lecturas": ["w_visconti", "w_mayores", "waite", "seznec"],
    },
    "wheel_of_fortune": {
        "mito": [
            "La rueda es la de la diosa Fortuna. Boecio, en La consolación de la filosofía "
            "(c. 524), la hace hablar: ella gira su rueda y nadie debe quejarse de bajar.",
            "Las figuras que suben y caen llevaban a menudo los lemas regnabo, regno, "
            "regnavi, sum sine regno («reinaré, reino, he reinado, estoy sin reino»), "
            "frecuentes en manuscritos y en las catedrales medievales.",
        ],
        "eso": [
            "Waite y Smith pusieron en la rueda las letras TARO (que leídas en círculo dan "
            "ROTA, «rueda») y las del nombre divino en hebreo, con una esfinge, Anubis y "
            "una serpiente: una síntesis de Lévi. En las esquinas, las cuatro criaturas "
            "del tetramorfos.",
        ],
        "lecturas": ["w_rueda", "w_fortuna", "boecio", "w_boecio", "levi"],
    },
    "strength": {
        "mito": [
            "Es la Fortaleza, virtud cardinal. En el tarot Visconti-Sforza aparece como un "
            "hombre que golpea a un león con un garrote: Hércules y el león de Nemea, el "
            "primero de sus trabajos.",
            "La versión de Marsella, una mujer que abre o cierra las fauces del león, "
            "traslada la fuerza del músculo a la templanza del ánimo.",
        ],
        "eso": [
            "La lemniscata (∞) sobre su cabeza, como la del Mago en el mazo de Waite y "
            "Smith, señala para los ocultistas la vida inagotable. Crowley la rebautizó "
            "«Lujuria» (Lust).",
        ],
        "lecturas": ["w_virtudes", "w_visconti", "ripa", "crowley"],
    },
    "the_hanged_man": {
        "mito": [
            "La imagen copia la pittura infamante de las ciudades italianas: a los "
            "traidores y a los deudores fugitivos se los pintaba colgados de un pie en "
            "muros públicos. Por eso se lo llamó también «el Traidor».",
            "La comparación con Odín, que según la Edda estuvo colgado nueve noches del "
            "árbol del mundo para conquistar las runas, es una lectura del siglo XX: no "
            "tiene relación histórica con el naipe.",
        ],
        "eso": [
            "Court de Gébelin creyó que el impresor lo había puesto al revés y que debía "
            "verse de pie: «la Prudencia». Los ocultistas posteriores prefirieron la figura "
            "suspendida y la leyeron como sacrificio voluntario.",
        ],
        "lecturas": ["w_mayores", "gebelin", "dummett", "farley"],
    },
    "death": {
        "mito": [
            "El esqueleto con guadaña sale de la iconografía de la peste: los Triunfos de "
            "Petrarca (el de la Muerte) y la danza de la muerte, en la que la Muerte se "
            "lleva por igual al papa y al campesino.",
            "La guadaña es también atributo de Saturno-Cronos, el dios del tiempo que todo "
            "lo siega.",
        ],
        "eso": [
            "Waite la montó en un caballo blanco, como el jinete del Apocalipsis (6, 8), "
            "con un estandarte de rosa mística, y puso un sol naciente entre dos torres al "
            "fondo, la lectura de la muerte como tránsito.",
        ],
        "lecturas": ["w_danza", "w_mayores", "waite", "seznec"],
    },
    "temperance": {
        "mito": [
            "Es la Templanza, virtud cardinal: una figura que trasvasa líquido de un vaso a "
            "otro, el gesto antiguo de rebajar el vino con agua. Ripa la describe con dos "
            "jarras en su Iconologia.",
        ],
        "eso": [
            "La tradición ocultista leyó la mezcla como operación alquímica, la unión de "
            "contrarios. Waite le dio alas de ángel, un pie en el agua y otro en la tierra; "
            "Crowley la llamó «Arte» (Art).",
        ],
        "lecturas": ["w_virtudes", "ripa", "waite", "crowley"],
    },
    "the_devil": {
        "mito": [
            "El diablo del tarot sale del arte medieval: cuernos, alas de murciélago y dos "
            "diablillos atados. La comparación con Pan y los sátiros, dioses cornudos de la "
            "naturaleza, viene del Renacimiento.",
        ],
        "eso": [
            "Court de Gébelin lo identificó con Tifón, el adversario de Osiris. Waite y "
            "Smith tomaron casi literalmente el Baphomet que Lévi dibujó en 1856, con el "
            "pentagrama invertido en la frente, la antorcha y la pareja encadenada.",
        ],
        "lecturas": ["w_baphomet", "levi", "gebelin", "waite"],
    },
    "the_tower": {
        "mito": [
            "La torre fulminada evoca la de Babel (Génesis 11), castigo del orgullo, y el "
            "rayo de Zeus-Júpiter.",
            "El nombre de Marsella, La Maison Dieu («la casa de Dios»), es ambiguo: se ha "
            "leído como hospital, como iglesia y como la torre misma.",
        ],
        "eso": [
            "Court de Gébelin la llamó «el Castillo de Pluto» (Plutus, el dios de la "
            "riqueza), derribado por la soberbia. En el mazo de Waite y Smith caen 22 llamas "
            "en forma de yod, que la tradición ocultista lee como las 22 letras hebreas.",
        ],
        "lecturas": ["w_babel", "gebelin", "waite", "dummett"],
    },
    "the_star": {
        "mito": [
            "La mujer desnuda que vierte agua es para muchos una figura de Acuario, el "
            "aguador. La estrella de ocho puntas es la de Venus, el lucero del alba, y "
            "reproduce el emblema de Ishtar en Mesopotamia.",
        ],
        "eso": [
            "Court de Gébelin vio en ella a Sirio, la estrella que anunciaba la crecida del "
            "Nilo, prueba para él del origen egipcio del tarot. Crowley le dio la letra He "
            "y su letra Tsadi la pasó al Emperador.",
        ],
        "lecturas": ["w_ishtar", "gebelin", "waite", "crowley"],
    },
    "the_moon": {
        "mito": [
            "La luna con dos perros que le ladran remite a Hécate y Ártemis, diosas lunares "
            "a las que acompañaban perros; el cangrejo que sale del agua es el de Cáncer, "
            "la casa astrológica de la Luna.",
        ],
        "eso": [
            "Waite y Smith pusieron un perro y un lobo, el animal domesticado y el salvaje, "
            "y un camino entre dos torres que se pierde en el horizonte.",
        ],
        "lecturas": ["w_hecate", "w_mayores", "waite", "seznec"],
    },
    "the_sun": {
        "mito": [
            "El sol con rostro es Apolo-Helios. Los dos niños de Marsella bajo el sol se "
            "compararon con los gemelos Cástor y Pólux, los Dioscuros.",
        ],
        "eso": [
            "Waite redujo los dos niños a uno solo, desnudo sobre un caballo blanco, con "
            "girasoles detrás de un muro: el niño como imagen de la vida renovada.",
        ],
        "lecturas": ["w_mayores", "w_marsella", "waite", "seznec"],
    },
    "judgement": {
        "mito": [
            "Es el Juicio Final cristiano: un ángel toca la trompeta y los muertos salen de "
            "sus tumbas (1 Tesalonicenses 4, 16; Apocalipsis 20).",
        ],
        "eso": [
            "Crowley la sustituyó por «el Eón», el comienzo de una nueva era presidida por "
            "Horus. Es el cambio más radical que hizo sobre el tarot heredado.",
        ],
        "lecturas": ["w_mayores", "w_tetramorfos", "crowley", "w_thoth"],
    },
    "the_world": {
        "mito": [
            "La figura dentro de una corona, con los cuatro vivientes en las esquinas, "
            "copia la iconografía de Cristo en majestad rodeado por el tetramorfos "
            "(Ezequiel 1; Apocalipsis 4): ángel, león, toro y águila.",
            "La tradición ocultista la leyó como el alma del mundo (anima mundi) del Timeo "
            "de Platón, que anima el universo entero.",
        ],
        "eso": [
            "Al cerrar el alfabeto con Tav, la última letra hebrea, el Mundo queda en los "
            "dos sistemas como culminación. Crowley lo llamó «el Universo».",
        ],
        "lecturas": ["w_tetramorfos", "w_mayores", "yetzira", "crowley"],
    },
}

LECTURAS_MAYORES_COMUNES = ["w_hebreo", "w_arbol", "dummett"]


def capa_mayor(card_id: str) -> dict[str, list[str]]:
    datos = MAYORES[card_id]
    claves = ordenar(datos["lecturas"] + LECTURAS_MAYORES_COMUNES)
    return {
        "mythologicalContexts": list(datos["mito"]),
        "esotericContexts": esoterico_mayor(card_id) + list(datos["eso"]),
        "furtherReading": [lectura(c) for c in claves],
    }


# ---------------------------------------------------------------------------
# Menores: por palo y por rango (Libro T de la Golden Dawn)
# ---------------------------------------------------------------------------

PALO_ESO = {
    "wands": {
        "nombre": "Bastos",
        "los": "los bastos",
        "del": "del fuego",
        "elemento": "fuego",
        "letra": "Yod",
        "mito": (
            "La vara que brota recuerda la de Aarón, que floreció en una noche como señal "
            "de elección (Números 17), y el tirso de Dioniso, cubierto de hojas. El garrote "
            "es también el de Hércules."
        ),
    },
    "cups": {
        "nombre": "Copas",
        "los": "las copas",
        "del": "del agua",
        "elemento": "agua",
        "letra": "He",
        "mito": (
            "La copa evoca el Grial de las novelas artúricas, el cáliz de la última cena; "
            "Waite, que escribió sobre él (The Hidden Church of the Holy Graal, 1909), "
            "puso una paloma con la hostia sobre el As."
        ),
    },
    "swords": {
        "nombre": "Espadas",
        "los": "las espadas",
        "del": "del aire",
        "elemento": "aire",
        "letra": "Vav",
        "mito": (
            "La espada reúne a Excalibur, la espada de Arturo; la del arcángel Miguel; y la "
            "de Damocles, que según Cicerón colgaba de un pelo sobre el que envidiaba el "
            "poder del tirano."
        ),
    },
    "pentacles": {
        "nombre": "Oros",
        "los": "los oros",
        "del": "de la tierra",
        "elemento": "tierra",
        "letra": "He final",
        "mito": (
            "Waite cambió las monedas por pentáculos: discos con un pentagrama, como los "
            "talismanes de los grimorios atribuidos a Salomón. La riqueza tenía su dios "
            "antiguo, Pluto, al que Aristófanes hizo ciego en una comedia."
        ),
    },
}

RANGO_SEFIRA = {
    "ace": "Kéter",
    "two": "Jojmá",
    "three": "Biná",
    "four": "Jésed",
    "five": "Guevurá",
    "six": "Tiféret",
    "seven": "Nétsaj",
    "eight": "Hod",
    "nine": "Yesod",
    "ten": "Maljut",
}

# Libro T: decanato (planeta en signo) y título de cada carta numerada 2-10.
DECANOS: dict[str, tuple[str, str, str, str]] = {
    "two_of_wands": ("Marte", "Aries", "el Dominio", "Dominion"),
    "three_of_wands": ("el Sol", "Aries", "la Fuerza Establecida", "Established Strength"),
    "four_of_wands": ("Venus", "Aries", "la Obra Perfeccionada", "Perfected Work"),
    "five_of_wands": ("Saturno", "Leo", "la Contienda", "Strife"),
    "six_of_wands": ("Júpiter", "Leo", "la Victoria", "Victory"),
    "seven_of_wands": ("Marte", "Leo", "el Valor", "Valour"),
    "eight_of_wands": ("Mercurio", "Sagitario", "la Rapidez", "Swiftness"),
    "nine_of_wands": ("la Luna", "Sagitario", "la Gran Fuerza", "Great Strength"),
    "ten_of_wands": ("Saturno", "Sagitario", "la Opresión", "Oppression"),
    "two_of_cups": ("Venus", "Cáncer", "el Amor", "Love"),
    "three_of_cups": ("Mercurio", "Cáncer", "la Abundancia", "Abundance"),
    "four_of_cups": ("la Luna", "Cáncer", "el Placer Mezclado", "Blended Pleasure"),
    "five_of_cups": ("Marte", "Escorpio", "la Pérdida en el Placer", "Loss in Pleasure"),
    "six_of_cups": ("el Sol", "Escorpio", "el Placer", "Pleasure"),
    "seven_of_cups": ("Venus", "Escorpio", "el Éxito Ilusorio", "Illusionary Success"),
    "eight_of_cups": ("Saturno", "Piscis", "el Éxito Abandonado", "Abandoned Success"),
    "nine_of_cups": ("Júpiter", "Piscis", "la Felicidad Material", "Material Happiness"),
    "ten_of_cups": ("Marte", "Piscis", "el Éxito Perfeccionado", "Perfected Success"),
    "two_of_swords": ("la Luna", "Libra", "la Paz Restaurada", "Peace Restored"),
    "three_of_swords": ("Saturno", "Libra", "el Pesar", "Sorrow"),
    "four_of_swords": ("Júpiter", "Libra", "el Descanso de la Lucha", "Rest from Strife"),
    "five_of_swords": ("Venus", "Acuario", "la Derrota", "Defeat"),
    "six_of_swords": ("Mercurio", "Acuario", "el Éxito Merecido", "Earned Success"),
    "seven_of_swords": ("la Luna", "Acuario", "el Esfuerzo Inestable", "Unstable Effort"),
    "eight_of_swords": ("Júpiter", "Géminis", "la Fuerza Acortada", "Shortened Force"),
    "nine_of_swords": ("Marte", "Géminis", "la Desesperación y la Crueldad", "Despair and Cruelty"),
    "ten_of_swords": ("el Sol", "Géminis", "la Ruina", "Ruin"),
    "two_of_pentacles": ("Júpiter", "Capricornio", "el Cambio Armonioso", "Harmonious Change"),
    "three_of_pentacles": ("Marte", "Capricornio", "las Obras Materiales", "Material Works"),
    "four_of_pentacles": ("el Sol", "Capricornio", "el Poder Terrenal", "Earthly Power"),
    "five_of_pentacles": ("Mercurio", "Tauro", "la Penuria Material", "Material Trouble"),
    "six_of_pentacles": ("la Luna", "Tauro", "el Éxito Material", "Material Success"),
    "seven_of_pentacles": ("Saturno", "Tauro", "el Éxito No Cumplido", "Success Unfulfilled"),
    "eight_of_pentacles": ("el Sol", "Virgo", "la Prudencia", "Prudence"),
    "nine_of_pentacles": ("Venus", "Virgo", "la Ganancia Material", "Material Gain"),
    "ten_of_pentacles": ("Mercurio", "Virgo", "la Riqueza", "Wealth"),
}

# Ecos mitológicos propios de algunas cartas (el resto lleva solo el del palo).
MITO_MENOR: dict[str, str] = {
    "ace_of_cups": (
        "La paloma que desciende con la hostia es la del Espíritu Santo, y la copa de la "
        "que brotan cinco chorros se ha leído como el Grial."
    ),
    "two_of_cups": (
        "Sobre la pareja flota un caduceo coronado por una cabeza de león alada: el "
        "caduceo es la vara de Hermes, mensajero de los dioses."
    ),
    "three_of_cups": (
        "Las tres muchachas que brindan en círculo se han comparado a menudo con las tres "
        "Gracias de la mitología griega, compañeras de Afrodita."
    ),
    "six_of_swords": (
        "La barca que cruza el agua con figuras encapuchadas suele compararse con la de "
        "Caronte, el barquero de los muertos."
    ),
    "ace_of_wands": (
        "La mano que sale de una nube con una vara que echa hojas repite el milagro de la "
        "vara de Aarón."
    ),
    "nine_of_pentacles": (
        "El halcón encapuchado en la mano de la dama es el de la cetrería, un privilegio "
        "aristocrático en la Edad Media."
    ),
    "king_of_pentacles": (
        "El trono decorado con cabezas de toro remite a Tauro, signo de tierra, y al toro "
        "como animal de la abundancia."
    ),
}

TITULO_AS = {
    "wands": ("la Raíz de los Poderes del Fuego", "Root of the Powers of Fire"),
    "cups": ("la Raíz de los Poderes del Agua", "Root of the Powers of Water"),
    "swords": ("la Raíz de los Poderes del Aire", "Root of the Powers of Air"),
    "pentacles": ("la Raíz de los Poderes de la Tierra", "Root of the Powers of Earth"),
}

LECTURAS_MENORES_COMUNES = ["w_menores", "w_rws", "waite", "w_sefirot", "regardie", "dummett"]


def _de(titulo: str) -> str:
    """«el Amor» → «del Amor»; «la Paz» → «de la Paz»."""
    return "del " + titulo[3:] if titulo.startswith("el ") else "de " + titulo


def esoterico_menor(card_id: str) -> list[str]:
    rango, palo = card_id.split("_of_")
    p = PALO_ESO[palo]
    textos = [
        "Lévi repartió los cuatro palos entre las cuatro letras del nombre divino (YHVH), y "
        f"la Golden Dawn siguió su criterio: {p['los']} llevan la {p['letra']} "
        f"y el elemento {p['elemento']}."
    ]
    if rango in RANGO_SEFIRA:
        sefira = RANGO_SEFIRA[rango]
        base = (
            f"En el «Libro T» de la Golden Dawn, el número de la carta la sitúa en la séfira "
            f"{sefira} ({SEFIROT[sefira]}) del Árbol de la Vida, en el mundo {p['del']}"
        )
        if rango == "ace":
            es, en = TITULO_AS[palo]
            textos.append(f"{base}. La orden la llamó «{es}» ({en}).")
        else:
            planeta, signo, es, en = DECANOS[card_id]
            textos.append(
                f"{base}. Le asignó además un decanato del zodíaco, {planeta} en {signo}, y "
                f"el título «Señor {_de(es)}» ({en})."
            )
    elif rango == "queen":
        textos.append(
            "La Golden Dawn leyó las figuras como combinaciones de elementos: la reina es el "
            f"agua dentro {p['del']}, el elemento de su palo. La orden llamaba a las figuras rey, "
            "reina, príncipe y princesa, y su equivalencia con los nombres de Waite sigue en "
            "discusión."
        )
    elif rango == "page":
        textos.append(
            "La Golden Dawn convirtió la sota en «princesa» y le dio la tierra dentro "
            f"{p['del']}, el elemento de su palo: la figura que lleva ese elemento a lo "
            "concreto."
        )
    else:
        textos.append(
            "La Golden Dawn llamaba a las figuras rey, reina, príncipe y princesa, y las leía "
            "como combinaciones de elementos. El rey y el caballero de Waite se reparten el "
            f"fuego y el aire dentro {p['del']}, el elemento de su palo, según cómo se haga la "
            "equivalencia entre los dos sistemas, que sigue en discusión."
        )
    return textos


def capa_menor(card_id: str) -> dict[str, list[str]]:
    _, palo = card_id.split("_of_")
    mito = [PALO_ESO[palo]["mito"]]
    if card_id in MITO_MENOR:
        mito.insert(0, MITO_MENOR[card_id])
    claves = list(LECTURAS_MENORES_COMUNES)
    if palo == "cups":
        claves.append("w_grial")
        claves.append("weston")
    if palo == "pentacles":
        claves.append("w_naipe")
    claves = ordenar(claves)
    return {
        "mythologicalContexts": mito,
        "esotericContexts": esoterico_menor(card_id),
        "furtherReading": [lectura(c) for c in claves],
    }
