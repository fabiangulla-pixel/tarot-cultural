package com.tarotcultural.ui.carddetail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReferenceTest {
    @Test
    fun separaCitaYEnlace() {
        val (cita, url) = splitReference(
            "A. E. Waite, The Pictorial Key to the Tarot (1910) <https://www.gutenberg.org/ebooks/43548>"
        )
        assertEquals("A. E. Waite, The Pictorial Key to the Tarot (1910)", cita)
        assertEquals("https://www.gutenberg.org/ebooks/43548", url)
        assertEquals("gutenberg.org", hostOf(url!!))
    }

    @Test
    fun libroSinEnlaceQuedaEntero() {
        val (cita, url) = splitReference("Michael Dummett, The Game of Tarot (1980)")
        assertEquals("Michael Dummett, The Game of Tarot (1980)", cita)
        assertNull(url)
    }

    @Test
    fun soloAceptaHttps() {
        assertNull(splitReference("Algo <http://inseguro.example>").second)
    }
}
