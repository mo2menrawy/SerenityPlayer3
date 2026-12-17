package com.serenity.player

import android.app.Application
import com.serenity.player.data.SerenityDatabase
import com.serenity.player.data.MediaRepository

class SerenityApplication : Application() {
    lateinit var repository: MediaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = MediaRepository(
            context = this,
            dao = SerenityDatabase.getInstance(this).mediaDao()
        )
    }
}
