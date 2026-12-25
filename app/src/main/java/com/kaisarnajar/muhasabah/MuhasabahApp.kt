package com.kaisarnajar.muhasabah

import android.app.Application
import kotlinx.coroutines.launch

class MuhasabahApp : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.scope.launch { container.start() }
    }
}
