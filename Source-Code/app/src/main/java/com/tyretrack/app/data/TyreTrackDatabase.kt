package com.tyretrack.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Vehicle::class, Tyre::class, Maintenance::class],
    version = 1,
    exportSchema = false
)
abstract class TyreTrackDatabase : RoomDatabase() {
    abstract fun dao(): TyreTrackDao

    companion object {
        fun create(context: Context): TyreTrackDatabase =
            Room.databaseBuilder(context, TyreTrackDatabase::class.java, "tyretrack.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
