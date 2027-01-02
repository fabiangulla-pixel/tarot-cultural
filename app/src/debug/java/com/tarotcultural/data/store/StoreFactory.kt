package com.tarotcultural.data.store

import android.app.Activity
import android.content.Context
import com.tarotcultural.BuildConfig
import com.tarotcultural.domain.store.Store
import com.tarotcultural.domain.store.StoreNotice
import com.tarotcultural.domain.store.StoreState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

fun createStore(context: Context): Store = when (BuildConfig.VENTAS) {
    "si" -> PlayStore(context)
    "prueba" -> SimulatedStore()
    else -> NoStore
}

/** Tienda de mentira para ver las pantallas sin Google Play. No cobra y se olvida al cerrar la app. */
private class SimulatedStore : Store {
    private val _state = MutableStateFlow(StoreState(selling = true, price = "US$ 9,99 (simulado)"))
    override val state = _state.asStateFlow()
    override fun refresh() = Unit
    override fun restore() = _state.update { it.copy(notice = if (it.complete) null else StoreNotice.NOTHING_TO_RESTORE) }
    override fun buy(activity: Activity) = _state.update { it.copy(complete = true, notice = StoreNotice.THANKS) }
    override fun clearNotice() = _state.update { it.copy(notice = null) }
}
