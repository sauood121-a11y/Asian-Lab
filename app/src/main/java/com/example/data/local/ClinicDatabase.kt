package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.data.model.Patient
import com.example.data.model.Appointment
import com.example.data.model.Medicine
import com.example.data.model.BillingRecord

@Database(
    entities = [
        Patient::class,
        Appointment::class,
        Medicine::class,
        BillingRecord::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ClinicDatabase : RoomDatabase() {
    abstract fun clinicDao(): ClinicDao
}
