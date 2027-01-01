"""Genera app/src/main/assets/tiradas.json: cuatro tiradas históricas y sus ensayos.

Cada posición lleva lo que dice la fuente (en palabras nuestras) y un ejemplo con una
historia conocida, que es un ejercicio de ArcanApp. El capítulo enseña cómo se ordena un
relato: sin barajar, sin azar y sin significados para quien lee. Fuentes consultadas en el
original (copias en C:\\dev\\arcanapp_corpus\\tiradas_fuentes). Uso:

    python corpus_pipeline/tiradas/construir.py
"""

from __future__ import annotations

import json
from pathlib import Path

SALIDA = Path(__file__).resolve().parents[2] / "app/src/main/assets/tiradas.json"

INTRO = [
    "Una tirada reparte papeles. Le da a cada carta un lugar y, con los lugares, arma un "
    "relato: hay un comienzo, un obstáculo y un desenlace.",
    "Aquí se estudia ese orden: quién lo escribió, cuándo y qué función cumple cada lugar. Las "
    "cartas van sin figura porque esta sala no lee la suerte.",
]


def p(nombre: str, texto: str, ejemplo: str, x: float, y: float, cruzada: bool = False) -> dict:
    """Un lugar de la tirada. ``x`` e ``y`` son el centro, en fracciones del dibujo."""
    return {
        "name": nombre,
        "text": texto,
        "example": ejemplo,
        "x": x,
        "y": y,
        "crossing": cruzada,
    }


TIRADAS = [
    {
        "id": "tres",
        "name": "Pasado, presente y porvenir",
        "short": "Tres cartas",
        "source": "Papus, Le Tarot des Bohémiens, París, 1889, tercera parte, lecciones 4.ª y 5.ª",
        "text": [
            "Es la tirada más breve y una de las más difundidas. Divide el tiempo en tres, como "
            "el planteamiento, el nudo y el desenlace de un cuento.",
            "Papus ya usa esos tres lugares en 1889, pero como centro de una figura mayor: un "
            "triángulo rodeado por otras cartas. No sabemos quién lo separó y puso las tres "
            "cartas en fila.",
        ],
        "story": "Caperucita Roja",
        "height": 0.42,
        "positions": [
            p(
                "El pasado",
                "Lo que influyó en el asunto antes de empezar.",
                "La madre manda a la niña a casa de la abuela y ella se entretiene con el lobo.",
                0.2,
                0.5,
            ),
            p(
                "El presente",
                "Lo que influye en él ahora.",
                "El lobo ocupa la cama de la abuela y la niña empieza a hacer preguntas.",
                0.5,
                0.5,
            ),
            p(
                "El porvenir",
                "Lo que influirá en él y lo decidirá.",
                "Depende de quién lo cuente: en Perrault el lobo se la come; en los Grimm, un "
                "cazador la salva.",
                0.8,
                0.5,
            ),
        ],
    },
    {
        "id": "juicio",
        "name": "La cruz de Wirth",
        "short": "Cinco cartas",
        "source": "Oswald Wirth, Le Tarot des imagiers du Moyen Âge, París, 1927, pp. 266-270",
        "text": [
            "Wirth la cuenta como un juicio. Una carta defiende la causa, otra la ataca, un juez "
            "discute y la última dicta la sentencia. Usa solo los veintidós arcanos mayores.",
            "La quinta no se saca del mazo: se calcula. Se suman los números de las otras cuatro "
            "y el resultado señala la síntesis. Wirth dice que recibió el método de Stanislas de "
            "Guaita, y este de Joséphin Péladan.",
        ],
        "story": "Antígona, de Sófocles",
        "height": 0.98,
        "positions": [
            p(
                "A favor",
                "La afirmación: lo que defiende la causa y aquello con lo que se puede contar.",
                "Antígona quiere enterrar a su hermano Polinices: se lo debe a los muertos.",
                0.2,
                0.5,
            ),
            p(
                "En contra",
                "La negación: lo hostil, lo que hay que evitar o temer.",
                "Creonte, el rey, ha prohibido el entierro bajo pena de muerte.",
                0.8,
                0.5,
            ),
            p(
                "El juez",
                "La discusión: pesa las dos partes y orienta la decisión.",
                "El adivino Tiresias advierte al rey de que los dioses rechazan su orden.",
                0.5,
                0.17,
            ),
            p(
                "La sentencia",
                "La solución: el resultado que cabe esperar del pro y del contra.",
                "Creonte cede, pero tarde: Antígona ya ha muerto.",
                0.5,
                0.83,
            ),
            p(
                "La síntesis",
                "Lo más importante, aquello de lo que depende todo lo demás.",
                "El choque entre la ley de la ciudad y la ley no escrita de los dioses.",
                0.5,
                0.5,
            ),
        ],
    },
    {
        "id": "papus",
        "name": "El procedimiento rápido de Papus",
        "short": "Siete cartas",
        "source": "Papus, Le Tarot des Bohémiens, París, 1889, tercera parte, lección 5.ª",
        "text": [
            "Reúne dos grupos de cartas. Cuatro de un solo palo siguen el asunto, del "
            "comienzo a la caída; tres arcanos mayores, en triángulo, dicen qué lo empuja.",
            "El palo depende de la pregunta: bastos para las empresas, copas para el amor, "
            "espadas para los pleitos y oros para el dinero. Papus compara esas cuatro fases con "
            "la infancia, la juventud, la madurez y la vejez.",
        ],
        "story": "Macbeth, de Shakespeare",
        "height": 1.12,
        "positions": [
            p(
                "El comienzo",
                "Cómo arranca el asunto.",
                "Tres brujas anuncian a Macbeth que será rey.",
                0.12,
                0.5,
            ),
            p(
                "El apogeo",
                "El punto más alto.",
                "Mata al rey Duncan y lo coronan.",
                0.5,
                0.13,
            ),
            p(
                "Los obstáculos",
                "Lo que se le opone. En otro pasaje, Papus llama «declive» a este lugar.",
                "Lo persigue el fantasma de Banquo y los nobles huyen a Inglaterra.",
                0.88,
                0.5,
            ),
            p(
                "La caída",
                "Cómo termina.",
                "El bosque de Birnam avanza sobre el castillo y Macduff lo mata.",
                0.5,
                0.87,
            ),
            p(
                "Lo que influyó en el pasado",
                "Primer arcano mayor del triángulo.",
                "Su ambición, y una victoria que lo puso cerca del trono.",
                0.37,
                0.41,
            ),
            p(
                "Lo que influye en el presente",
                "Segundo arcano mayor.",
                "El miedo a perder lo que ha robado.",
                0.63,
                0.41,
            ),
            p(
                "Lo que influirá en el porvenir",
                "Tercer arcano mayor: el que lo determina.",
                "Unas profecías nuevas, que él entiende como le conviene.",
                0.5,
                0.63,
            ),
        ],
    },
    {
        "id": "celta",
        "name": "La cruz celta",
        "short": "Diez cartas",
        "source": "A. E. Waite, The Pictorial Key to the Tarot, Londres, 1910, "
        "tercera parte, §\u00a07",
        "text": [
            "Seis cartas forman una cruz y cuatro, una columna. La cruz cuenta qué pasa; la "
            "columna, quién lo vive y adónde va. Debajo de la primera carta hay otra, el "
            "significador, que representa a la persona o el asunto.",
            "Waite la llamó «antiguo método celta», pero no dio ninguna prueba. Solo dice que se "
            "usaba en privado, desde hacía años, en Inglaterra, Escocia e Irlanda, y que creía "
            "ser el primero en publicarla.",
        ],
        "story": "La Odisea, de Homero",
        "height": 1.02,
        "positions": [
            p(
                "Lo que lo cubre",
                "La influencia general: el ambiente en que se mueve todo lo demás.",
                "La guerra terminó hace años y Ulises sigue retenido en la isla de Calipso.",
                0.35,
                0.5,
            ),
            p(
                "Lo que lo cruza",
                "El obstáculo. Va atravesada sobre la primera.",
                "La ira de Poseidón, el dios del mar.",
                0.35,
                0.5,
                True,
            ),
            p(
                "Lo que lo corona",
                "El ideal, o lo mejor que puede lograrse y todavía no es real.",
                "Volver a Ítaca.",
                0.35,
                0.15,
            ),
            p(
                "Lo que está debajo",
                "El fundamento: lo que ya es un hecho.",
                "Los diez años de guerra en Troya.",
                0.35,
                0.85,
            ),
            p(
                "Lo que queda detrás",
                "La influencia que acaba de pasar o se está yendo.",
                "El naufragio en que perdió a sus últimos compañeros.",
                0.59,
                0.5,
            ),
            p(
                "Lo que está delante",
                "La influencia que empieza a actuar y pronto contará.",
                "Los feacios, que lo llevarán en barco a su tierra.",
                0.11,
                0.5,
            ),
            p(
                "Él mismo",
                "Su posición o su actitud ante las circunstancias.",
                "Su astucia: llegará a casa disfrazado de mendigo.",
                0.87,
                0.875,
            ),
            p(
                "Su casa",
                "El entorno: su lugar en la vida, los amigos cercanos.",
                "Penélope y Telémaco lo esperan en un palacio lleno de pretendientes.",
                0.87,
                0.625,
            ),
            p(
                "Sus esperanzas o temores",
                "Una sola carta para las dos cosas.",
                "Que Penélope le haya sido fiel, o que lo espere el final de Agamenón, a quien "
                "mataron al volver.",
                0.87,
                0.375,
            ),
            p(
                "Lo que vendrá",
                "El desenlace, al que llevan las demás cartas.",
                "La prueba del arco, la venganza y el regreso.",
                0.87,
                0.125,
            ),
        ],
    },
]


def s(titulo: str, texto: str, cartas: tuple[str, ...] = ()) -> dict:
    return {"title": titulo, "text": texto, "cards": list(cartas)}


ENSAYOS = [
    {
        "id": "frase",
        "title": "Antes de la tirada, una frase",
        "sections": [
            s(
                "París, 1781",
                "Uno de los primeros textos que explican cómo adivinar con el tarot es el del "
                "conde de Mellet, en el tomo VIII de Le Monde primitif. No dibuja ninguna figura. "
                "Describe una operación entre dos personas: una tiene los veintidós triunfos y la "
                "otra, los cuatro palos. Cuentan juntas hasta catorce. Cuando sale una carta cuyo "
                "número coincide con el que dicen, la apartan junto con el triunfo de ese turno.",
            ),
            s(
                "Las cartas como letras",
                "Mellet creía que los triunfos eran letras egipcias, y por eso habla de «frases». "
                "El azar las formaba y los sacerdotes las leían como un texto. La parte egipcia es "
                "falsa, pero la comparación duró: leer cartas se parece a leer una oración.",
            ),
        ],
    },
    {
        "id": "pagina",
        "title": "Las tiradas largas: una página y una novela",
        "sections": [
            s(
                "Cuarenta y dos cartas",
                "Waite incluye otra tirada que atribuye a los Oráculos de Julia Orsini, conocidos "
                "en Francia. Son seis filas de siete cartas que se recorren en orden, de derecha a "
                "izquierda, desde la fila de arriba hasta la última. Se lee como una página.",
            ),
            s(
                "Cinco operaciones",
                "Crowley publicó en 1912, en la revista The Equinox, un método que se enseñaba en "
                "el círculo interno de la Golden Dawn. Son cinco repartos, uno tras otro. Primero "
                "en cuatro montones, por las letras del nombre de Dios; después en doce, por las "
                "casas astrológicas; otra vez en doce, por los signos del zodiaco; luego en un "
                "anillo de treinta y seis cartas, y al final en diez montones, con la forma del "
                "Árbol de la Vida.",
            ),
            s(
                "«Haz una historia»",
                "En la primera operación, Crowley da una instrucción llamativa: «Haz una "
                "“historia” con estas cartas». Después pide otra que complete los detalles que le "
                "faltaban a la primera.",
            ),
        ],
    },
    {
        "id": "relato",
        "title": "Escritores y cineastas que echaron las cartas",
        "sections": [
            s(
                "Calvino: contar sin palabras",
                "En El castillo de los destinos cruzados (1969), unos viajeros que han perdido el "
                "habla cuentan su vida poniendo naipes sobre una mesa. Cada fila es una historia, "
                "y una misma carta sirve para varias: su sentido cambia según las que tenga al "
                "lado.",
                ("the_fool", "the_tower", "the_moon", "the_world"),
            ),
            s(
                "Eliot: una tirada que no se entiende",
                "En La tierra baldía (1922), Madame Sosostris saca sus cartas y no encuentra al "
                "Colgado. Varias de las que nombra no existen en ningún tarot. La escena presenta "
                "a los personajes del poema antes de que aparezcan.",
                ("the_hanged_man", "wheel_of_fortune", "three_of_wands"),
            ),
            s(
                "Varda: el argumento en un minuto",
                "Cleo de 5 a 7 (1962) empieza con una tirada vista desde arriba. Las cartas "
                "adelantan el miedo de la protagonista, que espera el resultado de una biopsia. "
                "Después, la película cuenta su tarde.",
                ("death",),
            ),
        ],
    },
    {
        "id": "taller",
        "title": "Para clase: desarma un cuento",
        "sections": [
            s(
                "El ejercicio",
                "Elige una historia que conozcas bien y una de las cuatro tiradas. Escribe una "
                "frase para cada lugar: qué la empuja, qué se le opone, qué desea el personaje, en "
                "qué termina. Los ejemplos de esta sala están hechos así; son nuestros, no de los "
                "autores de las tiradas.",
            ),
            s(
                "Qué observar",
                "Prueba la misma historia en dos tiradas. La cruz de Wirth la convierte en un "
                "debate; la de Papus, en un ascenso y una caída. Los hechos no cambian, pero sí lo "
                "que parece importante.",
            ),
        ],
    },
    {
        "id": "dudas",
        "title": "Lo que no sabemos",
        "sections": [
            s(
                "Si la cruz celta es celta",
                "No hemos encontrado ninguna prueba. El primer texto impreso que conocemos es el "
                "de Waite. A menudo se dice que nació en la Golden Dawn, la orden a la que él "
                "perteneció, pero no hemos podido comprobarlo en un documento de la época.",
            ),
            s(
                "Si hay una forma correcta",
                "Cada autor cambió las reglas. Waite numeró así su cruz, y los manuales "
                "posteriores mueven lugares y nombres. Aquí seguimos el texto original de cada "
                "tirada.",
            ),
        ],
    },
]

BIBLIOGRAFIA = [
    (
        "Conde de Mellet, «Recherches sur les Tarots», en A. Court de Gébelin, Le Monde "
        "primitif, t. VIII, París, 1781",
        "El método de las dos personas está en el apartado VI, p. 404. En Internet Archive.",
    ),
    (
        "Papus, Clef absolue de la science occulte: Le Tarot des Bohémiens, París, 1889",
        "Dedica su tercera parte al «tarot adivinatorio». En Internet Archive.",
    ),
    (
        "A. E. Waite, The Pictorial Key to the Tarot, Londres, 1910",
        "La cruz celta, con su diagrama, y la tirada de 42 cartas. Consultado en la reedición "
        "de L. W. de Laurence, Project Gutenberg n.º 43548.",
    ),
    (
        "A. Crowley, «A Description of the Cards of the Tarot», The Equinox, vol. I, n.º 8, "
        "Londres, 1912",
        "Las cinco operaciones, pp. 206-210. Crowley avisa de que revisó el método.",
    ),
    (
        "O. Wirth, Le Tarot des imagiers du Moyen Âge, París, Nourry, 1927",
        "«La consultation du Tarot», pp. 266-270. En Gallica, Bibliothèque nationale de France.",
    ),
]


def construir() -> dict:
    return {
        "schemaVersion": 1,
        "intro": INTRO,
        "spreads": TIRADAS,
        "essays": ENSAYOS,
        "bibliography": [{"reference": r, "note": n} for r, n in BIBLIOGRAFIA],
    }


if __name__ == "__main__":
    SALIDA.write_text(
        json.dumps(construir(), ensure_ascii=False, indent=1) + "\n", encoding="utf-8", newline="\n"
    )
    print(f"{SALIDA.name}: {len(TIRADAS)} tiradas, {len(ENSAYOS)} ensayos")
