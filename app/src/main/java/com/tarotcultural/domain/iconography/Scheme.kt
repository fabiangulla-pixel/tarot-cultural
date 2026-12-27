package com.tarotcultural.domain.iconography

/**
 * Lámina esquemática: la clave iconográfica de una carta cuyo dibujo no se
 * puede mostrar. Dice qué elementos trae la escena y en qué zona de la carta;
 * la app los dibuja con trazos propios, sin copiar la composición original.
 */
data class CardScheme(
    val note: String,
    val elements: List<SchemeElement>,
    /** Numeral propio del mazo cuando difiere del canónico (en el Rider-Waite, la Fuerza es VIII). */
    val numeral: String? = null
)

data class SchemeElement(val glyph: Glyph, val label: String, val zone: Zone)

/** Las nueve zonas de la carta, como en una rosa de los vientos. */
enum class Zone(val col: Int, val row: Int) {
    NW(0, 0), N(1, 0), NE(2, 0),
    W(0, 1), C(1, 1), E(2, 1),
    SW(0, 2), S(1, 2), SE(2, 2)
}

/** Pictogramas de la clave. Varios motivos comparten uno; la etiqueta precisa. */
enum class Glyph {
    SUN, MOON, STAR, STARS, CLOUD, LIGHTNING, DROPS,
    MOUNTAIN, CLIFF, WATER, PATH, TREE, FLOWER, WHEAT, FRUIT,
    TOWER, PILLAR, CITY, WALL, THRONE, TABLE, COFFIN,
    FIGURE, SEATED, ANGEL, SKELETON, HANGED, FALLING, HALO,
    BEAST, BIRD, SERPENT, SPHINX, CRAYFISH, HORNS,
    WAND, CUP, SWORD, PENTACLE, CROWN, ORB, ANKH, CROSS, KEYS,
    SCALES, LANTERN, BANNER, TRUMPET, SCROLL, VEIL, CHAIN, FLAME,
    WHEEL, WREATH, INFINITY, VENUS, TRIANGLE, PENTAGRAM, BUNDLE,
    HAND, BOAT, RAINBOW, BED, HEART, FISH, BUTTERFLY
}
