package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "patients")
data class Patient(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val patientIdStr: String, // e.g., "PAT-1001"
    val fullName: String,
    val nic: String,
    val phoneNumber: String,
    val age: Int,
    val bloodGroup: String,
    val address: String,
    val medicalNotes: String
)

@Entity(tableName = "appointments")
data class Appointment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val patientIdStr: String,
    val patientName: String,
    val doctorName: String,
    val dateTimeMillis: Long, // Date and Time
    val queueNumber: Int,
    val status: String = "Pending" // "Pending", "Completed", "Cancelled"
)

@Entity(tableName = "medicines")
data class Medicine(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val quantity: Int,
    val description: String,
    val expireDate: String, // YYYY-MM-DD format or similar
    val lowStockThreshold: Int = 10
) {
    val isLowStock: Boolean
        get() = quantity <= lowStockThreshold
}

@Entity(tableName = "billing_records")
data class BillingRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val patientIdStr: String,
    val patientName: String,
    val channelFee: Double,
    val medicineCharges: Double,
    val totalAmount: Double,
    val medicinesIssuedJson: String, // Stringified list of medicines with quantities
    val timestamp: Long = System.currentTimeMillis(),
    val discount: Double = 0.0
)
