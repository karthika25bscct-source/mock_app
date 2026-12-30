package com.tyretrack.app

import android.app.Application
import com.tyretrack.app.data.TyreTrackDatabase
import com.tyretrack.app.data.TyreTrackRepository

class TyreTrackApplication : Application() {
    lateinit var repository: TyreTrackRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = TyreTrackRepository(TyreTrackDatabase.create(this))
    }
}
