package com.example.pulsesense

import android.app.Application

/** Application giữ [AppContainer] sống suốt vòng đời process. */
class PulseSenseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
