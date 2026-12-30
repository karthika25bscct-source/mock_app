package com.tyretrack.app

import android.app.Application
import com.tyretrack.app.data.TyreTrackDatabase
import com.tyretrack.app.repositories.RoomTyreTrackRepository
import com.tyretrack.app.repositories.TyreTrackRepository
import com.tyretrack.app.services.SupabaseService

class TyreTrackApplication : Application() {
    lateinit var repository: TyreTrackRepository
        private set
    lateinit var supabaseService: SupabaseService
        private set

    override fun onCreate() {
        super.onCreate()
        repository = RoomTyreTrackRepository(TyreTrackDatabase.create(this))
        supabaseService = SupabaseService()
    }
}
