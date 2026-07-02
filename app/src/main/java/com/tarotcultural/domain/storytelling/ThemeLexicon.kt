package com.tarotcultural.domain.storytelling

/**
 * Léxico temático controlado: los ejes culturales con los que se etiquetan
 * cartas y segmentos de corpus, y las oposiciones productivas entre ejes.
 *
 * Es la misma taxonomía que usa el segmentador de transcripciones, de modo
 * que corpus, catálogo y narrativa hablan un único vocabulario.
 */
object ThemeLexicon {

    /** etiqueta → palabras disparadoras (plegadas, sin acentos) para detectarla en texto. */
    val triggers: Map<String, List<String>> = mapOf(
        "umbral" to listOf("umbral", "inicio", "comienzo", "partida", "apertura", "camino"),
        "transito" to listOf("transito", "viaje", "peregrin", "errancia", "paso", "marcha"),
        "juego" to listOf("juego", "juglar", "bufon", "azar", "naipe", "truco"),
        "artificio" to listOf("artificio", "ilusion", "prestidigita", "engano", "destreza"),
        "voluntad" to listOf("voluntad", "dominio", "control", "determinacion"),
        "saber_oculto" to listOf("secreto", "oculto", "esoteric", "hermetic", "misterio", "velo"),
        "ley" to listOf("ley", "norma", "canon", "doctrina", "dogma", "institucion"),
        "orden" to listOf("orden", "jerarquia", "estructura", "arquitectura", "imperio"),
        "poder" to listOf("poder", "trono", "corona", "autoridad", "soberano"),
        "soberania" to listOf("soberania", "imperio", "reina", "emperatriz", "gobierno"),
        "fecundidad" to listOf("fecundidad", "fertilidad", "abundancia", "cosecha", "madre"),
        "tradicion" to listOf("tradicion", "iglesia", "rito", "liturgia", "transmision"),
        "mediacion" to listOf("mediacion", "intercesion", "puente", "interprete"),
        "deseo" to listOf("deseo", "eros", "amor", "pasion", "atraccion", "tentacion"),
        "eleccion" to listOf("eleccion", "encrucijada", "decision", "bifurcacion", "dilema"),
        "union" to listOf("union", "alianza", "matrimonio", "pareja", "conjuncion"),
        "triunfo" to listOf("triunfo", "victoria", "desfile", "procesion", "gloria"),
        "medida" to listOf("medida", "equilibrio", "balanza", "proporcion", "moderacion", "templanza"),
        "juicio" to listOf("juicio", "tribunal", "sentencia", "veredicto", "pesaje"),
        "tiempo" to listOf("tiempo", "vejez", "reloj", "cronos", "saturno", "duracion", "espera"),
        "retiro" to listOf("retiro", "ermitano", "soledad", "claustro", "desierto", "contemplacion"),
        "ciclo" to listOf("ciclo", "rueda", "retorno", "giro", "estacion", "rotacion"),
        "fortuna" to listOf("fortuna", "suerte", "azar", "destino", "providencia"),
        "sacrificio" to listOf("sacrificio", "ofrenda", "entrega", "renuncia", "martirio"),
        "suspension" to listOf("suspension", "pausa", "detencion", "colgado", "inversion"),
        "margen_social" to listOf("margen", "excluido", "traidor", "hereje", "loco", "vagabundo", "infamia"),
        "muerte" to listOf("muerte", "esqueleto", "guadana", "macabra", "peste", "cadaver"),
        "transformacion" to listOf("transformacion", "metamorfosis", "renacer", "mutacion", "cambio"),
        "mezcla" to listOf("mezcla", "trasvase", "alquimia", "destilacion", "fusion", "disolucion"),
        "sombra" to listOf("sombra", "demonio", "diablo", "infierno", "tiniebla", "monstruo"),
        "atadura" to listOf("atadura", "cadena", "esclavitud", "servidumbre", "adiccion", "yugo"),
        "caida" to listOf("caida", "derrumbe", "ruina", "colapso", "babel", "fulminada", "rayo"),
        "fractura" to listOf("fractura", "ruptura", "quiebre", "grieta", "catastrofe"),
        "renovacion" to listOf("renovacion", "regeneracion", "brote", "aurora", "restauracion"),
        "esperanza" to listOf("esperanza", "promesa", "estrella", "consuelo", "porvenir"),
        "revelacion" to listOf("revelacion", "vision", "iluminacion", "apocalipsis", "desvelamiento"),
        "noche" to listOf("noche", "luna", "nocturno", "penumbra", "sueno"),
        "incertidumbre" to listOf("incertidumbre", "duda", "confusion", "espejismo", "extravio"),
        "luz" to listOf("luz", "sol", "solar", "claridad", "mediodia", "resplandor"),
        "plenitud" to listOf("plenitud", "dicha", "felicidad", "armonia", "infancia"),
        "despertar" to listOf("despertar", "resurreccion", "llamada", "trompeta", "alzarse"),
        "totalidad" to listOf("totalidad", "cosmos", "anima mundi", "esfera", "completud"),
        "culminacion" to listOf("culminacion", "cierre", "consumacion", "corona final", "danza")
    )

    /**
     * Oposiciones productivas: pares cuya tensión genera relato.
     * Se consultan en ambas direcciones.
     */
    val oppositions: Set<Pair<String, String>> = setOf(
        "orden" to "caida",
        "orden" to "umbral",
        "orden" to "juego",
        "ley" to "deseo",
        "ley" to "margen_social",
        "luz" to "noche",
        "luz" to "sombra",
        "plenitud" to "incertidumbre",
        "muerte" to "renovacion",
        "muerte" to "plenitud",
        "sombra" to "esperanza",
        "atadura" to "transito",
        "atadura" to "umbral",
        "caida" to "renovacion",
        "caida" to "esperanza",
        "fortuna" to "medida",
        "fortuna" to "voluntad",
        "suspension" to "triunfo",
        "retiro" to "triunfo",
        "tiempo" to "despertar",
        "saber_oculto" to "revelacion",
        "fractura" to "totalidad",
        "sacrificio" to "poder"
    )

    /** Frase legible por eje, para títulos y temas conectivos. */
    val readableNames: Map<String, String> = mapOf(
        "umbral" to "el umbral", "transito" to "el tránsito", "juego" to "el juego",
        "artificio" to "el artificio", "voluntad" to "la voluntad",
        "saber_oculto" to "el saber oculto", "ley" to "la ley", "orden" to "el orden",
        "poder" to "el poder", "soberania" to "la soberanía", "fecundidad" to "la fecundidad",
        "tradicion" to "la tradición", "mediacion" to "la mediación", "deseo" to "el deseo",
        "eleccion" to "la elección", "union" to "la unión", "triunfo" to "el triunfo",
        "medida" to "la medida", "juicio" to "el juicio", "tiempo" to "el tiempo",
        "retiro" to "el retiro", "ciclo" to "el ciclo", "fortuna" to "la fortuna",
        "sacrificio" to "el sacrificio", "suspension" to "la suspensión",
        "margen_social" to "el margen social", "muerte" to "la muerte",
        "transformacion" to "la transformación", "mezcla" to "la mezcla",
        "sombra" to "la sombra", "atadura" to "la atadura", "caida" to "la caída",
        "fractura" to "la fractura", "renovacion" to "la renovación",
        "esperanza" to "la esperanza", "revelacion" to "la revelación",
        "noche" to "la noche", "incertidumbre" to "la incertidumbre", "luz" to "la luz",
        "plenitud" to "la plenitud", "despertar" to "el despertar",
        "totalidad" to "la totalidad", "culminacion" to "la culminación"
    )

    fun readable(theme: String): String = readableNames[theme] ?: theme.replace('_', ' ')

    fun areOpposed(a: String, b: String): Boolean =
        (a to b) in oppositions || (b to a) in oppositions
}
