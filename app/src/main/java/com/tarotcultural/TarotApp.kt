package com.tarotcultural

import android.app.Application
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraXConfig
import com.tarotcultural.di.AppContainer

class TarotApp : Application(), CameraXConfig.Provider {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /**
     * La app solo usa la cámara trasera. Limitar CameraX a ella evita que falle
     * al iniciar en equipos sin cámara frontal (tablets, emuladores), donde su
     * validación exige encontrar ambas.
     */
    override fun getCameraXConfig(): CameraXConfig =
        CameraXConfig.Builder.fromConfig(Camera2Config.defaultConfig())
            .setAvailableCamerasLimiter(CameraSelector.DEFAULT_BACK_CAMERA)
            .build()
}
