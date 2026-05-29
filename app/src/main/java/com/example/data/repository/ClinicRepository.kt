package com.example.data.repository

import com.example.data.local.ClinicDao
import com.example.data.model.Patient
import com.example.data.model.Appointment
import com.example.data.model.Medicine
import com.example.data.model.BillingRecord
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class ClinicRepository(private val clinicDao: ClinicDao) {

    // --- Patient ---
    val allPatients: Flow<List<Patient>> = clinicDao.getAllPatients()

    fun searchPatients(query: String): Flow<List<Patient>> {
        return if (query.isBlank()) {
            clinicDao.getAllPatients()
        } else {
            clinicDao.searchPatients("%$query%")
        }
    }

    suspend fun insertPatient(patient: Patient): Long {
        return clinicDao.insertPatient(patient)
    }

    suspend fun updatePatient(patient: Patient) {
        clinicDao.updatePatient(patient)
    }

    suspend fun deletePatientById(id: Int) {
        clinicDao.deletePatientById(id)
    }

    fun getPatientsCountStream(): Flow<Int> = clinicDao.getPatientsCountStream()


    // --- Appointments ---
    val allAppointments: Flow<List<Appointment>> = clinicDao.getAllAppointments()

    // Books an appointment, automatically computing the next queue number for that specific date
    suspend fun bookAppointment(appointment: Appointment): Int {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = appointment.dateTimeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endOfDay = calendar.timeInMillis

        val currentMaxQueue = clinicDao.getMaxQueueNumberForDay(startOfDay, endOfDay) ?: 0
        val nextQueueNumber = currentMaxQueue + 1

        val finalAppointment = appointment.copy(queueNumber = nextQueueNumber)
        clinicDao.insertAppointment(finalAppointment)
        return nextQueueNumber
    }

    suspend fun updateAppointment(appointment: Appointment) {
        clinicDao.updateAppointment(appointment)
    }


    // --- Medicines ---
    val allMedicines: Flow<List<Medicine>> = clinicDao.getAllMedicines()

    fun searchMedicines(query: String): Flow<List<Medicine>> {
        return if (query.isBlank()) {
            clinicDao.getAllMedicines()
        } else {
            clinicDao.searchMedicines("%$query%")
        }
    }

    suspend fun insertMedicine(medicine: Medicine): Long {
        return clinicDao.insertMedicine(medicine)
    }

    suspend fun updateMedicine(medicine: Medicine) {
        clinicDao.updateMedicine(medicine)
    }


    // --- Billing ---
    val allBillingRecords: Flow<List<BillingRecord>> = clinicDao.getAllBillingRecords()

    suspend fun insertBillingRecord(billingRecord: BillingRecord): Long {
        return clinicDao.insertBillingRecord(billingRecord)
    }

    // Inserts a billing record and automatically reduces the pharmacy medicine stock
    suspend fun checkoutAndPrescribe(
        billingRecord: BillingRecord,
        medicinesToReduce: List<Pair<Int, Int>> // Pair of (MedicinePrimaryKeyId, QuantityUsed)
    ): Long {
        val billId = clinicDao.insertBillingRecord(billingRecord)
        for (item in medicinesToReduce) {
            clinicDao.reduceMedicineStock(item.first, item.second)
        }
        return billId
    }
}
