package com.tela.app

import android.app.Application
import com.tela.app.di.initKoin

class TelaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
    }
}
