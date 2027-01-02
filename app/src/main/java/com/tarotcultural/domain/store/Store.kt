package com.tarotcultural.domain.store

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

/** Identificadores de los productos, iguales a los de la consola de Google Play. No se pueden cambiar allí. */
object Products {
    /** ArcanApp completa: pago único, para siempre. */
    const val COMPLETE = "arcanapp_completa"
}

/** Lo que abre la compra. Reconocer cartas y leer su ficha es siempre gratis. */
enum class PremiumFeature(val title: String, val pitch: String) {
    TIMELINE("La línea de tiempo entera", "Cada carta en todos los mazos que la conservan, del siglo XV en adelante."),
    NETWORK("La red", "El mapa de símbolos, mitos y obras que unen las cartas, con la fuente de cada vínculo."),
    READING("La lectura de varias cartas", "Dos o más cartas contadas como un solo relato cultural.")
}

/** Lo último que pasó y conviene decirle a la persona. */
enum class StoreNotice { THANKS, PENDING, FAILED, UNAVAILABLE, NOTHING_TO_RESTORE }

/**
 * Estado de la tienda. Con [selling] apagado no hay compras y todo está abierto:
 * así sale la app mientras el producto no exista en la consola.
 */
data class StoreState(
    val selling: Boolean,
    val complete: Boolean = false,
    /** Pago iniciado y sin confirmar (efectivo, transferencia). Todavía no abre nada. */
    val pending: Boolean = false,
    /** Precio tal como lo da Google Play, en la moneda de la persona. */
    val price: String? = null,
    val notice: StoreNotice? = null
) {
    val unlocked: Boolean get() = !selling || complete

    companion object {
        val OFF = StoreState(selling = false)
    }
}

interface Store {
    val state: StateFlow<StoreState>

    /** Vuelve a preguntar a Google Play por el precio y las compras. */
    fun refresh()

    /** Como [refresh], pero avisa si no hay nada que recuperar. */
    fun restore()
    fun buy(activity: Activity)
    fun clearNotice()
}

/** Una compra, sin los tipos de Google para poder probar las reglas. */
data class PurchaseRecord(val products: List<String>, val purchased: Boolean, val acknowledged: Boolean, val token: String)

/** Qué significa una lista de compras. */
data class Ownership(val complete: Boolean, val pending: Boolean, val toAcknowledge: List<String>) {
    companion object {
        /**
         * Solo cuenta una compra ya pagada. Las pagadas sin confirmar hay que
         * confirmarlas: a los tres días Google las devuelve.
         */
        fun of(purchases: List<PurchaseRecord>): Ownership {
            val mine = purchases.filter { Products.COMPLETE in it.products }
            val complete = mine.any { it.purchased }
            return Ownership(
                complete = complete,
                pending = !complete && mine.isNotEmpty(),
                toAcknowledge = mine.filter { it.purchased && !it.acknowledged }.map { it.token }
            )
        }
    }
}
