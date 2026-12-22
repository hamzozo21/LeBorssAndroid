package com.leborss.app

import android.app.Application
import com.leborss.app.data.AppContainer

class PlayerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
