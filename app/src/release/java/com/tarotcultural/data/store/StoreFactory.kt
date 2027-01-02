package com.tarotcultural.data.store

import android.content.Context
import com.tarotcultural.BuildConfig
import com.tarotcultural.domain.store.Store

/** En la versión de lanzamiento solo hay dos opciones: Google Play o sin compras. */
fun createStore(context: Context): Store = if (BuildConfig.VENTAS == "si") PlayStore(context) else NoStore
