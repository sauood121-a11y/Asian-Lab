package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Appointment
import com.example.data.model.BillingRecord
import com.example.data.model.Medicine
import com.example.data.model.Patient
import com.example.data.repository.ClinicRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

sealed class Screen {
    object Dashboard : Screen()
    object Patients : Screen()
    object Appointments : Screen()
    object Inventory : Screen()
    object Billing : Screen()
}

class ClinicViewModel(private val repository: ClinicRepository) : ViewModel() {

    // Sound Effects User Preferences State
    private val _isSoundEnabled = MutableStateFlow(true)
    val isSoundEnabled: StateFlow<Boolean> = _isSoundEnabled.asStateFlow()

    fun toggleSound() {
        _isSoundEnabled.value = !_isSoundEnabled.value
    }

    // Authentication State
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Current Screen Navigation State
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Dashboard)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Search filters
    private val _patientSearchQuery = MutableStateFlow("")
    val patientSearchQuery: StateFlow<String> = _patientSearchQuery.asStateFlow()

    private val _medicineSearchQuery = MutableStateFlow("")
    val medicineSearchQuery: StateFlow<String> = _medicineSearchQuery.asStateFlow()

    // Patients flow
    val patients: StateFlow<List<Patient>> = _patientSearchQuery
        .flatMapLatest { query -> repository.searchPatients(query) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Appointments flow
    val appointments: StateFlow<List<Appointment>> = repository.allAppointments
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Medicines flow
    val medicines: StateFlow<List<Medicine>> = _medicineSearchQuery
        .flatMapLatest { query -> repository.searchMedicines(query) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Billing records flow
    val billingRecords: StateFlow<List<BillingRecord>> = repository.allBillingRecords
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // --- Dynamic Statistics Streams for Dashboard ---
    val totalPatientsCount: StateFlow<Int> = patients
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val activeMedicinesCount: StateFlow<Int> = medicines
        .map { list -> list.count { it.quantity > 0 } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val upcomingAppointmentsCount: StateFlow<Int> = appointments
        .map { list -> list.count { it.status == "Pending" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val dailyIncomeAmount: StateFlow<Double> = billingRecords
        .map { records ->
            val todayStart = getStartOfToday().timeInMillis
            records.filter { it.timestamp >= todayStart }.sumOf { it.totalAmount }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0.0)

    // Pharmacy Alerts Stream (Medicines near/below safe thresholds)
    val lowStockMedicines: StateFlow<List<Medicine>> = medicines
        .map { list -> list.filter { it.isLowStock } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        // Pre-populate with realistic clinical sample data if database is empty on launch
        viewModelScope.launch {
            repository.allPatients.first().let { currentPatients ->
                if (currentPatients.isEmpty()) {
                    seedSampleClinicalData()
                }
            }
        }
    }

    fun login(username: String, password: String): Boolean {
        if (username.isBlank() || password.isBlank()) {
            _authError.value = "Username and password cannot be empty"
            return false
        }
        // Easy-to-use credential validation with fallback for demo/testing
        if (username.lowercase() == "admin" && password == "admin123") {
            _isLoggedIn.value = true
            _authError.value = null
            return true
        } else {
            _authError.value = "Invalid username or password. (Hint: admin / admin123)"
            return false
        }
    }

    fun logout() {
        _isLoggedIn.value = false
        _currentScreen.value = Screen.Dashboard
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun setPatientSearchQuery(query: String) {
        _patientSearchQuery.value = query
    }

    fun setMedicineSearchQuery(query: String) {
        _medicineSearchQuery.value = query
    }

    // --- Patient Actions ---
    fun addPatient(
        fullName: String,
        nic: String,
        phoneNumber: String,
        age: Int,
        bloodGroup: String,
        address: String,
        medicalNotes: String
    ) {
        viewModelScope.launch {
            // Generate next readable Clinical Patient ID
            val currentCount = repository.allPatients.first().size
            val patientIdStr = "PAT-${1000 + currentCount + 1}"
            val newPatient = Patient(
                patientIdStr = patientIdStr,
                fullName = fullName,
                nic = nic,
                phoneNumber = phoneNumber,
                age = age,
                bloodGroup = bloodGroup,
                address = address,
                medicalNotes = medicalNotes
            )
            repository.insertPatient(newPatient)
        }
    }

    fun updatePatient(patient: Patient) {
        viewModelScope.launch {
            repository.updatePatient(patient)
        }
    }

    fun deletePatient(id: Int) {
        viewModelScope.launch {
            repository.deletePatientById(id)
        }
    }

    // --- Appointment Actions ---
    fun bookAppointment(
        patientIdStr: String,
        patientName: String,
        doctorName: String,
        dateTimeMillis: Long
    ) {
        viewModelScope.launch {
            val appointment = Appointment(
                patientIdStr = patientIdStr,
                patientName = patientName,
                doctorName = doctorName,
                dateTimeMillis = dateTimeMillis,
                queueNumber = 0 // Auto-allocated in repository
            )
            repository.bookAppointment(appointment)
        }
    }

    fun updateAppointmentStatus(appointment: Appointment, newStatus: String) {
        viewModelScope.launch {
            val updated = appointment.copy(status = newStatus)
            repository.updateAppointment(updated)
        }
    }

    // --- Pharmacy Inventory Actions ---
    fun addMedicine(
        name: String,
        quantity: Int,
        description: String,
        expireDate: String,
        lowStockThreshold: Int
    ) {
        viewModelScope.launch {
            val medicine = Medicine(
                name = name,
                quantity = quantity,
                description = description,
                expireDate = expireDate,
                lowStockThreshold = lowStockThreshold
            )
            repository.insertMedicine(medicine)
        }
    }

    fun updateMedicine(medicine: Medicine) {
        viewModelScope.launch {
            repository.updateMedicine(medicine)
        }
    }

    // --- Billing and Checkout Flow ---
    // Creates invoice & automatically decrements pharmacy stock on completion!
    fun finalizeInvoice(
        patientIdStr: String,
        patientName: String,
        channelFee: Double,
        medicineCharges: Double,
        discount: Double,
        totalAmount: Double,
        medicinesIssued: List<Pair<Medicine, Int>> // Pairs of Medicine and quantity dispensed
    ) {
        viewModelScope.launch {
            // Build text listing for record summary
            val issuedListString = medicinesIssued.joinToString(", ") { "${it.second}x ${it.first.name}" }
            
            val billingRecord = BillingRecord(
                patientIdStr = patientIdStr,
                patientName = patientName,
                channelFee = channelFee,
                medicineCharges = medicineCharges,
                discount = discount,
                totalAmount = totalAmount,
                medicinesIssuedJson = issuedListString
            )

            val reductionMap = medicinesIssued.map { Pair(it.first.id, it.second) }
            repository.checkoutAndPrescribe(billingRecord, reductionMap)
        }
    }

    private fun getStartOfToday(): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    // --- High Fidelity Seed Data Generator ---
    private suspend fun seedSampleClinicalData() {
        // 1. Seed Patients
        val p1 = Patient(
            patientIdStr = "PAT-1001",
            fullName = "John Doe",
            nic = "198103442345",
            phoneNumber = "+94 77 123 4567",
            age = 45,
            bloodGroup = "A+",
            address = "No. 12, Main Street, Colombo 03",
            medicalNotes = "Diagnosed with Type-II hypertension. Responds well to Losartan. Scheduled for monthly cardiovascular monitoring."
        )
        val p2 = Patient(
            patientIdStr = "PAT-1002",
            fullName = "Sarah Connor",
            nic = "199402431221",
            phoneNumber = "+94 77 765 4321",
            age = 32,
            bloodGroup = "O-",
            address = "No. 44, Cyber Road, Kandy",
            medicalNotes = "Routine review. Pre-natal nutrition counseling program. No historical comorbidities."
        )
        val p3 = Patient(
            patientIdStr = "PAT-1003",
            fullName = "Bruce Wayne",
            nic = "198601229871",
            phoneNumber = "+94 11 234 5678",
            age = 40,
            bloodGroup = "AB+",
            address = "Wayne Manor, Gotham District, Sri Jayawardenepura",
            medicalNotes = "Multiple deep muscle scars. Post-traumatic left knee meniscus repair review. Avoid high-impact loading sports."
        )
        val p4 = Patient(
            patientIdStr = "PAT-1004",
            fullName = "Alice Vance",
            nic = "199723049103",
            phoneNumber = "+94 71 349 1039",
            age = 29,
            bloodGroup = "B+",
            address = "Sector C Dormitories, Black Mesa Complex",
            medicalNotes = "Asthmatic patient. Daily exposure to laboratory chemicals closely monitored. Uses Albuterol as emergency bronchodilator."
        )

        repository.insertPatient(p1)
        repository.insertPatient(p2)
        repository.insertPatient(p3)
        repository.insertPatient(p4)

        // 2. Seed Pharmacy Medicines
        val m1 = Medicine(
            name = "Paracetamol 500mg",
            quantity = 420,
            description = "Safe and dynamic analgesic and antipyretic agent used for rapid pain management and fever reduction.",
            expireDate = "2028-10-14",
            lowStockThreshold = 50
        )
        val m2 = Medicine(
            name = "Amoxicillin 500mg",
            quantity = 150,
            description = "Broad-spectrum beta-lactam penicillin class oral antibiotic used for systemic bacterial infection elimination.",
            expireDate = "2027-08-20",
            lowStockThreshold = 30
        )
        val m3 = Medicine(
            name = "Losartan 50mg",
            quantity = 12, // LOW STOCK TRIGGER (threshold 30)
            description = "Angiotensin-II receptor blocker (ARB) medicine utilized to treat cardiovascular hypertension.",
            expireDate = "2026-11-05",
            lowStockThreshold = 30
        )
        val m4 = Medicine(
            name = "Albuterol Inhaler",
            quantity = 3, // LOW STOCK TRIGGER (threshold 10)
            description = "Adrenergic beta-2 agonist bronchodilator for rapid relief in localized bronchial asthma therapy.",
            expireDate = "2027-03-12",
            lowStockThreshold = 10
        )
        val m5 = Medicine(
            name = "Metformin 500mg",
            quantity = 280,
            description = "Oral blood glucose-lowering biguanide agent for type II diabetic clinical management.",
            expireDate = "2028-04-30",
            lowStockThreshold = 40
        )

        repository.insertMedicine(m1)
        repository.insertMedicine(m2)
        repository.insertMedicine(m3)
        repository.insertMedicine(m4)
        repository.insertMedicine(m5)

        // 3. Seed Appointments (Today and Tomorrow)
        val todayStart = getStartOfToday()
        val today9AM = todayStart.timeInMillis + (9 * 60 * 60 * 1000)
        val today11AM = todayStart.timeInMillis + (11 * 60 * 60 * 1000)
        val tomorrow10AM = todayStart.timeInMillis + (24 * 60 * 60 * 1000) + (10 * 60 * 60 * 1000)

        // Book 3 appointments
        repository.bookAppointment(
            Appointment(
                patientIdStr = "PAT-1002",
                patientName = "Sarah Connor",
                doctorName = "Dr. Elizabeth Thorne (Obstetrics)",
                dateTimeMillis = today9AM,
                queueNumber = 1,
                status = "Pending"
            )
        )
        
        val activeDoc2App = Appointment(
            patientIdStr = "PAT-1001",
            patientName = "John Doe",
            doctorName = "Dr. Aris Thorne (Cardiologist)",
            dateTimeMillis = today11AM,
            queueNumber = 2,
            status = "Completed"
        )
        repository.bookAppointment(activeDoc2App)

        repository.bookAppointment(
            Appointment(
                patientIdStr = "PAT-1003",
                patientName = "Bruce Wayne",
                doctorName = "Dr. Leslie Thompkins (Orthopedics)",
                dateTimeMillis = tomorrow10AM,
                queueNumber = 1,
                status = "Pending"
            )
        )

        // 4. Seed historic billing records to establish initial Dashboard daily income
        val b1 = BillingRecord(
            patientIdStr = "PAT-1001",
            patientName = "John Doe",
            channelFee = 1500.0,
            medicineCharges = 850.0,
            totalAmount = 2350.0,
            medicinesIssuedJson = "30x Losartan 50mg, 10x Paracetamol 500mg",
            timestamp = todayStart.timeInMillis + (5 * 60 * 60 * 1000) // Today early morning
        )
        val b2 = BillingRecord(
            patientIdStr = "PAT-1004",
            patientName = "Alice Vance",
            channelFee = 2000.0,
            medicineCharges = 1200.0,
            totalAmount = 3200.0,
            medicinesIssuedJson = "1x Albuterol Inhaler",
            timestamp = todayStart.timeInMillis + (6 * 60 * 60 * 1000) // Today morning
        )

        repository.insertBillingRecord(b1)
        repository.insertBillingRecord(b2)
    }
}

// factory for ViewModel manual constructor injection
class ClinicViewModelFactory(private val repository: ClinicRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClinicViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ClinicViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
