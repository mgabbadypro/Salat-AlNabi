package com.salat.nabi

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class SalatApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(Prefs.theme(this))
    }
}
