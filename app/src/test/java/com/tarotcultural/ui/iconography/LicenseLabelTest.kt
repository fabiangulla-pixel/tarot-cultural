package com.tarotcultural.ui.iconography

import org.junit.Assert.assertEquals
import org.junit.Test

class LicenseLabelTest {
    @Test
    fun elDominioPublicoSeDiceEnEspanol() {
        assertEquals("Dominio público", licenseLabel("Public domain"))
        assertEquals("Dominio público", licenseLabel(" public DOMAIN "))
    }

    @Test
    fun lasLicenciasCreativeCommonsQuedanIgual() {
        assertEquals("CC BY-SA 4.0", licenseLabel("CC BY-SA 4.0"))
    }
}
