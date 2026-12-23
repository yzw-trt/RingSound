package com.ringsound.app

import android.app.Application
import com.ringsound.app.data.AppStore
import com.ringsound.app.lx.LxRuntime
import com.ringsound.app.player.PlayerConnection

class RingSoundApp : Application() {
    lateinit var store: AppStore
        private set
    lateinit var lxRuntime: LxRuntime
        private set
    lateinit var player: PlayerConnection
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = AppStore(this)
        lxRuntime = LxRuntime(this)
        player = PlayerConnection(this)
    }

    companion object {
        lateinit var instance: RingSoundApp
            private set
    }
}
