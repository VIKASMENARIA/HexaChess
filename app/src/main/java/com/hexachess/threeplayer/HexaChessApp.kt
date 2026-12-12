package com.hexachess.threeplayer

import android.app.Application

/**
 * Application class for HexaChess 3P.
 * Initializes app-level singletons, dependency setup, and global state.
 */
class HexaChessApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: HexaChessApp
            private set
    }
}
