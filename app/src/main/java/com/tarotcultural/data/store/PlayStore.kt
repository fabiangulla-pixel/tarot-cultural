package com.tarotcultural.data.store

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.tarotcultural.domain.store.Ownership
import com.tarotcultural.domain.store.Products
import com.tarotcultural.domain.store.PurchaseRecord
import com.tarotcultural.domain.store.Store
import com.tarotcultural.domain.store.StoreNotice
import com.tarotcultural.domain.store.StoreState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Tienda apagada: no hay compras y todo está abierto. */
object NoStore : Store {
    override val state: StateFlow<StoreState> = MutableStateFlow(StoreState.OFF).asStateFlow()
    override fun refresh() = Unit
    override fun restore() = Unit
    override fun buy(activity: Activity) = Unit
    override fun clearNotice() = Unit
}

/**
 * Compras con Google Play Billing. Google Play es quien sabe qué se compró; en el
 * teléfono solo queda la última respuesta, para que lo comprado abra sin internet.
 * Si Google responde que ya no está (un reembolso), se cierra. Si no responde, se
 * conserva lo que había.
 */
class PlayStore(context: Context) : Store {
    private val prefs = context.getSharedPreferences("tienda", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(StoreState(selling = true, complete = prefs.getBoolean(KEY_COMPLETE, false)))
    override val state = _state.asStateFlow()

    @Volatile private var details: ProductDetails? = null
    @Volatile private var restoring = false

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases -> onPurchase(result, purchases.orEmpty()) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override fun refresh() {
        when (client.connectionState) {
            BillingClient.ConnectionState.CONNECTED -> query()
            BillingClient.ConnectionState.CONNECTING -> Unit
            else -> client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingResponseCode.OK) query() else unavailable("conexión", result)
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    override fun restore() {
        restoring = true
        refresh()
    }

    override fun clearNotice() = _state.update { it.copy(notice = null) }

    override fun buy(activity: Activity) {
        val product = details
        if (product == null) {
            notify(StoreNotice.UNAVAILABLE)
            refresh()
            return
        }
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).apply {
            product.oneTimePurchaseOfferDetails?.offerToken?.let { setOfferToken(it) }
        }.build()
        val result = client.launchBillingFlow(
            activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item)).build()
        )
        if (result.responseCode != BillingResponseCode.OK) onPurchase(result, emptyList())
    }

    private fun query() {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(Products.COMPLETE).setProductType(BillingClient.ProductType.INAPP).build()
        client.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        ) { result, found ->
            val complete = found.productDetailsList.firstOrNull()
            if (result.responseCode == BillingResponseCode.OK && complete != null) {
                details = complete
                _state.update { it.copy(price = complete.oneTimePurchaseOfferDetails?.formattedPrice) }
            } else {
                Log.w(TAG, "sin precio: ${result.responseCode} ${result.debugMessage} ${found.unfetchedProductList}")
            }
        }
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { result, purchases ->
            if (result.responseCode != BillingResponseCode.OK) {
                unavailable("compras", result)
            } else {
                // Respuesta completa de Google: también sirve para cerrar tras un reembolso.
                val own = Ownership.of(purchases.map(::record))
                save(own.complete)
                val empty = restoring && !own.complete && !own.pending
                restoring = false
                _state.update {
                    it.copy(
                        complete = own.complete, pending = own.pending,
                        notice = if (empty) StoreNotice.NOTHING_TO_RESTORE else it.notice
                    )
                }
                own.toAcknowledge.forEach(::acknowledge)
            }
        }
    }

    private fun onPurchase(result: BillingResult, purchases: List<Purchase>) {
        when (result.responseCode) {
            BillingResponseCode.OK -> {
                // Aquí solo llega lo nuevo: puede abrir, pero nunca cerrar.
                val own = Ownership.of(purchases.map(::record))
                if (own.complete) {
                    save(true)
                    _state.update { it.copy(complete = true, pending = false, notice = StoreNotice.THANKS) }
                } else if (own.pending) {
                    _state.update { it.copy(pending = true, notice = StoreNotice.PENDING) }
                }
                own.toAcknowledge.forEach(::acknowledge)
            }
            BillingResponseCode.USER_CANCELED -> Unit
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            BillingResponseCode.SERVICE_DISCONNECTED,
            BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.NETWORK_ERROR,
            BillingResponseCode.BILLING_UNAVAILABLE -> unavailable("compra", result, tell = true)
            else -> {
                Log.w(TAG, "compra: ${result.responseCode} ${result.debugMessage}")
                notify(StoreNotice.FAILED)
            }
        }
    }

    /** Si falla no se pierde: la compra sigue sin confirmar y se reintenta en la próxima consulta. */
    private fun acknowledge(token: String) {
        client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()) { result ->
            if (result.responseCode != BillingResponseCode.OK) Log.w(TAG, "sin confirmar: ${result.responseCode} ${result.debugMessage}")
        }
    }

    /** Solo se avisa si la persona pidió algo; al abrir la app sin internet no hay nada que decirle. */
    private fun unavailable(what: String, result: BillingResult, tell: Boolean = restoring) {
        Log.w(TAG, "$what: ${result.responseCode} ${result.debugMessage}")
        restoring = false
        if (tell) notify(StoreNotice.UNAVAILABLE)
    }

    private fun notify(notice: StoreNotice) = _state.update { it.copy(notice = notice) }

    private fun save(complete: Boolean) = prefs.edit().putBoolean(KEY_COMPLETE, complete).apply()

    private fun record(p: Purchase) = PurchaseRecord(
        products = p.products,
        purchased = p.purchaseState == Purchase.PurchaseState.PURCHASED,
        acknowledged = p.isAcknowledged,
        token = p.purchaseToken
    )

    private companion object {
        const val TAG = "PlayStore"
        const val KEY_COMPLETE = "completa"
    }
}
