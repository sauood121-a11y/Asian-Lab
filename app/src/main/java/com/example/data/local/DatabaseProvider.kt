package com.example.data.local

import android.content.Context
import androidx.room.Room

object DatabaseProvider {
    private var database: ClinicDatabase? = null

    fun getDatabase(context: Context): ClinicDatabase {
        return database ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                ClinicDatabase::class.java,
                "clinic_database"
            )
            .fallbackToDestructiveMigration()
            .build()
            database = instance
            instance
        }
    }
}
