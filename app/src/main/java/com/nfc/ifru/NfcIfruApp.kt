package com.nfc.ifru

import android.app.Application

class NfcIfruApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(CrashHandler(this, previous))
    }
}
