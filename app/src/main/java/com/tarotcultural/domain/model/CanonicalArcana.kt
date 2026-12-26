package com.tarotcultural.domain.model

/**
 * Catálogo canónico de los 22 arcanos mayores.
 *
 * Los `cardId` son agnósticos de mazo: un Rider-Waite, un Marsella o un
 * Visconti-Sforza mapean al mismo identificador. Los alias cubren español,
 * inglés (también los nombres del Thoth), francés (patrón de Marsella),
 * italiano (denominaciones históricas de los trionfi), alemán, portugués y
 * catalán, para que el normalizador lea mazos de cualquiera de esas lenguas.
 * Las grafías antiguas de Marsella (V por U, I por J: «LE BATELEVR») se
 * resuelven al plegar el texto, no aquí.
 *
 * `culturalThemes` usa los identificadores de [ThemeLexicon]; los ejes
 * compartidos entre cartas son deliberados: de sus intersecciones nace la
 * narrativa relacional.
 */
object CanonicalArcana {

    private val baseCards: List<MajorArcanaCard> = listOf(
        MajorArcanaCard(
            cardId = "the_fool",
            canonicalName = "El Loco",
            number = 0,
            aliases = listOf("The Fool", "Le Mat", "Le Fou", "Il Matto", "El Bufón", "O Louco"),
            coreSymbols = listOf("caminante", "hatillo", "perro", "precipicio"),
            iconographicMarkers = listOf("figura en marcha hacia el borde", "vestimenta de juglar", "animal que muerde o acompaña"),
            culturalThemes = listOf("umbral", "transito", "juego", "margen_social")
        ),
        MajorArcanaCard(
            cardId = "the_magician",
            canonicalName = "El Mago",
            number = 1,
            aliases = listOf("The Magician", "Le Bateleur", "Il Bagatto", "Il Bagatello", "El Prestidigitador", "The Juggler"),
            coreSymbols = listOf("mesa de oficio", "vara", "objetos de juego", "sombrero de ala ancha"),
            iconographicMarkers = listOf("mesa con instrumentos", "gesto de la mano alzada", "signo de infinito o sombrero lemniscata"),
            culturalThemes = listOf("juego", "artificio", "voluntad", "umbral")
        ),
        MajorArcanaCard(
            cardId = "the_high_priestess",
            canonicalName = "La Sacerdotisa",
            number = 2,
            aliases = listOf("The High Priestess", "La Papesse", "La Papisa", "La Papessa", "Juno", "The Popess"),
            coreSymbols = listOf("libro abierto", "velo", "tiara", "columnas"),
            iconographicMarkers = listOf("figura femenina entronizada con libro", "velo entre columnas", "tiara papal"),
            culturalThemes = listOf("saber_oculto", "ley", "margen_social", "revelacion")
        ),
        MajorArcanaCard(
            cardId = "the_empress",
            canonicalName = "La Emperatriz",
            number = 3,
            aliases = listOf("The Empress", "L'Impératrice", "L'Imperatrice", "La Emperadora"),
            coreSymbols = listOf("escudo con águila", "cetro", "trono", "campo fértil"),
            iconographicMarkers = listOf("figura femenina coronada con escudo heráldico", "cetro con orbe"),
            culturalThemes = listOf("soberania", "fecundidad", "orden", "deseo")
        ),
        MajorArcanaCard(
            cardId = "the_emperor",
            canonicalName = "El Emperador",
            number = 4,
            aliases = listOf("The Emperor", "L'Empereur", "L'Imperatore"),
            coreSymbols = listOf("trono", "águila imperial", "cetro", "armadura"),
            iconographicMarkers = listOf("figura masculina entronizada de perfil", "piernas cruzadas en escuadra", "orbe imperial"),
            culturalThemes = listOf("orden", "ley", "soberania", "poder")
        ),
        MajorArcanaCard(
            cardId = "the_hierophant",
            canonicalName = "El Papa",
            number = 5,
            aliases = listOf("The Hierophant", "Le Pape", "Il Papa", "El Sumo Sacerdote", "The Pope", "Jupiter", "El Hierofante"),
            coreSymbols = listOf("tiara de tres coronas", "llaves", "bendición", "acólitos"),
            iconographicMarkers = listOf("figura pontificia bendiciendo", "dos figuras menores arrodilladas", "báculo de triple cruz"),
            culturalThemes = listOf("ley", "tradicion", "mediacion", "orden")
        ),
        MajorArcanaCard(
            cardId = "the_lovers",
            canonicalName = "Los Enamorados",
            number = 6,
            aliases = listOf("The Lovers", "L'Amoureux", "Gli Amanti", "L'Amore", "El Enamorado", "Los Amantes"),
            coreSymbols = listOf("pareja o trío", "cupido", "flecha", "jardín"),
            iconographicMarkers = listOf("figura entre dos mujeres (Marsella)", "ángel sobre pareja (Waite)", "cupido apuntando"),
            culturalThemes = listOf("deseo", "eleccion", "umbral", "union")
        ),
        MajorArcanaCard(
            cardId = "the_chariot",
            canonicalName = "El Carro",
            number = 7,
            aliases = listOf("The Chariot", "Le Chariot", "Il Carro", "El Carruaje"),
            coreSymbols = listOf("carro triunfal", "caballos o esfinges", "dosel", "corona"),
            iconographicMarkers = listOf("auriga coronado bajo dosel", "dos animales de tiro en direcciones opuestas"),
            culturalThemes = listOf("voluntad", "poder", "transito", "triunfo")
        ),
        MajorArcanaCard(
            cardId = "justice",
            canonicalName = "La Justicia",
            number = 8,
            aliases = listOf("Justice", "La Justice", "La Giustizia"),
            coreSymbols = listOf("balanza", "espada", "trono", "corona"),
            iconographicMarkers = listOf("figura sedente con balanza y espada en alto", "mirada frontal"),
            culturalThemes = listOf("ley", "medida", "orden", "juicio")
        ),
        MajorArcanaCard(
            cardId = "the_hermit",
            canonicalName = "El Ermitaño",
            number = 9,
            aliases = listOf("The Hermit", "L'Hermite", "L'Ermite", "L'Eremita", "Il Vecchio", "Il Gobbo", "El Eremita"),
            coreSymbols = listOf("linterna", "bastón", "manto", "reloj de arena"),
            iconographicMarkers = listOf("anciano encapuchado con lámpara", "bastón de peregrino"),
            culturalThemes = listOf("tiempo", "saber_oculto", "retiro", "transito")
        ),
        MajorArcanaCard(
            cardId = "wheel_of_fortune",
            canonicalName = "La Rueda de la Fortuna",
            number = 10,
            aliases = listOf("Wheel of Fortune", "La Roue de Fortune", "La Ruota della Fortuna", "La Rueda", "The Wheel"),
            coreSymbols = listOf("rueda", "figuras que ascienden y caen", "manivela", "esfinge o mono"),
            iconographicMarkers = listOf("rueda con criaturas en tres posiciones", "figura coronada en la cúspide"),
            culturalThemes = listOf("ciclo", "fortuna", "tiempo", "caida")
        ),
        MajorArcanaCard(
            cardId = "strength",
            canonicalName = "La Fuerza",
            number = 11,
            aliases = listOf("Strength", "La Force", "La Forza", "La Fortaleza", "Fortitude"),
            coreSymbols = listOf("león", "fauces abiertas", "sombrero lemniscata", "columna rota"),
            iconographicMarkers = listOf("figura femenina abriendo o cerrando las fauces de un león"),
            culturalThemes = listOf("voluntad", "medida", "deseo", "poder")
        ),
        MajorArcanaCard(
            cardId = "the_hanged_man",
            canonicalName = "El Colgado",
            number = 12,
            aliases = listOf("The Hanged Man", "Le Pendu", "L'Appeso", "L'Impiccato", "El Ahorcado", "Il Traditore"),
            coreSymbols = listOf("horca de dos postes", "pierna cruzada en cuatro", "cabeza abajo", "monedas que caen"),
            iconographicMarkers = listOf("figura suspendida por un pie", "rostro sereno invertido"),
            culturalThemes = listOf("sacrificio", "suspension", "margen_social", "revelacion")
        ),
        MajorArcanaCard(
            cardId = "death",
            canonicalName = "La Muerte",
            number = 13,
            aliases = listOf("Death", "La Mort", "La Morte", "El Arcano Sin Nombre", "L'Arcane sans nom", "XIII"),
            coreSymbols = listOf("esqueleto", "guadaña", "cabezas y manos en el suelo", "caballo blanco"),
            iconographicMarkers = listOf("esqueleto segando", "campo con restos que rebrotan"),
            culturalThemes = listOf("muerte", "transformacion", "ciclo", "caida")
        ),
        MajorArcanaCard(
            cardId = "temperance",
            canonicalName = "La Templanza",
            number = 14,
            aliases = listOf("Temperance", "Tempérance", "La Temperanza"),
            coreSymbols = listOf("dos vasijas", "agua trasvasada", "alas", "flor de iris"),
            iconographicMarkers = listOf("figura alada vertiendo líquido entre dos copas", "un pie en el agua"),
            culturalThemes = listOf("medida", "mezcla", "transito", "union")
        ),
        MajorArcanaCard(
            cardId = "the_devil",
            canonicalName = "El Diablo",
            number = 15,
            aliases = listOf("The Devil", "Le Diable", "Il Diavolo", "El Demonio"),
            coreSymbols = listOf("figura cornuda", "antorcha", "cadenas", "dos figuras atadas"),
            iconographicMarkers = listOf("demonio sobre pedestal", "pareja encadenada a sus pies", "alas de murciélago"),
            culturalThemes = listOf("sombra", "deseo", "atadura", "poder")
        ),
        MajorArcanaCard(
            cardId = "the_tower",
            canonicalName = "La Torre",
            number = 16,
            aliases = listOf("The Tower", "La Maison Dieu", "La Torre", "La Casa de Dios", "The House of God", "La Torre Fulminada"),
            coreSymbols = listOf("torre almenada", "rayo o fuego celeste", "figuras cayendo", "corona desprendida"),
            iconographicMarkers = listOf("edificio golpeado por fuego del cielo", "dos figuras precipitándose"),
            culturalThemes = listOf("caida", "fractura", "orden", "revelacion")
        ),
        MajorArcanaCard(
            cardId = "the_star",
            canonicalName = "La Estrella",
            number = 17,
            aliases = listOf("The Star", "L'Étoile", "L'Estoille", "La Stella", "Las Estrellas"),
            coreSymbols = listOf("estrella de ocho puntas", "mujer arrodillada", "dos cántaros", "agua sobre tierra y río"),
            iconographicMarkers = listOf("figura desnuda vertiendo agua bajo estrellas", "ave sobre un árbol"),
            culturalThemes = listOf("renovacion", "esperanza", "revelacion", "mezcla")
        ),
        MajorArcanaCard(
            cardId = "the_moon",
            canonicalName = "La Luna",
            number = 18,
            aliases = listOf("The Moon", "La Lune", "La Luna"),
            coreSymbols = listOf("luna con rostro", "dos torres", "dos perros o lobos", "cangrejo en el agua"),
            iconographicMarkers = listOf("astro que gotea rocío", "camino entre dos torres", "criatura acuática"),
            culturalThemes = listOf("noche", "incertidumbre", "sombra", "transito")
        ),
        MajorArcanaCard(
            cardId = "the_sun",
            canonicalName = "El Sol",
            number = 19,
            aliases = listOf("The Sun", "Le Soleil", "Il Sole"),
            coreSymbols = listOf("sol con rostro", "dos niños o gemelos", "muro", "gotas de luz"),
            iconographicMarkers = listOf("astro frontal radiante", "pareja infantil ante un muro bajo"),
            culturalThemes = listOf("luz", "union", "plenitud", "juego")
        ),
        MajorArcanaCard(
            cardId = "judgement",
            canonicalName = "El Juicio",
            number = 20,
            aliases = listOf("Judgement", "Judgment", "Le Jugement", "Il Giudizio", "El Ángel", "The Last Judgment"),
            coreSymbols = listOf("ángel con trompeta", "sepulcros abiertos", "figuras resucitando", "estandarte con cruz"),
            iconographicMarkers = listOf("ángel entre nubes tocando trompeta", "figuras emergiendo de tumbas"),
            culturalThemes = listOf("despertar", "juicio", "revelacion", "renovacion")
        ),
        MajorArcanaCard(
            cardId = "the_world",
            canonicalName = "El Mundo",
            number = 21,
            aliases = listOf("The World", "Le Monde", "Il Mondo"),
            coreSymbols = listOf("mandorla u corona de laurel", "figura danzante", "tetramorfos", "velo"),
            iconographicMarkers = listOf("figura central en óvalo vegetal", "cuatro criaturas en las esquinas"),
            culturalThemes = listOf("totalidad", "culminacion", "union", "ciclo")
        )
    )

    /** Nombres en alemán (de), portugués (pt), catalán (ca) y variantes. */
    private val moreAliases: Map<String, List<String>> = mapOf(
        "the_fool" to listOf("Der Narr", "Der Narren", "O Louco", "O Bobo", "El Boig", "Il Folle", "Le Fou"),
        "the_magician" to listOf("Der Magier", "Der Gaukler", "The Magus", "O Mago", "O Mágico", "El Mag", "Il Mago"),
        "the_high_priestess" to listOf("Die Hohepriesterin", "Die Päpstin", "A Sacerdotisa", "A Papisa", "La Papessa", "La Sacerdotessa", "La Grande Prêtresse"),
        "the_empress" to listOf("Die Herrscherin", "Die Kaiserin", "A Imperatriz", "L'Emperadriu"),
        "the_emperor" to listOf("Der Herrscher", "Der Kaiser", "O Imperador", "L'Emperador"),
        "the_hierophant" to listOf("Der Hierophant", "Der Hohepriester", "Der Papst", "O Hierofante", "O Papa", "L'Hiérophante", "Il Gran Sacerdote", "Il Ierofante"),
        "the_lovers" to listOf("Die Liebenden", "Os Enamorados", "Os Amantes", "Els Enamorats", "Els Amants", "Gli Innamorati", "Les Amoureux", "L'Amoureux"),
        "the_chariot" to listOf("Der Wagen", "O Carro", "El Carro"),
        "justice" to listOf("Die Gerechtigkeit", "A Justiça", "La Justícia", "Adjustment"),
        "the_hermit" to listOf("Der Eremit", "Der Einsiedler", "O Eremita", "L'Ermità"),
        "wheel_of_fortune" to listOf("Das Rad des Schicksals", "Das Glücksrad", "Rad des Schicksals", "A Roda da Fortuna", "La Roda de la Fortuna", "La Roue de la Fortune", "Fortune", "La Ruota"),
        "strength" to listOf("Die Kraft", "A Força", "La Força"),
        "the_hanged_man" to listOf("Der Gehängte", "Der Gehenkte", "O Enforcado", "O Pendurado", "El Penjat", "Il Penduto"),
        "death" to listOf("Der Tod", "A Morte", "La Mort"),
        "temperance" to listOf("Die Mäßigkeit", "Die Mässigkeit", "Die Mäßigung", "A Temperança", "La Temprança", "La Tempérance"),
        "the_devil" to listOf("Der Teufel", "O Diabo", "El Diable"),
        "the_tower" to listOf("Der Turm", "A Torre", "La Tour", "La Maison de Dieu", "La Torre"),
        "the_star" to listOf("Der Stern", "A Estrela", "L'Estel", "Les Étoiles"),
        "the_moon" to listOf("Der Mond", "A Lua", "La Lluna"),
        "the_sun" to listOf("Die Sonne", "O Sol", "El Sol"),
        "judgement" to listOf("Das Gericht", "Das Jüngste Gericht", "Das Letzte Gericht", "O Julgamento", "O Juízo Final", "El Judici", "The Aeon", "L'Angelo"),
        "the_world" to listOf("Die Welt", "O Mundo", "El Món", "The Universe", "L'Univers")
    )

    val cards: List<MajorArcanaCard> = baseCards.map { card ->
        card.copy(aliases = (card.aliases + moreAliases[card.cardId].orEmpty()).distinct())
    }

    private val byId: Map<String, MajorArcanaCard> = cards.associateBy { it.cardId }

    fun byId(cardId: String): MajorArcanaCard? = byId[cardId]

    fun byNumber(number: Int): MajorArcanaCard? = cards.firstOrNull { it.number == number }

    val allIds: Set<String> = byId.keys
}
