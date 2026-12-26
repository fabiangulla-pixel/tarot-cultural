"""Datos editables de las fichas de los 56 arcanos menores (español).

Cada carta tiene:
- ``motivos``: lo que se ve en la imagen (visualMotifs).
- ``escena``: descripción de la imagen redactada en español, a partir de la
  descripción de Waite (*Pictorial Key*, 1910-1911, dominio público) y de la
  observación directa del dibujo de Pamela Colman Smith (1909). Nunca incluye
  los significados adivinatorios de Waite.
- ``resumen``: síntesis breve para academicSummary.
- ``claves`` y ``ganchos``: alimentan el motor narrativo, que detecta temas por
  palabras del léxico (``lexico.DISPARADORES``) en symbolicKeywords,
  narrativeHooks y visualMotifs. Cuidado con subcadenas: "solo" contiene "sol"
  (tema luz) y "caballeros" contiene "eros" (tema deseo).
- ``literatura`` y ``pintura`` (opcionales): contextos propios de la carta.

La capa común de cada palo está en ``capa_palos.py``. Para regenerar el JSON
de la app: ``python -m fuentes.generar_menores`` desde corpus_pipeline.
"""

from __future__ import annotations

MENORES: dict[str, dict] = {
    # ------------------------------------------------------------------ COPAS
    "ace_of_cups": {
        "motivos": [
            "mano que surge de una nube sosteniendo un cáliz",
            "chorros de agua que caen sobre un estanque con nenúfares",
            "paloma que desciende con una hostia marcada por una cruz",
        ],
        "escena": (
            "Una mano sale de una nube y ofrece un cáliz del que brotan chorros de agua "
            "hacia un estanque cubierto de nenúfares. Desde lo alto desciende una paloma "
            "con una hostia marcada por una cruz, a punto de depositarla en la copa, "
            "mientras caen gotas a su alrededor. Waite advierte que esta carta insinúa lo "
            "que podría haber detrás de todos los arcanos menores."
        ),
        "resumen": (
            "Cáliz ofrecido desde una nube, con paloma y hostia: imaginería eucarística "
            "en el umbral de las copas."
        ),
        "claves": ["copa", "ofrenda", "rito", "agua", "comienzo"],
        "ganchos": [
            "Toda serie empieza con una copa ofrecida desde lo alto",
            "El rito de la paloma convierte el agua en promesa",
        ],
        "literatura": [
            "La paloma que lleva la hostia al cáliz acerca esta carta a la imaginería del "
            "Grial, tema sobre el que Waite publicó *The Hidden Church of the Holy Graal* "
            "(1909), el mismo año del mazo."
        ],
    },
    "two_of_cups": {
        "motivos": [
            "joven y doncella que intercambian sus copas",
            "caduceo de Hermes entre ambos",
            "cabeza de león alada sobre el caduceo",
        ],
        "escena": (
            "Un joven y una doncella, coronados de flores, se brindan mutuamente sus copas. "
            "Entre ellos se alza el caduceo de Hermes, rematado por una cabeza de león con "
            "grandes alas. Waite señala que es una variante de un signo presente en algunos "
            "ejemplares antiguos de esta carta, y deja a un lado sus lecturas emblemáticas. "
            "Al fondo, una casa sobre una colina verde."
        ),
        "resumen": (
            "Brindis de una pareja bajo el caduceo y el león alado: pacto, alianza y encuentro."
        ),
        "claves": ["pareja", "alianza", "encuentro", "pacto", "brindis"],
        "ganchos": [
            "Dos copas que se encuentran sellan una alianza antes que un destino",
            "El caduceo de Hermes preside el pacto como un puente entre dos",
        ],
    },
    "three_of_cups": {
        "motivos": [
            "tres doncellas en un jardín que alzan sus copas",
            "calabazas, uvas y frutos a sus pies",
            "ronda de figuras que se toman de las manos",
        ],
        "escena": (
            "Tres doncellas, coronadas de flores y frutos, alzan sus copas en un jardín como "
            "si brindaran entre sí. A sus pies hay calabazas, uvas y otros frutos de la "
            "cosecha. La escena recuerda la iconografía de las Tres Gracias y las fiestas de "
            "la vendimia: una celebración compartida, sin una figura que mande sobre las otras."
        ),
        "resumen": (
            "Brindis de tres mujeres en un jardín con frutos: fiesta de la cosecha y vínculo "
            "compartido."
        ),
        "claves": ["fiesta", "cosecha", "abundancia", "danza", "comunidad"],
        "ganchos": [
            "La cosecha se celebra en coro y con las copas en alto",
            "Tres copas alzadas convierten la abundancia en danza",
        ],
    },
    "four_of_cups": {
        "motivos": [
            "joven sentado bajo un árbol con los brazos cruzados",
            "tres copas sobre la hierba ante él",
            "brazo que sale de una nube y le ofrece una cuarta copa",
        ],
        "escena": (
            "Un joven está sentado bajo un árbol, con los brazos cruzados, y contempla tres "
            "copas puestas sobre la hierba. Desde una nube, un brazo le ofrece una cuarta "
            "copa, pero su gesto es de desgana. Waite lo describe descontento con su entorno. "
            "La imagen dramatiza la indiferencia ante lo que se ofrece."
        ),
        "resumen": "Joven hastiado bajo un árbol que no mira la copa ofrecida desde una nube.",
        "claves": ["hastío", "contemplación", "pausa", "rechazo", "espera"],
        "ganchos": [
            "La copa ofrecida también puede quedarse sin respuesta",
            "Hay pausas que se parecen al retiro y otras al cansancio",
        ],
    },
    "five_of_cups": {
        "motivos": [
            "figura envuelta en un manto negro",
            "tres copas volcadas en el suelo",
            "dos copas en pie a su espalda",
            "puente hacia un castillo al fondo",
        ],
        "escena": (
            "Una figura envuelta en un manto oscuro mira de lado tres copas volcadas en el "
            "suelo; a su espalda quedan dos en pie, que no parece ver. Al fondo, un río y un "
            "puente conducen a una pequeña torre. La composición pone en escena el duelo: lo "
            "derramado ocupa toda la mirada y lo que permanece queda detrás."
        ),
        "resumen": (
            "Figura enlutada ante copas volcadas, con dos aún en pie y un puente al fondo: "
            "duelo y pérdida."
        ),
        "claves": ["duelo", "pérdida", "sombra", "puente", "memoria"],
        "ganchos": [
            "Lo derramado ocupa la mirada; lo que queda en pie espera detrás",
            "Todo duelo tiene un puente que todavía no se cruza",
        ],
    },
    "six_of_cups": {
        "motivos": [
            "dos niños en un jardín antiguo",
            "copas llenas de flores blancas",
            "casona y torre al fondo",
        ],
        "escena": (
            "Dos niños están en un viejo jardín ante una casona; el mayor ofrece al menor una "
            "copa llena de flores blancas, y otras copas floridas se alinean a su alrededor. "
            "Es una de las imágenes más domésticas del mazo: el patio, la casa antigua y el "
            "regalo. La escena evoca la infancia y la memoria del hogar."
        ),
        "resumen": (
            "Niños que intercambian copas floridas en un jardín antiguo: memoria e infancia."
        ),
        "claves": ["infancia", "recuerdo", "regalo", "jardín", "hogar"],
        "ganchos": [
            "La infancia guarda el tiempo en una copa de flores",
            "Todo retorno a la casa antigua empieza en el jardín",
        ],
    },
    "seven_of_cups": {
        "motivos": [
            "figura de espaldas ante siete copas sobre nubes",
            "una cabeza, una figura velada, una serpiente, un castillo, joyas, "
            "una corona de laurel y un dragón en las copas",
            "visiones flotando en el aire",
        ],
        "escena": (
            "Una figura, vista de espaldas y casi en silueta, contempla siete copas que "
            "flotan sobre nubes. En cada una aparece algo distinto: una cabeza, una figura "
            "velada y luminosa, una serpiente, un castillo, joyas, una corona de laurel y un "
            "dragón. Waite habla de cálices extraños de visión, imágenes del espíritu "
            "fantástico. La carta convierte la imaginación en una galería de espejismos."
        ),
        "resumen": (
            "Siete copas sobre nubes con visiones dispares ante una figura en silueta: "
            "la imaginación y sus espejismos."
        ),
        "claves": ["visión", "espejismo", "ilusión", "elección", "fantasía"],
        "ganchos": [
            "Siete copas en el aire son siete promesas que no pesan nada",
            "La imaginación abre una galería donde todo espejismo brilla igual",
        ],
    },
    "eight_of_cups": {
        "motivos": [
            "figura de manto rojo que se aleja con un bastón",
            "ocho copas apiladas en primer plano",
            "luna con rostro sobre montañas y agua",
        ],
        "escena": (
            "Bajo una luna con rostro, una figura con manto rojo y bastón se aleja hacia "
            "montañas y agua, de espaldas a ocho copas apiladas en primer plano. Waite la "
            "describe abandonando las copas de su dicha o de su empresa anterior. Es una de "
            "las pocas cartas del mazo en que el gesto central es partir y dejar atrás lo "
            "construido."
        ),
        "resumen": (
            "Figura que se aleja de noche dejando ocho copas apiladas: partida y abandono de "
            "lo construido."
        ),
        "claves": ["partida", "abandono", "noche", "camino", "renuncia"],
        "ganchos": [
            "Hay noches que se atraviesan dejando las copas atrás",
            "El viaje empieza cuando lo construido deja de retener",
        ],
    },
    "nine_of_cups": {
        "motivos": [
            "hombre satisfecho sentado con los brazos cruzados",
            "nueve copas alineadas sobre un mostrador curvo cubierto de tela",
            "gorro rojo",
        ],
        "escena": (
            "Un personaje bien alimentado está sentado con los brazos cruzados y gesto "
            "satisfecho; detrás de él, sobre un mostrador curvo cubierto con un paño azul, se "
            "alinean nueve copas. Waite dice que ha festejado a gusto y que la provisión de "
            "vino parece asegurada. La imagen se acerca a la figura del anfitrión: el "
            "banquete como signo de bienestar."
        ),
        "resumen": (
            "Anfitrión satisfecho ante nueve copas en hilera: banquete y bienestar material."
        ),
        "claves": ["banquete", "abundancia", "satisfacción", "hospitalidad", "dicha"],
        "ganchos": [
            "El banquete exhibe la abundancia como quien exhibe un trofeo",
            "Toda dicha servida en hilera pide un anfitrión",
        ],
    },
    "ten_of_cups": {
        "motivos": [
            "arco iris formado por diez copas",
            "pareja abrazada que alza los brazos",
            "dos niños que bailan",
            "casa entre árboles junto a un río",
        ],
        "escena": (
            "Diez copas forman un arco iris en el cielo, contemplado con asombro por un hombre "
            "y una mujer abrazados que alzan un brazo cada uno. A su lado, dos niños bailan "
            "sin reparar en el prodigio, felices a su manera. Al fondo, una casa entre árboles "
            "junto a un río. Waite insiste en que los niños no han visto el arco: la escena "
            "distingue entre maravillarse y simplemente vivir."
        ),
        "resumen": (
            "Arco iris de copas sobre una familia: el hogar y la plenitud como escena final "
            "del palo."
        ),
        "claves": ["familia", "hogar", "plenitud", "armonía", "culminación"],
        "ganchos": [
            "El arco iris de copas cierra el palo como una culminación doméstica",
            "Los niños bailan sin mirar el prodigio, y esa también es una forma de plenitud",
        ],
    },
    "page_of_cups": {
        "motivos": [
            "paje de pie junto al mar",
            "pez que asoma de la copa y lo mira",
            "túnica estampada con flores",
        ],
        "escena": (
            "Un paje joven, de aire estudioso y delicado, sostiene una copa de la que asoma "
            "un pez que lo mira. Viste una túnica estampada con flores y un tocado con caída "
            "de tela; detrás, el mar con olas suaves. Waite lo lee como las imágenes de la "
            "mente que toman forma: lo imaginado se vuelve visible."
        ),
        "resumen": (
            "Paje ante el mar con un pez que surge de su copa: la imaginación que toma cuerpo."
        ),
        "claves": ["imaginación", "asombro", "mensaje", "agua", "visión"],
        "ganchos": [
            "Un pez que asoma de la copa es una visión que pide nombre",
            "El paje mira lo que su copa le devuelve como quien recibe un mensaje del sueño",
        ],
    },
    "knight_of_cups": {
        "motivos": [
            "caballero sobre un caballo blanco que avanza al paso",
            "casco con alas",
            "copa sostenida al frente",
        ],
        "escena": (
            "Un caballero avanza al paso en un caballo blanco, sosteniendo una copa ante sí "
            "como quien porta una ofrenda. Lleva un casco alado y cruza un paisaje con un río. "
            "Waite lo describe gracioso pero no guerrero, un soñador cuyo casco alado alude a "
            "las gracias más altas de la imaginación."
        ),
        "resumen": (
            "Caballero no guerrero que porta una copa como ofrenda: la cortesía y la imaginación."
        ),
        "claves": ["cortesía", "ofrenda", "sueño", "mensajero", "paso"],
        "ganchos": [
            "El caballero de copas no conquista: porta una ofrenda",
            "Su marcha lenta es la de quien avanza dentro de un sueño",
        ],
    },
    "queen_of_cups": {
        "motivos": [
            "reina sentada en un trono a la orilla del mar",
            "copa cerrada y labrada con asas en forma de ángeles",
            "niños marinos tallados en el trono",
        ],
        "escena": (
            "Una reina sentada en un trono a la orilla del agua contempla una copa cerrada y "
            "muy labrada, con asas en forma de ángeles; a diferencia de las demás copas del "
            "palo, esta tiene tapa. Su trono está tallado con figuras de niños marinos. "
            "Waite la describe como alguien que ve visiones en una copa, pero que "
            "también actúa: su actividad alimenta su sueño."
        ),
        "resumen": ("Reina junto al mar que contempla una copa cerrada: visión interior y acción."),
        "claves": ["reina", "visión", "contemplación", "agua", "misterio"],
        "ganchos": [
            "La copa cerrada guarda su misterio incluso ante quien la contempla",
            "Ver y actuar caben en el mismo trono",
        ],
    },
    "king_of_cups": {
        "motivos": [
            "rey en un trono que flota sobre el mar",
            "copa en la mano derecha y cetro corto en la izquierda",
            "barco a un lado y delfín que salta al otro",
        ],
        "escena": (
            "Un rey sostiene un cetro corto en la mano izquierda y una gran copa en la "
            "derecha; su trono está asentado sobre el mar. A un lado navega un barco y al otro "
            "salta un delfín. Waite recuerda que el signo de la copa remite al agua, presente "
            "en todas las cartas de corte de este palo. Es la imagen de una autoridad serena "
            "en medio de un elemento que no se queda quieto."
        ),
        "resumen": (
            "Rey sereno sobre un trono en el mar, entre un barco y un delfín: el dominio del agua."
        ),
        "claves": ["rey", "agua", "serenidad", "dominio", "autoridad"],
        "ganchos": [
            "El rey de copas reina sobre aguas que no se quedan quietas",
            "Toda autoridad sobre el mar es un equilibrio entre el barco y el delfín",
        ],
    },
    # --------------------------------------------------------------- ESPADAS
    "ace_of_swords": {
        "motivos": [
            "mano que surge de una nube empuñando una espada",
            "corona atravesada por la punta de la espada",
            "ramas de olivo y de palma que cuelgan de la corona",
            "gotas doradas que caen sobre montañas desnudas",
        ],
        "escena": (
            "Una mano surge de una nube y empuña una espada vertical cuya punta atraviesa una "
            "corona; de ella cuelgan una rama de olivo y una de palma. Gotas doradas caen a "
            "los lados y, abajo, se ven montañas desnudas. La corona y las ramas de olivo y "
            "palma, emblemas antiguos de paz y de victoria, rematan el filo."
        ),
        "resumen": (
            "Espada coronada que surge de una nube, con olivo y palma: el filo que decide y vence."
        ),
        "claves": ["espada", "corona", "victoria", "claridad", "decisión"],
        "ganchos": [
            "La espada que sube coronada corta antes de gobernar",
            "Olivo y palma cuelgan del mismo filo: paz y victoria nacen de una decisión",
        ],
    },
    "two_of_swords": {
        "motivos": [
            "mujer con los ojos vendados sentada en un banco de piedra",
            "dos espadas cruzadas sobre su pecho",
            "mar con rocas y luna creciente detrás",
        ],
        "escena": (
            "Una mujer con los ojos vendados, sentada en un banco de piedra junto al mar, "
            "sostiene dos espadas que se cruzan sobre su pecho y se apoyan en sus hombros. "
            "Detrás, el agua con rocas y una luna creciente. La venda y los brazos cruzados la "
            "vuelven a la vez guardiana y prisionera de su propio equilibrio."
        ),
        "resumen": (
            "Mujer vendada que equilibra dos espadas cruzadas ante el mar nocturno: tregua y "
            "bloqueo."
        ),
        "claves": ["equilibrio", "venda", "tregua", "dilema", "luna"],
        "ganchos": [
            "Dos espadas cruzadas sostienen un equilibrio que nadie se atreve a romper",
            "La venda convierte la tregua en un dilema sin rostro",
        ],
    },
    "three_of_swords": {
        "motivos": [
            "corazón rojo atravesado por tres espadas",
            "nubes cargadas y lluvia al fondo",
        ],
        "escena": (
            "Tres espadas atraviesan un corazón rojo suspendido en el aire; detrás, nubes "
            "cargadas y lluvia en diagonal. No hay figura humana: la imagen es emblema puro. "
            "El corazón traspasado tiene antecedentes en la devoción a la Virgen Dolorosa y, "
            "en la historia del tarot, en el tres de espadas del mazo Sola Busca, que ya "
            "mostraba un corazón atravesado por tres espadas."
        ),
        "resumen": (
            "Corazón atravesado por tres espadas bajo la lluvia: emblema del dolor heredado "
            "del Sola Busca."
        ),
        "claves": ["corazón", "herida", "ruptura", "martirio", "tormenta"],
        "ganchos": [
            "Un corazón atravesado no necesita rostro para contar su ruptura",
            "La lluvia detrás de la herida repite el duelo sin palabras",
        ],
        "pintura": [
            "Pamela Colman Smith tomó este emblema casi literalmente del tres de espadas del "
            "mazo Sola Busca (c. 1490), uno de los préstamos más claros entre ambos mazos."
        ],
    },
    "four_of_swords": {
        "motivos": [
            "efigie de un caballero yacente sobre su tumba en actitud de oración",
            "tres espadas colgadas en la pared y una a lo largo del sepulcro",
            "vitral en lo alto",
        ],
        "escena": (
            "La efigie de un caballero yace sobre su tumba con las manos juntas en oración. "
            "Tres espadas cuelgan de la pared con las puntas hacia abajo y una cuarta reposa a "
            "lo largo del sepulcro. En lo alto, un vitral muestra una escena religiosa. Waite "
            "explica que la tumba y el ataúd sugirieron el diseño, que remite a los sepulcros "
            "góticos con caballero yacente."
        ),
        "resumen": (
            "Yacente de caballero en oración bajo un vitral: reposo, retiro y memoria funeraria."
        ),
        "claves": ["reposo", "tumba", "retiro", "oración", "pausa"],
        "ganchos": [
            "El caballero yacente descansa sin rendir sus espadas",
            "Toda pausa larga tiene algo de claustro y de tumba",
        ],
    },
    "five_of_swords": {
        "motivos": [
            "hombre que recoge espadas con gesto desdeñoso",
            "dos figuras que se alejan abatidas",
            "espadas abandonadas en el suelo",
            "cielo de nubes rasgadas",
        ],
        "escena": (
            "Un hombre de gesto desdeñoso mira alejarse a dos figuras abatidas hacia la orilla. "
            "Sus espadas han quedado en el suelo; él carga dos sobre el hombro izquierdo y "
            "sostiene una tercera con la punta hacia la tierra. Waite lo llama dueño del campo; "
            "el cielo, rasgado por nubes, acompaña una victoria sin gloria."
        ),
        "resumen": (
            "Vencedor desdeñoso que recoge las espadas de los vencidos: victoria sin honor."
        ),
        "claves": ["derrota", "victoria", "humillación", "desdén", "ruptura"],
        "ganchos": [
            "Hay victorias que dejan el campo más vacío que la derrota",
            "Quien recoge todas las espadas se queda con la ruptura",
        ],
    },
    "six_of_swords": {
        "motivos": [
            "barquero que impulsa una barca con una pértiga",
            "mujer encapuchada y niño sentados en la barca",
            "seis espadas clavadas en la embarcación",
            "orilla lejana",
        ],
        "escena": (
            "Un barquero impulsa con una pértiga una barca en la que viajan una mujer "
            "encapuchada y un niño; seis espadas van clavadas de pie en la embarcación. Se "
            "dirigen hacia la otra orilla, que se ve a lo lejos. Waite subraya que el trayecto "
            "es tranquilo, que la carga es ligera y que el trabajo no excede las fuerzas del "
            "barquero. La escena tiene la quietud de un exilio."
        ),
        "resumen": (
            "Barquero que lleva a una mujer y un niño a la otra orilla: travesía y exilio."
        ),
        "claves": ["travesia", "viaje", "exilio", "puente", "orilla"],
        "ganchos": [
            "El barquero es el puente entre dos orillas",
            "Todo viaje por agua deja una orilla en la memoria",
        ],
    },
    "seven_of_swords": {
        "motivos": [
            "hombre que se aleja de puntillas cargando cinco espadas",
            "dos espadas que quedan clavadas en el suelo",
            "campamento de tiendas al fondo",
        ],
        "escena": (
            "Un hombre se aleja con paso rápido, casi de puntillas, cargando cinco espadas "
            "mientras mira hacia atrás con una sonrisa; dos quedan clavadas en el suelo. Al "
            "fondo hay un campamento de tiendas. La escena tiene algo de picaresca: el robo, "
            "el sigilo y la burla en un mismo gesto."
        ),
        "resumen": (
            "Hombre que se escabulle de un campamento con cinco espadas: astucia, sigilo y "
            "picaresca."
        ),
        "claves": ["astucia", "sigilo", "engaño", "truco", "secreto"],
        "ganchos": [
            "El que se lleva las espadas de puntillas convierte el campamento en escenario "
            "de su truco",
            "Todo engaño tiene la sonrisa de quien mira hacia atrás",
        ],
    },
    "eight_of_swords": {
        "motivos": [
            "mujer atada y con los ojos vendados",
            "ocho espadas clavadas a su alrededor",
            "suelo encharcado y castillo sobre una roca al fondo",
        ],
        "escena": (
            "Una mujer atada y con los ojos vendados está de pie entre ocho espadas clavadas "
            "en un suelo encharcado; al fondo, un castillo sobre una roca. Waite precisa que "
            "se trata más de una sujeción pasajera que de una esclavitud sin remedio: las "
            "espadas no la encierran del todo y nadie la vigila."
        ),
        "resumen": ("Mujer atada y vendada entre espadas: encierro pasajero más que esclavitud."),
        "claves": ["atadura", "venda", "encierro", "espera", "prisión"],
        "ganchos": [
            "La atadura más fuerte es la venda, no la cuerda",
            "Ocho espadas dibujan una prisión con una salida que no se ve",
        ],
    },
    "nine_of_swords": {
        "motivos": [
            "mujer sentada en la cama con el rostro entre las manos",
            "nueve espadas horizontales sobre fondo negro",
            "colcha con rosas y signos astrológicos",
        ],
        "escena": (
            "Una mujer, sentada en su lecho, se cubre el rostro con las manos; sobre ella, "
            "nueve espadas horizontales cruzan un fondo negro. La colcha está decorada con "
            "rosas y signos astrológicos, y el costado de la cama muestra una escena tallada "
            "de combate. Waite la llama carta de desolación completa: un dolor que no admite "
            "comparación."
        ),
        "resumen": (
            "Mujer que llora en su lecho bajo nueve espadas en la oscuridad: insomnio y desolación."
        ),
        "claves": ["noche", "insomnio", "angustia", "desolación", "sombra"],
        "ganchos": [
            "En la noche cada espada pesa como un pensamiento",
            "La desolación se sienta en la cama y no deja dormir",
        ],
    },
    "ten_of_swords": {
        "motivos": [
            "figura tendida boca abajo atravesada por diez espadas",
            "cielo negro sobre un horizonte amarillo",
            "agua en calma al fondo",
        ],
        "escena": (
            "Una figura yace boca abajo en la orilla, atravesada por diez espadas clavadas en "
            "su espalda; un paño rojo la cubre en parte. El cielo es negro, pero en el "
            "horizonte asoma una franja amarilla sobre agua en calma. La escena es "
            "una de las más crudas del mazo y, a la vez, deja una luz en el horizonte."
        ),
        "resumen": (
            "Figura atravesada por diez espadas bajo un cielo negro con horizonte claro: el "
            "fin de un ciclo de dolor."
        ),
        "claves": ["final", "dolor", "ruina", "aurora", "ciclo"],
        "ganchos": [
            "Diez espadas cierran un ciclo; el horizonte amarillo anuncia la aurora",
            "Después de la ruina, el agua del fondo sigue en calma",
        ],
    },
    "page_of_swords": {
        "motivos": [
            "joven que avanza con la espada en alto sobre terreno áspero",
            "nubes agitadas y pájaros en el cielo",
            "mirada vigilante hacia un lado",
        ],
        "escena": (
            "Un joven ágil camina con paso rápido sobre un terreno áspero, sosteniendo una "
            "espada en alto con ambas manos. Las nubes se agolpan a su alrededor y unos "
            "pájaros vuelan en el cielo. Waite lo describe alerta, mirando a uno y otro lado "
            "como si esperara la aparición de un enemigo en cualquier momento."
        ),
        "resumen": (
            "Paje vigilante con la espada en alto en un paisaje ventoso: alerta y observación."
        ),
        "claves": ["vigilancia", "alerta", "control", "viento", "marcha"],
        "ganchos": [
            "El paje de espadas camina como quien espera ser atacado",
            "Toda vigilancia es una marcha que no se permite descansar",
        ],
    },
    "knight_of_swords": {
        "motivos": [
            "caballero lanzado al galope con la espada en alto",
            "caballo blanco en plena carrera",
            "árboles doblados por el viento",
        ],
        "escena": (
            "Un caballero armado se lanza al galope con la espada en alto, como si dispersara "
            "a sus enemigos; el caballo blanco corre en plena carrera y el viento dobla los "
            "árboles y deshace las nubes. Waite ve en él al héroe arquetípico del romance "
            "caballeresco y llega a compararlo con Galahad, cuya espada es veloz y certera "
            "porque su corazón es limpio."
        ),
        "resumen": ("Caballero al galope con la espada en alto: el ímpetu del héroe caballeresco."),
        "claves": ["ímpetu", "carga", "héroe", "determinación", "marcha"],
        "ganchos": [
            "El caballero de espadas no se detiene: carga contra el viento",
            "Galahad corre con la espada en alto y la determinación como estandarte",
        ],
        "literatura": [
            "Waite compara a este caballero con Galahad, el héroe puro de la búsqueda del "
            "Grial en los romances artúricos."
        ],
    },
    "queen_of_swords": {
        "motivos": [
            "reina de perfil que alza una espada vertical",
            "mano izquierda extendida",
            "trono tallado con mariposas y una cabeza alada",
            "nubes bajas y un pájaro en lo alto",
        ],
        "escena": (
            "Una reina sentada de perfil alza con la mano derecha una espada vertical cuya "
            "empuñadura descansa en el brazo del trono; la izquierda se extiende hacia "
            "delante. Su trono está tallado con mariposas y una cabeza alada, y un pájaro "
            "vuela sobre las nubes. Waite describe su rostro severo pero sereno, como el de "
            "quien conoce el dolor."
        ),
        "resumen": (
            "Reina de rostro severo con la espada erguida: juicio claro templado por la "
            "experiencia del dolor."
        ),
        "claves": ["juicio", "claridad", "severidad", "reina", "duelo"],
        "ganchos": [
            "La reina de espadas juzga con la claridad de quien ya conoció el duelo",
            "Su mano tendida corrige lo que la espada sentencia",
        ],
    },
    "king_of_swords": {
        "motivos": [
            "rey sentado de frente con la espada desenvainada",
            "trono decorado con mariposas y lunas crecientes",
            "árboles bajos y cielo con nubes",
        ],
        "escena": (
            "Un rey está sentado de frente, en actitud de juicio, con la espada desenvainada "
            "e inclinada levemente. El respaldo alto de su trono está decorado con mariposas y "
            "lunas crecientes. Waite recuerda que evoca la figura de la Justicia de los "
            "arcanos mayores, aunque representa más bien el poder de vida y muerte propio de "
            "su cargo."
        ),
        "resumen": (
            "Rey en juicio con la espada desnuda, eco de la Justicia: el poder de sentenciar."
        ),
        "claves": ["juicio", "ley", "autoridad", "sentencia", "trono"],
        "ganchos": [
            "El rey de espadas sentencia desde el trono",
            "La ley tiene filo y el rey lo sostiene sin vacilar",
        ],
    },
    # ------------------------------------------------------------------ OROS
    "ace_of_pentacles": {
        "motivos": [
            "mano que surge de una nube sosteniendo un pentáculo",
            "jardín cultivado con lirios",
            "arco de seto que se abre hacia montañas",
        ],
        "escena": (
            "Una mano surge, como de costumbre, de una nube y sostiene en la palma un gran "
            "pentáculo dorado. Debajo se extiende un jardín cultivado con lirios, y un arco de "
            "seto se abre hacia un sendero que lleva a montañas lejanas. En este mazo Waite "
            "grabó la estrella de cinco puntas en todos los oros, como signo de la "
            "correspondencia de los cuatro elementos en la naturaleza humana."
        ),
        "resumen": (
            "Pentáculo ofrecido desde una nube sobre un jardín con arco: el comienzo de los "
            "bienes de la tierra."
        ),
        "claves": ["tierra", "jardín", "comienzo", "abundancia", "camino"],
        "ganchos": [
            "El jardín de los oros empieza con una moneda ofrecida desde lo alto",
            "El arco del seto abre un camino hacia la abundancia",
        ],
    },
    "two_of_pentacles": {
        "motivos": [
            "joven que baila con un pentáculo en cada mano",
            "cinta en forma de ocho tendido que une los oros",
            "barcos sobre olas altas al fondo",
        ],
        "escena": (
            "Un joven con un alto gorro baila mientras sostiene un pentáculo en cada mano, "
            "unidos por una cinta sin fin que dibuja un ocho tendido, como el signo del "
            "infinito. Detrás, dos barcos suben y bajan sobre olas altas. La figura "
            "recuerda a los malabaristas de feria, que mantienen todo en movimiento."
        ),
        "resumen": (
            "Joven que baila con dos oros unidos por un lazo infinito: juego y equilibrio."
        ),
        "claves": ["malabar", "juego", "equilibrio", "danza", "ciclo"],
        "ganchos": [
            "El malabarista mantiene dos oros en el aire con la destreza de un juego",
            "Los barcos suben y bajan al ritmo de la misma danza",
        ],
    },
    "three_of_pentacles": {
        "motivos": [
            "escultor que trabaja en la arquería de una iglesia",
            "monje y personaje con un plano que observan la obra",
            "tres pentáculos tallados en la bóveda gótica",
        ],
        "escena": (
            "Un escultor, subido a un banco, trabaja en la arquería de un monasterio o iglesia "
            "gótica, donde tres pentáculos están tallados en la bóveda. A su lado, un monje y "
            "un personaje que sostiene un plano consultan con él la obra. Waite pide "
            "compararla con el Ocho de Oros: el aprendiz ha recibido su recompensa y ahora "
            "trabaja en serio."
        ),
        "resumen": (
            "Escultor que trabaja en una iglesia ante un monje y un comitente con planos: el "
            "oficio y la obra colectiva."
        ),
        "claves": ["oficio", "arquitectura", "iglesia", "colaboración", "maestría"],
        "ganchos": [
            "El oficio se vuelve arquitectura cuando otros miran el plano",
            "En la iglesia gótica la piedra tallada es tradición compartida",
        ],
    },
    "four_of_pentacles": {
        "motivos": [
            "figura coronada que abraza un pentáculo contra el pecho",
            "un pentáculo sobre la corona y dos bajo los pies",
            "ciudad al fondo",
        ],
        "escena": (
            "Una figura coronada está sentada con un pentáculo sobre la corona, otro apretado "
            "entre brazos y manos contra el pecho y dos más bajo los pies. Detrás se extiende "
            "una ciudad. Waite lo resume en una frase: retiene lo que tiene. Es el retrato del "
            "avaro, figura moral de larga tradición en la literatura y la pintura europeas."
        ),
        "resumen": (
            "Figura coronada que aferra sus oros ante la ciudad: posesión, retención y avaricia."
        ),
        "claves": ["posesión", "control", "corona", "ciudad", "avaricia"],
        "ganchos": [
            "El que abraza su oro con todo el cuerpo ya no tiene manos para otra cosa",
            "La corona sobre la moneda convierte la posesión en atadura",
        ],
    },
    "five_of_pentacles": {
        "motivos": [
            "dos mendigos que caminan bajo la nieve",
            "vitral iluminado con cinco pentáculos",
            "muletas y pies descalzos",
        ],
        "escena": (
            "Dos mendigos atraviesan una tormenta de nieve frente a un ventanal iluminado; uno "
            "avanza con muletas y el otro se envuelve en un chal. El vitral, encendido desde "
            "dentro, muestra cinco pentáculos. La escena pone a la pobreza junto a la luz de "
            "una iglesia o de una casa en la que no entran."
        ),
        "resumen": (
            "Mendigos bajo la nieve junto a un vitral iluminado: pobreza, exclusión y caridad "
            "no alcanzada."
        ),
        "claves": ["pobreza", "nieve", "exclusión", "margen", "vagabundo"],
        "ganchos": [
            "La luz del vitral no llega a quienes caminan en el margen",
            "La nieve borra el camino de los que no tienen techo",
        ],
    },
    "six_of_pentacles": {
        "motivos": [
            "mercader que sostiene una balanza",
            "monedas que reparte a dos mendigos arrodillados",
            "seis pentáculos alrededor",
        ],
        "escena": (
            "Un personaje vestido de mercader sostiene una balanza en una mano y con la otra "
            "deja caer monedas a uno de los dos necesitados arrodillados a sus pies. Seis "
            "pentáculos flotan alrededor. Waite lo presenta como testimonio de su éxito y de "
            "su buen corazón; la balanza introduce, sin embargo, la medida del don: quién "
            "recibe y cuánto."
        ),
        "resumen": (
            "Mercader con balanza que reparte monedas a dos mendigos: limosna, medida y jerarquía."
        ),
        "claves": ["limosna", "balanza", "medida", "generosidad", "jerarquía"],
        "ganchos": [
            "La balanza del mercader pesa también la mano que da",
            "Toda limosna dibuja una jerarquía entre quien está de pie y quien se arrodilla",
        ],
    },
    "seven_of_pentacles": {
        "motivos": [
            "joven apoyado en su azada que mira sus pentáculos",
            "siete pentáculos que cuelgan de una mata verde",
            "campo cultivado",
        ],
        "escena": (
            "Un joven, apoyado en su bastón o azada, contempla con atención siete pentáculos "
            "que cuelgan de una mata verde a su derecha. Waite comenta que parecen ser sus "
            "tesoros y que su corazón está allí. Es la escena del agricultor que espera: el "
            "trabajo ya está hecho y la cosecha todavía sigue en la planta."
        ),
        "resumen": (
            "Labrador que contempla siete oros en la mata: el trabajo hecho y la espera de la "
            "cosecha."
        ),
        "claves": ["espera", "cosecha", "trabajo", "paciencia", "tiempo"],
        "ganchos": [
            "La cosecha enseña que todo trabajo tiene su tiempo de espera",
            "El labrador mira la planta como quien mide el porvenir",
        ],
    },
    "eight_of_pentacles": {
        "motivos": [
            "artesano que cincela pentáculos en su banco",
            "pentáculos terminados expuestos en un poste",
            "pueblo lejano",
        ],
        "escena": (
            "Un artesano sentado en su banco cincela un pentáculo; los que ya ha terminado "
            "están expuestos en un poste a su lado, como trofeos de su trabajo. Al fondo se "
            "adivina un pueblo. Waite relaciona esta carta con el Tres de Oros: aquí el "
            "oficio está todavía en su etapa de aprendizaje y repetición."
        ),
        "resumen": (
            "Artesano que repite su obra en el banco: aprendizaje, oficio y perseverancia."
        ),
        "claves": ["oficio", "aprendizaje", "destreza", "repetición", "disciplina"],
        "ganchos": [
            "La destreza nace de repetir la misma moneda hasta que sale perfecta",
            "El taller tiene su propio tiempo, lento y paciente",
        ],
    },
    "nine_of_pentacles": {
        "motivos": [
            "dama con un halcón en la muñeca",
            "viñedo cargado de uvas",
            "casa señorial al fondo",
        ],
        "escena": (
            "Una dama con un ave de cetrería en la muñeca enguantada está de pie entre parras "
            "cargadas de uvas, en el jardín de una casa señorial. Viste un manto bordado con "
            "flores. Waite subraya la amplitud del dominio, que sugiere abundancia en todo y "
            "quizá sea posesión de ella misma. La cetrería fue un privilegio aristocrático en "
            "la Europa medieval y renacentista."
        ),
        "resumen": ("Dama con halcón en su viñedo señorial: abundancia, autonomía y refinamiento."),
        "claves": ["abundancia", "viñedo", "cosecha", "dominio", "refinamiento"],
        "ganchos": [
            "La abundancia del viñedo es también la de un dominio propio",
            "El halcón aguarda la orden de su dueña",
        ],
    },
    "ten_of_pentacles": {
        "motivos": [
            "anciano sentado junto a dos perros blancos",
            "pareja y niño bajo un arco que da entrada a una casa",
            "diez pentáculos dispuestos como el Árbol de la Vida",
        ],
        "escena": (
            "Bajo un arco que da entrada a una casa y a su dominio, un hombre y una mujer "
            "están acompañados por un niño, que mira con curiosidad a dos perros que se "
            "acercan a un anciano sentado en primer plano; la mano del niño descansa sobre "
            "uno de ellos. Diez pentáculos se reparten por la escena siguiendo el esquema del "
            "Árbol de la Vida cabalístico. Es el retrato de tres generaciones y de una casa."
        ),
        "resumen": (
            "Tres generaciones bajo el arco de una casa señorial: linaje, herencia y patrimonio."
        ),
        "claves": ["linaje", "herencia", "casa", "vejez", "generaciones"],
        "ganchos": [
            "La herencia pasa de la vejez a la infancia bajo el mismo arco",
            "Una casa es un linaje que se transmite piedra a piedra",
        ],
    },
    "page_of_pentacles": {
        "motivos": [
            "joven que contempla un pentáculo sostenido en alto",
            "campo arado y arboleda",
            "montaña al fondo",
        ],
        "escena": (
            "Un joven de pie en un prado florido contempla con atención el pentáculo que "
            "sostiene en alto entre sus manos. Waite dice que avanza despacio, ajeno a lo que "
            "lo rodea, absorto en su objeto. Detrás se ven surcos arados, una arboleda y una "
            "montaña. Es la figura del estudiante concentrado en lo que tiene entre manos."
        ),
        "resumen": "Joven absorto en el pentáculo que sostiene: el estudio y la aplicación.",
        "claves": ["estudio", "aplicación", "contemplación", "tierra", "paciencia"],
        "ganchos": [
            "El paje de oros mira su moneda como quien estudia un misterio",
            "Cada paso lento sobre el campo arado es parte del aprendizaje",
        ],
    },
    "knight_of_pentacles": {
        "motivos": [
            "caballero inmóvil sobre un caballo negro y pesado",
            "pentáculo sostenido en la mano",
            "campo arado en surcos",
        ],
        "escena": (
            "Un caballero monta un caballo negro, macizo y quieto, sobre un campo arado en "
            "surcos; sostiene su pentáculo y lo muestra sin mirarlo. Waite describe al caballo "
            "como lento, resistente y pesado, y a su jinete con un aspecto que le corresponde. "
            "Es el único caballero del mazo que no se mueve: la paciencia y el trabajo de la "
            "tierra en lugar de la aventura."
        ),
        "resumen": (
            "Caballero quieto sobre un caballo pesado ante campos arados: constancia y trabajo."
        ),
        "claves": ["constancia", "paciencia", "tierra", "deber", "pausa"],
        "ganchos": [
            "El caballero de oros no corre: su marcha es la del arado",
            "La pausa del caballo pesado guarda la fuerza de la cosecha",
        ],
    },
    "queen_of_pentacles": {
        "motivos": [
            "reina sentada en un trono labrado en un jardín",
            "pentáculo sostenido en el regazo",
            "rosas en arco y un conejo a sus pies",
        ],
        "escena": (
            "Una reina, sentada en un trono de piedra labrado, sostiene en "
            "el regazo un pentáculo que contempla. La rodea un jardín frondoso con rosas en "
            "arco, y a sus pies asoma un conejo. Waite le atribuye grandeza de alma y una "
            "seriedad inteligente: contempla su símbolo y quizá ve en él mundos enteros."
        ),
        "resumen": (
            "Reina que contempla el oro en su regazo, en un jardín fértil: cuidado y abundancia."
        ),
        "claves": ["reina", "jardín", "fertilidad", "cuidado", "abundancia"],
        "ganchos": [
            "La reina de oros sostiene la abundancia en el regazo como a una cosecha",
            "En su jardín la fertilidad se cuida antes de mostrarse",
        ],
    },
    "king_of_pentacles": {
        "motivos": [
            "rey en un trono decorado con cabezas de toro",
            "manto bordado con racimos de uvas y hojas de vid",
            "castillo al fondo",
        ],
        "escena": (
            "Un rey de rostro oscuro está sentado en un trono adornado con cabezas de toro, "
            "que Waite señala como símbolo recurrente. Su manto está bordado con racimos de "
            "uvas y hojas de vid, que casi lo funden con el jardín, y detrás se levanta un "
            "castillo. Sostiene un cetro y un pentáculo apoyado sobre la rodilla."
        ),
        "resumen": ("Rey entre vides y cabezas de toro: la riqueza de la tierra ya consolidada."),
        "claves": ["prosperidad", "tierra", "trono", "vid", "abundancia"],
        "ganchos": [
            "El rey de oros viste la cosecha como un manto",
            "Su trono de toros afirma el poder de lo que crece despacio",
        ],
    },
    # ---------------------------------------------------------------- BASTOS
    "ace_of_wands": {
        "motivos": [
            "mano que surge de una nube empuñando un basto con brotes",
            "hojas que caen del basto",
            "castillo en una colina y río",
        ],
        "escena": (
            "Una mano surge de una nube y empuña un basto grueso del que brotan hojas, algunas "
            "de las cuales caen al aire. Abajo se extiende un paisaje con un río, árboles y un "
            "castillo en lo alto de una colina. Waite advierte que en este palo los bastos "
            "siempre tienen hojas, porque es un palo de vida y de animación."
        ),
        "resumen": (
            "Basto con brotes ofrecido desde una nube: el impulso vital con que empieza el palo."
        ),
        "claves": ["brote", "impulso", "vida", "comienzo", "fuego"],
        "ganchos": [
            "El basto que brota anuncia un comienzo",
            "Toda vida empieza en una rama que todavía no conoce su forma",
        ],
    },
    "two_of_wands": {
        "motivos": [
            "hombre en una azotea almenada con un globo en la mano",
            "dos bastos, uno sujeto a la pared con un anillo",
            "rosas y lirios cruzados en el muro",
        ],
        "escena": (
            "Un hombre alto, de pie en una azotea almenada, mira el mar y la costa con un "
            "globo terráqueo en la mano derecha; con la izquierda sujeta un basto, y otro está "
            "fijado al muro con un anillo. En la pared aparecen rosas y lirios cruzados. Waite "
            "compara su melancolía con la de Alejandro ante la grandeza de las riquezas de "
            "este mundo."
        ),
        "resumen": ("Señor que contempla un globo desde su almena: dominio, ambición y horizonte."),
        "claves": ["dominio", "horizonte", "ambición", "mundo", "decisión"],
        "ganchos": [
            "Quien sostiene el mundo en la mano descubre que no le alcanza",
            "Desde la almena todo dominio parece una encrucijada",
        ],
        "literatura": [
            "Waite evoca aquí la melancolía de Alejandro Magno en medio de la grandeza "
            "terrenal, tópico moral de la literatura antigua y medieval."
        ],
    },
    "three_of_wands": {
        "motivos": [
            "figura de espaldas en un acantilado que mira el mar",
            "tres bastos plantados en el suelo",
            "barcos que navegan",
        ],
        "escena": (
            "Un personaje sereno y majestuoso, de espaldas, mira desde el borde de un "
            "acantilado los barcos que cruzan el mar; tres bastos están plantados en el suelo "
            "y él se apoya levemente en uno de ellos. Es una imagen del comercio marítimo y de "
            "la espera de lo que llega por el agua."
        ),
        "resumen": (
            "Figura en un acantilado que mira pasar barcos: comercio, exploración y espera."
        ),
        "claves": ["horizonte", "comercio", "espera", "viaje", "exploración"],
        "ganchos": [
            "Los barcos que pasan llevan algo de quien los mira alejarse",
            "La espera en el acantilado tiene la forma de un viaje",
        ],
    },
    "four_of_wands": {
        "motivos": [
            "cuatro bastos con una guirnalda colgada",
            "dos mujeres que alzan ramos de flores",
            "puente sobre un foso y casa señorial al fondo",
        ],
        "escena": (
            "De cuatro grandes bastos plantados en primer plano cuelga una gran guirnalda; dos "
            "figuras femeninas alzan ramos de flores y, a su lado, un puente sobre un foso "
            "lleva a una antigua casa señorial. La escena tiene aire de fiesta campestre, de "
            "cosecha celebrada o de boda a las puertas de una casa."
        ),
        "resumen": (
            "Guirnalda entre cuatro bastos y figuras que celebran ante una casa: fiesta, "
            "refugio y cosecha."
        ),
        "claves": ["fiesta", "guirnalda", "cosecha", "hogar", "umbral"],
        "ganchos": [
            "La guirnalda convierte cuatro bastos en el umbral de una fiesta",
            "La cosecha se celebra a las puertas de la casa",
        ],
    },
    "five_of_wands": {
        "motivos": [
            "cinco jóvenes que blanden bastos",
            "combate fingido",
            "terreno pedregoso",
        ],
        "escena": (
            "Un grupo de cinco jóvenes blande sus bastos en todas direcciones, como en un "
            "juego o una pelea. Waite lo llama guerra de imitación, un simulacro de combate. "
            "La escena recuerda los juegos de destreza y los torneos de las fiestas "
            "populares, donde la lucha es a la vez entrenamiento y espectáculo."
        ),
        "resumen": (
            "Jóvenes que se enfrentan con bastos en un combate fingido: rivalidad y juego."
        ),
        "claves": ["rivalidad", "juego", "combate", "desorden", "destreza"],
        "ganchos": [
            "El combate fingido es un juego que se toma en serio",
            "Cinco bastos cruzados no dibujan ningún orden",
        ],
    },
    "six_of_wands": {
        "motivos": [
            "jinete coronado de laurel",
            "basto adornado con una corona de laurel",
            "hombres a pie con bastos alrededor",
        ],
        "escena": (
            "Un jinete coronado de laurel lleva un basto adornado con otra corona de laurel; "
            "a su lado marchan hombres a pie con sus bastos. El caballo, cubierto con una "
            "gualdrapa, avanza entre la multitud. Es la iconografía del triunfo a la romana: "
            "el regreso del vencedor en procesión."
        ),
        "resumen": (
            "Jinete laureado que avanza entre la gente: el triunfo y la procesión del vencedor."
        ),
        "claves": ["victoria", "laurel", "procesión", "triunfo", "gloria"],
        "ganchos": [
            "El laurel convierte el retorno en procesión",
            "Toda victoria necesita quien la mire pasar",
        ],
    },
    "seven_of_wands": {
        "motivos": [
            "joven en una altura que blande un basto",
            "seis bastos que se alzan contra él desde abajo",
            "terreno escarpado",
        ],
        "escena": (
            "Un joven, de pie sobre una altura escarpada, blande un basto con ambas manos "
            "mientras seis bastos se alzan contra él desde abajo. Waite lo describe así: son "
            "seis contra uno, pero el que está arriba ocupa la posición ventajosa. Es la "
            "imagen de una defensa sostenida desde lo alto."
        ),
        "resumen": ("Joven que defiende una altura frente a seis bastos: resistencia y ventaja."),
        "claves": ["resistencia", "defensa", "altura", "combate", "voluntad"],
        "ganchos": [
            "La altura le da al que resiste un poder que el número no tiene",
            "La defensa es una forma de voluntad que no retrocede",
        ],
    },
    "eight_of_wands": {
        "motivos": [
            "ocho bastos que vuelan en diagonal",
            "campo abierto con un río y una colina",
            "cielo despejado",
        ],
        "escena": (
            "Ocho bastos vuelan en diagonal sobre un campo abierto con un río y una colina, "
            "todos en la misma dirección y a punto de tocar tierra. Waite lo describe como "
            "movimiento a través de lo inmóvil. No hay figuras: la carta entera es vuelo, una "
            "de las pocas del mazo sin presencia humana."
        ),
        "resumen": (
            "Ocho bastos en vuelo sobre un paisaje abierto: velocidad y llegada inminente."
        ),
        "claves": ["velocidad", "vuelo", "mensaje", "llegada", "marcha"],
        "ganchos": [
            "Ocho bastos en el aire son un mensaje que ya está en camino",
            "La velocidad termina siempre en tierra",
        ],
    },
    "nine_of_wands": {
        "motivos": [
            "hombre con la cabeza vendada que se apoya en su basto",
            "ocho bastos alineados detrás como una empalizada",
            "mirada de alerta",
        ],
        "escena": (
            "Un hombre con la cabeza vendada se apoya en su basto y mira con expresión "
            "expectante, como si aguardara a un enemigo. Detrás de él, ocho bastos se alinean "
            "erguidos y ordenados como una empalizada. Es la imagen del centinela herido que "
            "sigue en su puesto."
        ),
        "resumen": ("Centinela herido junto a una empalizada de bastos: resistencia y vigilancia."),
        "claves": ["vigilancia", "herida", "espera", "defensa", "resistencia"],
        "ganchos": [
            "El centinela herido espera detrás de su empalizada",
            "Ocho bastos en orden son la última muralla",
        ],
    },
    "ten_of_wands": {
        "motivos": [
            "hombre encorvado que carga diez bastos",
            "camino hacia una casa o un pueblo",
            "campos de labranza",
        ],
        "escena": (
            "Un hombre avanza encorvado bajo el peso de los diez bastos que carga en brazos, "
            "con la cara casi oculta tras ellos. Se dirige hacia una casa o un pueblo al "
            "fondo, entre campos. Es la imagen del esfuerzo llevado al límite: la carga ya no "
            "deja ver el camino."
        ),
        "resumen": (
            "Hombre que avanza agobiado por diez bastos hacia un pueblo: carga, esfuerzo y fin "
            "de un ciclo."
        ),
        "claves": ["carga", "esfuerzo", "peso", "cansancio", "ciclo"],
        "ganchos": [
            "La carga ya no deja ver el camino",
            "Diez bastos al hombro son una atadura que uno mismo eligió",
        ],
    },
    "page_of_wands": {
        "motivos": [
            "joven de pie que sostiene un basto y lo mira",
            "pirámides o montículos en un desierto",
            "túnica estampada con salamandras",
        ],
        "escena": (
            "En un paisaje parecido al del caballero, con montículos o pirámides al fondo, un "
            "joven de pie sostiene su basto y lo contempla, en actitud de proclamar algo. Su "
            "túnica está estampada con salamandras, el animal que la tradición alquímica "
            "asociaba al fuego. Waite lo describe desconocido pero fiel, portador de noticias "
            "extrañas."
        ),
        "resumen": (
            "Paje en un paisaje desértico con salamandras en la túnica: el anuncio y el "
            "impulso juvenil."
        ),
        "claves": ["mensaje", "anuncio", "fuego", "desierto", "juventud"],
        "ganchos": [
            "El paje de bastos proclama noticias que nadie esperaba",
            "Las salamandras de su túnica recuerdan la alquimia del fuego",
        ],
    },
    "knight_of_wands": {
        "motivos": [
            "caballero sobre un caballo encabritado",
            "basto corto en la mano",
            "pirámides o montículos al fondo",
            "túnica estampada con salamandras",
        ],
        "escena": (
            "Un caballero armado, con túnica estampada de salamandras y penacho rojo, monta "
            "un caballo encabritado y sostiene un basto corto. Waite lo describe de viaje, "
            "armado pero no en misión guerrera, pasando junto a montículos o pirámides; el "
            "movimiento del caballo revela el carácter precipitado del jinete."
        ),
        "resumen": (
            "Caballero de viaje sobre un caballo encabritado junto a pirámides: el ímpetu y "
            "la partida."
        ),
        "claves": ["viaje", "ímpetu", "partida", "fuego", "aventura"],
        "ganchos": [
            "El caballero de bastos se lanza a la partida antes de saber adónde",
            "Su viaje es una marcha precipitada hacia el horizonte",
        ],
    },
    "queen_of_wands": {
        "motivos": [
            "reina en un trono decorado con leones",
            "basto con hojas en una mano y girasol en la otra",
            "gato negro a sus pies",
        ],
        "escena": (
            "Una reina sentada de frente en un trono decorado con leones sostiene un basto "
            "con hojas en una mano y un girasol en la otra; a sus pies hay un gato negro. "
            "Waite recuerda que en todo este palo los bastos tienen hojas porque es un palo de "
            "vida y animación, y que la personalidad de la reina corresponde a la del rey, "
            "aunque es más magnética."
        ),
        "resumen": (
            "Reina con girasol, leones y gato negro: la vitalidad del fuego hecha presencia."
        ),
        "claves": ["reina", "vitalidad", "girasol", "fuego", "presencia"],
        "ganchos": [
            "El girasol en su mano sigue al sol como la corte sigue a su reina",
            "El gato negro a sus pies guarda la sombra del fuego",
        ],
    },
    "king_of_wands": {
        "motivos": [
            "rey sentado con un basto florido",
            "leones y salamandras en el respaldo del trono",
            "salamandra viva a sus pies",
        ],
        "escena": (
            "Un rey alza un basto florido y lleva, como sus correspondientes de los otros "
            "palos, un gorro de dignidad bajo la corona. El león, emblema con el que Waite lo "
            "vincula, está pintado en el respaldo de su trono junto con salamandras, y una "
            "salamandra viva asoma a sus pies. Waite describe su naturaleza como ardiente, "
            "ágil, animada y noble."
        ),
        "resumen": (
            "Rey con basto florido y emblemas de león y salamandra: el fuego hecho autoridad."
        ),
        "claves": ["rey", "fuego", "autoridad", "nobleza", "impulso"],
        "ganchos": [
            "Su gobierno arde como un fuego que no se apaga",
            "El león de su trono y la salamandra a sus pies sostienen la misma corona",
        ],
    },
}
