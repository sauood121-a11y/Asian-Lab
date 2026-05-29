package com.example.data.local

import androidx.room.*
import com.example.data.model.Patient
import com.example.data.model.Appointment
import com.example.data.model.Medicine
import com.example.data.model.BillingRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface ClinicDao {

    // --- Patients ---
    @Query("SELECT * FROM patients ORDER BY id DESC")
    fun getAllPatients(): Flow<List<Patient>>

    @Query("SELECT * FROM patients WHERE fullName LIKE :query OR patientIdStr LIKE :query OR nic LIKE :query")
    fun searchPatients(query: String): Flow<List<Patient>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatient(patient: Patient): Long

    @Update
    suspend fun updatePatient(patient: Patient)

    @Query("DELETE FROM patients WHERE id = :id")
    suspend fun deletePatientById(id: Int)

    @Query("SELECT COUNT(*) FROM patients")
    fun getPatientsCountStream(): Flow<Int>


    // --- Appointments ---
    @Query("SELECT * FROM appointments ORDER BY dateTimeMillis ASC")
    fun getAllAppointments(): Flow<List<Appointment>>

    @Query("SELECT * FROM appointments WHERE dateTimeMillis BETWEEN :startOfDay AND :endOfDay AND status != 'Cancelled'")
    fun getAppointmentsForDay(startOfDay: Long, endOfDay: Long): Flow<List<Appointment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: Appointment): Long

    @Update
    suspend fun updateAppointment(appointment: Appointment)

    @Query("SELECT MAX(queueNumber) FROM appointments WHERE dateTimeMillis BETWEEN :startOfDay AND :endOfDay")
    suspend fun getMaxQueueNumberForDay(startOfDay: Long, endOfDay: Long): Int?


    // --- Medicines ---
    @Query("SELECT * FROM medicines ORDER BY name ASC")
    fun getAllMedicines(): Flow<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE name LIKE :query")
    fun searchMedicines(query: String): Flow<List<Medicine>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: Medicine): Long

    @Update
    suspend fun updateMedicine(medicine: Medicine)

    @Query("UPDATE medicines SET quantity = quantity - :amount WHERE id = :id")
    suspend fun reduceMedicineStock(id: Int, amount: Int)

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun getMedicineById(id: Int): Medicine?


    // --- Billing ---
    @Query("SELECT * FROM billing_records ORDER BY timestamp DESC")
    fun getAllBillingRecords(): Flow<List<BillingRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillingRecord(billingRecord: BillingRecord): Long
}
