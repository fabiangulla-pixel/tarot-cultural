package com.tarotcultural.domain.store

import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.store.noticeText
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreTest {
    private fun purchase(purchased: Boolean = true, acknowledged: Boolean = true, product: String = Products.COMPLETE) =
        PurchaseRecord(listOf(product), purchased, acknowledged, "t-$purchased-$acknowledged")

    @Test
    fun `sin ventas todo esta abierto y con ventas solo si se compro`() {
        assertTrue(StoreState.OFF.unlocked)
        assertFalse(StoreState(selling = true).unlocked)
        assertTrue(StoreState(selling = true, complete = true).unlocked)
    }

    @Test
    fun `un pago pendiente no abre nada ni se confirma`() {
        val own = Ownership.of(listOf(purchase(purchased = false, acknowledged = false)))
        assertEquals(Ownership(complete = false, pending = true, toAcknowledge = emptyList()), own)
        assertFalse(StoreState(selling = true, pending = own.pending).unlocked)
    }

    @Test
    fun `una compra pagada abre y se confirma una sola vez`() {
        assertEquals(listOf("t-true-false"), Ownership.of(listOf(purchase(acknowledged = false))).toAcknowledge)
        val done = Ownership.of(listOf(purchase()))
        assertTrue(done.complete)
        assertTrue(done.toAcknowledge.isEmpty())
    }

    @Test
    fun `sin compras o con otro producto queda cerrado`() {
        assertFalse(Ownership.of(emptyList()).complete)
        val other = Ownership.of(listOf(purchase(product = "otro")))
        assertFalse(other.complete || other.pending)
    }

    @Test
    fun `la muestra abre la primera, la preferida y la ultima epoca`() {
        assertEquals(setOf(0, 4, 11), TimelineSample.openStops("the_fool", 12, 4))
        assertEquals((0 until 12).toSet(), TimelineSample.openStops(TimelineSample.OPEN_CARD, 12, 4))
        assertEquals(setOf(0), TimelineSample.openStops("the_fool", 1, -1))
        assertTrue(TimelineSample.openStops("the_fool", 0, -1).isEmpty())
    }

    @Test
    fun `al deslizar se saltan las epocas cerradas`() {
        val open = setOf(0, 4, 11)
        assertEquals(4, TimelineSample.next(0, 1, 12) { it in open })
        assertEquals(4, TimelineSample.next(11, -1, 12) { it in open })
        assertNull(TimelineSample.next(11, 1, 12) { it in open })
    }

    @Test
    fun `la carta de muestra existe`() = assertNotNull(TarotCatalog.byId(TimelineSample.OPEN_CARD))

    @Test
    fun `cada aviso tiene su texto`() {
        StoreNotice.entries.forEach { assertNotNull(noticeText(StoreState(selling = true, notice = it))) }
        assertNull(noticeText(StoreState(selling = true)))
    }

    @Test
    fun `los textos legales no niegan que pueda haber compras`() {
        listOf("condiciones", "privacidad").forEach { name ->
            val text = File("src/main/assets/legal/$name.md").readText()
            listOf("no tiene compras", "no ofrece compras").forEach { assertFalse("$name: $it", it in text) }
        }
    }
}
