package com.tarotcultural

import android.app.Application
import com.tarotcultural.di.AppContainer

class TarotApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
