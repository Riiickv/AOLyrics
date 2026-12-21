package com.riiick.aolyrics

import android.app.Application
import com.riiick.aolyrics.core.Near
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store
import com.riiick.aolyrics.ui.Flex

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.open(this)
        com.riiick.aolyrics.core.Tempo.open(this)
        Flex.open(this)
        Player.open(this)
        Near.open(this)
    }
}
