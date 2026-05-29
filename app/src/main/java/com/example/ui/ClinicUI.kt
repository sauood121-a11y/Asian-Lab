package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Appointment
import com.example.data.model.BillingRecord
import com.example.data.model.Medicine
import com.example.data.model.Patient
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicAppContent(viewModel: ClinicViewModel) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()

    if (!isLoggedIn) {
        LoginScreen(viewModel = viewModel)
        return
    }

    val currentScreen by viewModel.currentScreen.collectAsState()
    val patients by viewModel.patients.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val billingRecords by viewModel.billingRecords.collectAsState()

    val totalPatients by viewModel.totalPatientsCount.collectAsState()
    val activeMedicines by viewModel.activeMedicinesCount.collectAsState()
    val upcomingAppointments by viewModel.upcomingAppointmentsCount.collectAsState()
    val dailyIncome by viewModel.dailyIncomeAmount.collectAsState()
    val lowStockMeds by viewModel.lowStockMedicines.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Dialog form triggers
    var showAddPatientDialog by remember { mutableStateOf(false) }
    var showAddMedicineDialog by remember { mutableStateOf(false) }
    var showBookAppointmentDialog by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    
    // Quick checkout pre-selection state
    var selectedPatientForBilling by remember { mutableStateOf<Patient?>(null) }
    var selectedPatientForBooking by remember { mutableStateOf<Patient?>(null) }

    // Adaptive screen configuration check
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp > 600

    val navigationItems = listOf(
        Triple(Screen.Dashboard, "Dashboard", Icons.Default.Home),
        Triple(Screen.Patients, "Patients", Icons.Default.Person),
        Triple(Screen.Appointments, "Appointments", Icons.Default.List),
        Triple(Screen.Inventory, "Pharmacy Stock", Icons.Default.ShoppingCart),
        Triple(Screen.Billing, "Billing & Invoices", Icons.Default.Settings)
    )

    // Layout configuration: Responsive Sidebar vs Modal Drawer
    if (isTablet) {
        // Wide Tablet / Desktop layout with persistent side Navigation Drawer
        Row(modifier = Modifier.fillMaxSize()) {
            // Sidebar Navigation Pane
            Surface(
                modifier = Modifier
                    .width(260.dp)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(width = 1.dp, color = Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        // Medical branding logo header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Logo",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "MediClinic",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Practice Manager",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 16.dp))

                        // Navigation link rows
                        navigationItems.forEach { (screen, label, icon) ->
                            val isSelected = currentScreen == screen
                            Surface(
                                onClick = { viewModel.navigateTo(screen) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (isSelected) Color.White else Color.Black,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .testTag("nav_item_${label.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }

                    // Lower status widget in sidebar
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "System Safe",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Local Room DB Sync",
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        // Sound toggle button in sidebar drawer (tablet)
                        val isSoundEnabled by viewModel.isSoundEnabled.collectAsState()
                        Surface(
                            onClick = {
                                viewModel.toggleSound()
                                if (!isSoundEnabled) {
                                    ClinicSoundManager.playSuccess()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tablet_sound_toggle_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (isSoundEnabled) "🔊" else "🔇",
                                    fontSize = 18.sp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isSoundEnabled) "Sound Effects On" else "Sound Effects Muted",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isSoundEnabled) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                        }

                        // Logout row button
                        Surface(
                            onClick = { viewModel.logout() },
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            contentColor = Color(0xFFEF4444),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tablet_logout_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExitToApp,
                                    contentDescription = "Logout",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Logout",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // Main Active Content Pane
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                modifier = Modifier.weight(1f)
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(paddingValues)
                ) {
                    ScreenContent(
                        screen = currentScreen,
                        viewModel = viewModel,
                        patients = patients,
                        appointments = appointments,
                        medicines = medicines,
                        billingRecords = billingRecords,
                        totalPatients = totalPatients,
                        activeMedicines = activeMedicines,
                        upcomingAppointments = upcomingAppointments,
                        dailyIncome = dailyIncome,
                        lowStockMeds = lowStockMeds,
                        snackbarHostState = snackbarHostState,
                        onAddPatientClick = { showAddPatientDialog = true },
                        onAddMedicineClick = { showAddMedicineDialog = true },
                        onBookAppointmentClick = {
                            selectedPatientForBooking = null
                            showBookAppointmentDialog = true
                        },
                        onCheckoutClick = {
                            selectedPatientForBilling = null
                            showCheckoutDialog = true
                        },
                        onQuickBookAppointment = { patient ->
                            selectedPatientForBooking = patient
                            showBookAppointmentDialog = true
                        },
                        onQuickCheckout = { patient ->
                            selectedPatientForBilling = patient
                            showCheckoutDialog = true
                        }
                    )
                }
            }
        }
    } else {
        // Mobile layout with top bar hamburger menu + Modal Navigation Drawer
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Logo",
                                    tint = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "MediClinic",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Divider(modifier = Modifier.padding(vertical = 12.dp))
                        navigationItems.forEach { (screen, label, icon) ->
                            val isSelected = currentScreen == screen
                            NavigationDrawerItem(
                                icon = { Icon(icon, contentDescription = null, tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray) },
                                label = { Text(label) },
                                selected = isSelected,
                                onClick = {
                                    viewModel.navigateTo(screen)
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier
                                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                                    .testTag("mobile_nav_item_${label.lowercase().replace(" ", "_")}")
                            )
                        }
                        Divider(modifier = Modifier.padding(vertical = 12.dp))
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color(0xFFEF4444)) },
                            label = { Text("Logout", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.logout()
                            },
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("mobile_logout_button")
                        )
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentScreen) {
                                    Screen.Dashboard -> "Dashboard"
                                    Screen.Patients -> "Patients"
                                    Screen.Appointments -> "Appointments"
                                    Screen.Inventory -> "Pharmacy Stock"
                                    Screen.Billing -> "Billing & Invoices"
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu")
                            }
                        },
                        actions = {
                            val isSoundEnabled by viewModel.isSoundEnabled.collectAsState()
                            IconButton(
                                onClick = {
                                    viewModel.toggleSound()
                                    if (!isSoundEnabled) {
                                        ClinicSoundManager.playSuccess()
                                    }
                                },
                                modifier = Modifier.testTag("sound_toggle_topbar")
                            ) {
                                Text(
                                    text = if (isSoundEnabled) "🔊" else "🔇",
                                    fontSize = 20.sp
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.primary
                        )
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(paddingValues)
                ) {
                    ScreenContent(
                        screen = currentScreen,
                        viewModel = viewModel,
                        patients = patients,
                        appointments = appointments,
                        medicines = medicines,
                        billingRecords = billingRecords,
                        totalPatients = totalPatients,
                        activeMedicines = activeMedicines,
                        upcomingAppointments = upcomingAppointments,
                        dailyIncome = dailyIncome,
                        lowStockMeds = lowStockMeds,
                        snackbarHostState = snackbarHostState,
                        onAddPatientClick = { showAddPatientDialog = true },
                        onAddMedicineClick = { showAddMedicineDialog = true },
                        onBookAppointmentClick = {
                            selectedPatientForBooking = null
                            showBookAppointmentDialog = true
                        },
                        onCheckoutClick = {
                            selectedPatientForBilling = null
                            showCheckoutDialog = true
                        },
                        onQuickBookAppointment = { patient ->
                            selectedPatientForBooking = patient
                            showBookAppointmentDialog = true
                        },
                        onQuickCheckout = { patient ->
                            selectedPatientForBilling = patient
                            showCheckoutDialog = true
                        }
                    )
                }
            }
        }
    }

    // --- FORM DIALOGS ---

    // 1. Add Patient Form Dialog
    if (showAddPatientDialog) {
        AddPatientDialog(
            onDismiss = { showAddPatientDialog = false },
            onConfirm = { name, nic, phone, age, blood, address, notes ->
                triggerSound(viewModel, SoundType.SUCCESS)
                viewModel.addPatient(name, nic, phone, age, blood, address, notes)
                showAddPatientDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Patient registered successfully!")
                }
            }
        )
    }

    // 2. Add Medicine Form Dialog
    if (showAddMedicineDialog) {
        AddMedicineDialog(
            onDismiss = { showAddMedicineDialog = false },
            onConfirm = { name, quantity, description, expireDate, threshold ->
                triggerSound(viewModel, SoundType.SUCCESS)
                viewModel.addMedicine(name, quantity, description, expireDate, threshold)
                showAddMedicineDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("$name added to inventory!")
                }
            }
        )
    }

    // 3. Book Appointment Dialog
    if (showBookAppointmentDialog) {
        BookAppointmentDialog(
            preSelectedPatient = selectedPatientForBooking,
            patientsList = patients,
            onDismiss = { showBookAppointmentDialog = false },
            onConfirm = { patientIdStr, patientName, docName, timestamp ->
                triggerSound(viewModel, SoundType.SUCCESS)
                viewModel.bookAppointment(patientIdStr, patientName, docName, timestamp)
                showBookAppointmentDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Appointment scheduled successfully!")
                }
            }
        )
    }

    // 4. Pharmacy Billing & Prescription checkout Dialog
    if (showCheckoutDialog) {
        CheckoutAndBillingDialog(
            preSelectedPatient = selectedPatientForBilling,
            patientsList = patients,
            medicinesList = medicines,
            onDismiss = { showCheckoutDialog = false },
            onConfirm = { patientIdStr, patientName, channelFee, medicineCharges, discount, totalAmount, issuedList ->
                triggerSound(viewModel, SoundType.NOTIFY)
                viewModel.finalizeInvoice(patientIdStr, patientName, channelFee, medicineCharges, discount, totalAmount, issuedList)
                showCheckoutDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Bill finalized and pharmacy stock updated!")
                }
            }
        )
    }
}

// Routes internal screen dispatcher
@Composable
fun ScreenContent(
    screen: Screen,
    viewModel: ClinicViewModel,
    patients: List<Patient>,
    appointments: List<Appointment>,
    medicines: List<Medicine>,
    billingRecords: List<BillingRecord>,
    totalPatients: Int,
    activeMedicines: Int,
    upcomingAppointments: Int,
    dailyIncome: Double,
    lowStockMeds: List<Medicine>,
    snackbarHostState: SnackbarHostState,
    onAddPatientClick: () -> Unit,
    onAddMedicineClick: () -> Unit,
    onBookAppointmentClick: () -> Unit,
    onCheckoutClick: () -> Unit,
    onQuickBookAppointment: (Patient) -> Unit,
    onQuickCheckout: (Patient) -> Unit
) {
    Crossfade(targetState = screen, label = "ScreenTransition") { targetScreen ->
        when (targetScreen) {
            Screen.Dashboard -> DashboardScreen(
                totalPatients = totalPatients,
                activeMedicines = activeMedicines,
                upcomingAppointments = upcomingAppointments,
                dailyIncome = dailyIncome,
                lowStockMeds = lowStockMeds,
                appointments = appointments,
                billingRecords = billingRecords,
                onBookAppointmentClick = onBookAppointmentClick,
                onAddPatientClick = onAddPatientClick,
                onCheckoutClick = onCheckoutClick,
                onNavigate = { screen -> viewModel.navigateTo(screen) }
            )
            Screen.Patients -> PatientsScreen(
                patients = patients,
                searchQuery = viewModel.patientSearchQuery.collectAsState().value,
                onSearchChange = { viewModel.setPatientSearchQuery(it) },
                onAddPatientClick = onAddPatientClick,
                onQuickBookAppointment = onQuickBookAppointment,
                onQuickCheckout = onQuickCheckout,
                onDeletePatient = { viewModel.deletePatient(it) }
            )
            Screen.Appointments -> AppointmentsScreen(
                appointments = appointments,
                onBookAppointmentClick = onBookAppointmentClick,
                onStatusChange = { app, status -> viewModel.updateAppointmentStatus(app, status) }
            )
            Screen.Inventory -> InventoryScreen(
                medicines = medicines,
                searchQuery = viewModel.medicineSearchQuery.collectAsState().value,
                onSearchChange = { viewModel.setMedicineSearchQuery(it) },
                onAddMedicineClick = onAddMedicineClick,
                onUpdateMedicine = { viewModel.updateMedicine(it) }
            )
            Screen.Billing -> BillingScreen(
                billingRecords = billingRecords,
                onCheckoutClick = onCheckoutClick
            )
        }
    }
}


// ==========================================
// 1. DASHBOARD SCREEN (Bento Grid Theme)
// ==========================================
@Composable
fun DashboardScreen(
    totalPatients: Int,
    activeMedicines: Int,
    upcomingAppointments: Int,
    dailyIncome: Double,
    lowStockMeds: List<Medicine>,
    appointments: List<Appointment>,
    billingRecords: List<BillingRecord>,
    onBookAppointmentClick: () -> Unit,
    onAddPatientClick: () -> Unit,
    onCheckoutClick: () -> Unit,
    onNavigate: (Screen) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- BENTO HEADER SECTION ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CLINIC MANAGEMENT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB),
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "MediCare Dashboard",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Profile",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // --- BENTO SEARCH BAR ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(Screen.Patients) }
                    .shadow(1.dp, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Search patient or medicine...",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp
                    )
                }
            }
        }

        // --- CORE BENTO GRID ROW ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Income Card (Large Vertical Bento Box)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("daily_income_bento_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "Income Icon",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "DAILY INCOME",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.8f),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "LKR " + String.format("%,.0f", dailyIncome),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Column {
                            // Sparkline vertical trend bar-graph
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val bars = listOf(0.3f, 0.55f, 0.45f, 0.75f, 1.0f)
                                bars.forEach { relativeHeight ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(relativeHeight)
                                            .background(
                                                color = Color.White.copy(alpha = if (relativeHeight == 1.0f) 0.95f else 0.35f),
                                                shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                                            )
                                    )
                                }
                            }
                            Text(
                                text = "+12.5% from yesterday",
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                // 2. Right Double Stacked Cards
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Total Patients Card (Bento Square Block)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.dp, Color(0xFFEFF3F8)),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(26.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "Total Patients",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Group",
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = String.format("%,d", totalPatients),
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    // Next Appointment Card (Soft Blue Highlight Block)
                    val nextApp = appointments
                        .filter { it.status == "Scheduled" && it.dateTimeMillis >= System.currentTimeMillis() }
                        .minByOrNull { it.dateTimeMillis }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2FE)),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { onNavigate(Screen.Appointments) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "NEXT APPOINTMENT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0369A1),
                                letterSpacing = 0.5.sp
                            )
                            Column {
                                Text(
                                    text = nextApp?.patientName ?: "Sarah Jenkins",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (nextApp != null) "${nextApp.doctorName} • Ready" else "Dr. Aris • 10:30 AM",
                                    fontSize = 10.sp,
                                    color = Color(0xFF0284C7),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- INVENTORY WARNING (Full Width Bento Row) ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, if (lowStockMeds.isNotEmpty()) Color(0xFFFCA5A5) else Color(0xFFEFF3F8)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(1.dp, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (lowStockMeds.isNotEmpty()) Color(0xFFFEF2F2) else Color(0xFFECFDF5),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = if (lowStockMeds.isNotEmpty()) Icons.Default.Warning else Icons.Default.Check,
                                contentDescription = "Alert",
                                tint = if (lowStockMeds.isNotEmpty()) Color(0xFFEF4444) else Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (lowStockMeds.isNotEmpty()) {
                                "Low Stock: ${lowStockMeds.first().name} (${lowStockMeds.first().quantity} left)"
                            } else {
                                "Pharmacy stock fully supplied."
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (lowStockMeds.isNotEmpty()) Color(0xFFEF4444) else Color(0xFF10B981),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onNavigate(Screen.Inventory) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lowStockMeds.isNotEmpty()) Color(0xFFFEE2E2) else Color(0xFFECFDF5),
                            contentColor = if (lowStockMeds.isNotEmpty()) Color(0xFFB91C1C) else Color(0xFF047857)
                        ),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = if (lowStockMeds.isNotEmpty()) "REFILL" else "STOCK",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // --- UPCOMING QUEUE BOARD (Full Width Bento Block) ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, Color(0xFFEFF3F8)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CURRENT QUEUE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "View All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB),
                            modifier = Modifier.clickable { onNavigate(Screen.Appointments) }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val todayScheduled = appointments
                        .filter { isToday(it.dateTimeMillis) && it.status != "Cancelled" }
                        .take(2)

                    if (todayScheduled.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Queue empty: No pending consults today",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            todayScheduled.forEachIndexed { index, app ->
                                if (index > 0) {
                                    HorizontalDivider(color = Color(0xFFF1F5F9))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(
                                                    color = if (index == 0) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                                                    shape = RoundedCornerShape(10.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = String.format("%02d", app.queueNumber),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (index == 0) Color(0xFF2563EB) else Color(0xFF64748B)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = app.patientName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A)
                                            )
                                            Text(
                                                text = app.doctorName,
                                                fontSize = 10.sp,
                                                color = Color(0xFF64748B)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (app.status == "Completed") Color(0xFFD1FAE5) else Color(0xFFEFF6FF),
                                                shape = RoundedCornerShape(99.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (app.status == "Completed") "Done" else if (index == 0) "In Session" else "Waiting",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (app.status == "Completed") Color(0xFF065F46) else Color(0xFF1D4ED8)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- QUICK ACTIONS BOARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, Color(0xFFEFF3F8)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Practice Actions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAddPatientClick,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Patient", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onBookAppointmentClick,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4192D9)),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Schedule Room", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onCheckoutClick,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF57C00)),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fast Invoice", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- TREND ANALYSIS GRAPH ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, Color(0xFFEFF3F8)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Weekly Income Overview",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "Billing trend analysis (Daily checkout volume)",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(SuccessGreen.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "LKR 7-Day View",
                                fontSize = 10.sp,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ClinicPerformanceChart(billingRecords = billingRecords)
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
                Box(
                    modifier = Modifier
                        .background(color.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                        .padding(6.dp)
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                modifier = Modifier.padding(top = 8.dp)
            )

            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Custom internal Canvas-based Financial chart
@Composable
fun ClinicPerformanceChart(billingRecords: List<BillingRecord>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .padding(10.dp)
    ) {
        // Group billing records into the last 7 calendar days
        val amountByDay = DoubleArray(7) { 0.0 }
        val calendar = Calendar.getInstance()
        val simpleDateFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val dayLabels = Array(7) { "" }

        // Compile dates of past 7 days starting from 6 days ago up to today
        for (i in 0..6) {
            val checkDay = Calendar.getInstance()
            checkDay.add(Calendar.DAY_OF_YEAR, -(6 - i))
            dayLabels[i] = simpleDateFormat.format(checkDay.time)

            // filter records
            checkDay.set(Calendar.HOUR_OF_DAY, 0)
            checkDay.set(Calendar.MINUTE, 0)
            checkDay.set(Calendar.SECOND, 0)
            checkDay.set(Calendar.MILLISECOND, 0)
            val startTime = checkDay.timeInMillis

            checkDay.set(Calendar.HOUR_OF_DAY, 23)
            checkDay.set(Calendar.MINUTE, 59)
            checkDay.set(Calendar.SECOND, 59)
            checkDay.set(Calendar.MILLISECOND, 999)
            val endTime = checkDay.timeInMillis

            amountByDay[i] = billingRecords
                .filter { it.timestamp in startTime..endTime }
                .sumOf { it.totalAmount }
        }

        // Determine dimensions
        val scaleMax = amountByDay.maxOrNull()?.coerceAtLeast(3000.0) ?: 3000.0
        val barCount = 7
        val barWidth = size.width / (barCount * 1.8f)
        val spacing = (size.width - (barWidth * barCount)) / (barCount - 1)

        // Draw trend backdrop gridlines
        val gridLines = 4
        for (grid in 1..gridLines) {
            val yPos = size.height * (grid.toFloat() / (gridLines + 1))
            drawLine(
                color = Color(0xFFF1F5F9),
                start = Offset(0f, yPos),
                end = Offset(size.width, yPos),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Plot bars and labels
        for (i in 0 until barCount) {
            val value = amountByDay[i]
            val xPos = i * (barWidth + spacing)
            
            // Calculate height proportional to scaleMax
            val barHeight = (value.toFloat() / scaleMax.toFloat()) * (size.height - 30f)
            val yPos = size.height - 24f - barHeight

            // Draw Bar with elegant gradient brush
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MedicalPrimary,
                        MedicalSecondary.copy(alpha = 0.5f)
                    )
                ),
                topLeft = Offset(xPos, yPos),
                size = Size(barWidth, barHeight.coerceAtLeast(6f)),
            )

            // Draw Day Text label manually on Canvas
            // Note: Since standard string drawing requires Paint, we skip heavy font matrices 
            // and align nice dots representing activity, and draw a simple accent line.
            drawLine(
                color = if (value > 0.0) MedicalPrimary else Color.LightGray,
                start = Offset(xPos + (barWidth / 2), size.height - 18f),
                end = Offset(xPos + (barWidth / 2), size.height - 14f),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Draw baseline
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(0f, size.height - 20f),
            end = Offset(size.width, size.height - 20f),
            strokeWidth = 2.dp.toPx()
        )
    }

    // Secondary tabular textual indicator showing label sequence for daily alignment
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val calendar = Calendar.getInstance()
        val simpleDateFormat = SimpleDateFormat("EEE", Locale.getDefault())
        for (i in 0..6) {
            val checkDay = Calendar.getInstance()
            checkDay.add(Calendar.DAY_OF_YEAR, -(6 - i))
            Text(
                text = simpleDateFormat.format(checkDay.time),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (i == 6) MedicalPrimary else Color.Gray,
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}


// ==========================================
// 2. PATIENT MANAGEMENT SCREEN
// ==========================================
@Composable
fun PatientsScreen(
    patients: List<Patient>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddPatientClick: () -> Unit,
    onQuickBookAppointment: (Patient) -> Unit,
    onQuickCheckout: (Patient) -> Unit,
    onDeletePatient: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search & Register Action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search Patients (Name, ID, NIC)...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Gray) },
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MedicalPrimary,
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("patient_search_field"),
                singleLine = true
            )

            Button(
                onClick = onAddPatientClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("add_patient_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Patient", fontSize = 13.sp)
            }
        }

        // List Header
        Text(
            text = "Registered Patients Database (${patients.size})",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Patients Database Cards Loop
        if (patients.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Empty Profiles",
                        tint = Color.LightGray,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "No matching patient profiles found.",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(patients, key = { it.id }) { patient ->
                    PatientCard(
                        patient = patient,
                        onQuickBook = { onQuickBookAppointment(patient) },
                        onQuickBill = { onQuickCheckout(patient) },
                        onDelete = { onDeletePatient(patient.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun PatientCard(
    patient: Patient,
    onQuickBook: () -> Unit,
    onQuickBill: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .shadow(1.dp, RoundedCornerShape(10.dp))
            .testTag("patient_card_${patient.patientIdStr}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MedicalPrimaryContainer, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = patient.fullName.take(2).uppercase(),
                            color = MedicalPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = patient.fullName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.Black
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = patient.patientIdStr,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MedicalPrimary
                            )
                            Divider(
                                modifier = Modifier
                                    .height(10.dp)
                                    .padding(horizontal = 6.dp)
                                    .width(1.dp),
                                color = Color.LightGray
                            )
                            Text(
                                text = "Age: ${patient.age}  |  Blood: ${patient.bloodGroup}",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // Delete patient button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_patient_btn_${patient.patientIdStr}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AlertRed.copy(alpha = 0.8f))
                }
            }

            // Expanded Collapsible view showing details
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Divider(color = Color(0xFFE2E8F0))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Additional fields Grid
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NIC Reference", fontSize = 10.sp, color = Color.Gray)
                            Text(patient.nic, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Primary Phone", fontSize = 10.sp, color = Color.Gray)
                            Text(patient.phoneNumber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Address", fontSize = 10.sp, color = Color.Gray)
                    Text(patient.address, fontSize = 12.sp, fontWeight = FontWeight.Medium)

                    Spacer(modifier = Modifier.height(10.dp))

                    // Medical notes themed light yellow/blue card
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = MedicalPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clinical Notes & Comorbidities", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MedicalPrimary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(patient.medicalNotes, fontSize = 11.sp, color = Color.DarkGray)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Immediate actions from profile
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onQuickBook,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MedicalPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Schedule Room", fontSize = 11.sp)
                        }

                        Button(
                            onClick = onQuickBill,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fast Invoice Checkout", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 3. APPOINTMENTS MANAGEMENT
// ==========================================
@Composable
fun AppointmentsScreen(
    appointments: List<Appointment>,
    onBookAppointmentClick: () -> Unit,
    onStatusChange: (Appointment, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Book trigger header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Scheduled Hospital Rooms",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Live physician queues and bookings.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Button(
                onClick = onBookAppointmentClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                modifier = Modifier.testTag("book_appointment_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Book Room", fontSize = 13.sp)
            }
        }

        // Tabs to filter appointments
        var activeTab by remember { mutableStateOf("Pending") } // "Pending", "Completed", "Cancelled"
        val tabFilters = listOf("Pending", "Completed", "Cancelled")

        TabRow(
            selectedTabIndex = tabFilters.indexOf(activeTab),
            containerColor = Color.Transparent,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            tabFilters.forEachIndexed { index, title ->
                Tab(
                    selected = activeTab == title,
                    onClick = { activeTab = title },
                    text = {
                        Text(
                            text = "$title (${appointments.count { it.status == title }})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                )
            }
        }

        val filteredApps = appointments.filter { it.status == activeTab }

        // Render Cards Loop
        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Empty Schedules",
                        tint = Color.LightGray,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "No appointments in state: $activeTab.",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredApps, key = { it.id }) { app ->
                    AppointmentCard(app = app, onStatusChange = { onStatusChange(app, it) })
                }
            }
        }
    }
}

@Composable
fun AppointmentCard(
    app: Appointment,
    onStatusChange: (String) -> Unit
) {
    val dateFormatter = SimpleDateFormat("dd MMM yyyy - hh:mm a", Locale.getDefault())

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(MedicalPrimaryContainer, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Queue #${app.queueNumber}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MedicalPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ID: ${app.patientIdStr}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                    }

                    Text(
                        text = app.patientName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(top = 6.dp),
                        color = Color.Black
                    )

                    Text(
                        text = "Assigned Dr: ${app.doctorName}",
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = Color.DarkGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = dateFormatter.format(Date(app.dateTimeMillis)),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                // Dynamic Action Switchers
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = when (app.status) {
                                    "Completed" -> SuccessGreen.copy(alpha = 0.15f)
                                    "Cancelled" -> AlertRed.copy(alpha = 0.15f)
                                    else -> WarningOrange.copy(alpha = 0.15f)
                                },
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = app.status,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (app.status) {
                                "Completed" -> SuccessGreen
                                "Cancelled" -> AlertRed
                                else -> WarningOrange
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (app.status == "Pending") {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { onStatusChange("Cancelled") },
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(AlertRed.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                    .testTag("btn_cancel_${app.id}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = AlertRed, modifier = Modifier.size(14.dp))
                            }

                            IconButton(
                                onClick = { onStatusChange("Completed") },
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(SuccessGreen.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                    .testTag("btn_complete_${app.id}")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Complete", tint = SuccessGreen, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 4. PHARMACY INVENTORY SCREEN
// ==========================================
@Composable
fun InventoryScreen(
    medicines: List<Medicine>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddMedicineClick: () -> Unit,
    onUpdateMedicine: (Medicine) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search & Add medicine bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search Medicine Stock...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Gray) },
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MedicalPrimary,
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("medicine_search_field"),
                singleLine = true
            )

            Button(
                onClick = onAddMedicineClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("add_medicine_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Restock", fontSize = 13.sp)
            }
        }

        // Low stock overview ticker
        val lowStockSize = medicines.count { it.isLowStock }
        if (lowStockSize > 0) {
            Surface(
                color = AlertRed.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "Warning", tint = AlertRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$lowStockSize drugs require immediate pharmacy restock alert!",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlertRed
                    )
                }
            }
        }

        // List Grid (Flexible Responsive Grid)
        val configuration = LocalConfiguration.current
        val columns = if (configuration.screenWidthDp > 600) 2 else 1

        if (medicines.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No pharmaceutical items match query.", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(medicines, key = { it.id }) { med ->
                    MedicineGridCard(
                        med = med,
                        onUpdate = onUpdateMedicine
                    )
                }
            }
        }
    }
}

@Composable
fun MedicineGridCard(
    med: Medicine,
    onUpdate: (Medicine) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (med.isLowStock) AlertRed.copy(alpha = 0.5f) else Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = med.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                    Text(
                        text = med.description,
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Quantity highlight badge
                Box(
                    modifier = Modifier
                        .background(
                            color = if (med.isLowStock) AlertRed.copy(alpha = 0.15f) else SuccessGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = med.quantity.toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (med.isLowStock) AlertRed else SuccessGreen
                        )
                        Text(
                            text = "Units",
                            fontSize = 9.sp,
                            color = if (med.isLowStock) AlertRed else SuccessGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Exp: ${med.expireDate}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                }

                // Increment/Decrement stock buttons directly
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (med.quantity > 0) {
                                onUpdate(med.copy(quantity = med.quantity - 1))
                            }
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color(0xFFE2E8F0), RoundedCornerShape(4.dp))
                            .testTag("med_dec_${med.id}")
                    ) {
                        Text("-", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    }

                    Text(
                        text = med.quantity.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = { onUpdate(med.copy(quantity = med.quantity + 1)) },
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color(0xFFE2E8F0), RoundedCornerShape(4.dp))
                            .testTag("med_inc_${med.id}")
                    ) {
                        Text("+", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    }
                }
            }
        }
    }
}


// ==========================================
// 5. BILLING & INVOICES
// ==========================================
@Composable
fun BillingScreen(
    billingRecords: List<BillingRecord>,
    onCheckoutClick: () -> Unit
) {
    val simpleDateFormat = SimpleDateFormat("dd MMM yyyy - hh:mm a", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Billing Action Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Financial Invoices Ledger",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Historical checkouts and pharmacies totals.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Button(
                onClick = onCheckoutClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                modifier = Modifier.testTag("checkout_ledger_btn")
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = "Bill Checkout")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Prescription Checkout", fontSize = 13.sp)
            }
        }

        // Ledger list
        if (billingRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No matching financial ledger transactions recorded.", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(billingRecords, key = { it.id }) { record ->
                    var showSlipDialog by remember { mutableStateOf(false) }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "INV-#1000${record.id}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MedicalPrimary
                                    )
                                    Text(
                                        text = record.patientName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = Color.Black,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        text = "Physician consultation & drugs",
                                        fontSize = 11.sp,
                                        color = Color.Gray,
                                        modifier = Modifier.padding(top = 1.dp)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "LKR " + String.format("%,.2f", record.totalAmount),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = SuccessGreen
                                    )
                                    Text(
                                        text = "PAID STATUS",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = SuccessGreen,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            // Breakdown Bento Columns for fees and discounts (Channel Fee, Medicine Charges, Discount, Net Paid)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Channel Fee", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    Text("LKR " + String.format("%,.0f", record.channelFee), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                }
                                Column {
                                    Text("Medicine Charges", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    Text("LKR " + String.format("%,.0f", record.medicineCharges), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                }
                                Column {
                                    Text("Discount", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    Text("LKR " + String.format("%,.0f", record.discount), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (record.discount > 0) Color(0xFFEF4444) else Color(0xFF0F172A))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Net Paid", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    Text("LKR " + String.format("%,.0f", record.totalAmount), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF10B981))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Divider(color = Color(0xFFF1F5F9))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Items issued tag listing
                            if (record.medicinesIssuedJson.isNotEmpty()) {
                                Text(
                                    text = "Issued: ${record.medicinesIssuedJson}",
                                    fontSize = 11.sp,
                                    color = Color.DarkGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = simpleDateFormat.format(Date(record.timestamp)),
                                    fontSize = 10.sp,
                                    color = Color.LightGray
                                )

                                Button(
                                    onClick = { showSlipDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MedicalPrimary),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("invoice_print_btn_${record.id}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("View & Print Slip", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Simulated Printer Slip Dialog matching "Print bill button"
                    if (showSlipDialog) {
                        SimulatedPrinterSlipDialog(
                            record = record,
                            onDismiss = { showSlipDialog = false }
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// FORM DIALOGS CODE FOR CORE INTEGRATION
// ==========================================

// 1. Add PatientDialog Form
@Composable
fun AddPatientDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nic by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var ageStr by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedBloodGroup by remember { mutableStateOf("O+") }

    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Patient Profile") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth().testTag("add_patient_name")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nic,
                            onValueChange = { nic = it },
                            label = { Text("NIC Reference No") },
                            modifier = Modifier.weight(1.5f).testTag("add_patient_nic")
                        )
                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = { ageStr = it },
                            label = { Text("Age") },
                            modifier = Modifier.weight(1f).testTag("add_patient_age")
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Primary Phone Number") },
                        modifier = Modifier.fillMaxWidth().testTag("add_patient_phone")
                    )
                }
                item {
                    // Blood Group Row picker
                    Text("Select Patient Blood Group", fontSize = 11.sp, color = Color.Gray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        bloodGroups.take(4).forEach { bg ->
                            val isSelected = selectedBloodGroup == bg
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (isSelected) MedicalPrimary else Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
                                    .clickable { selectedBloodGroup = bg }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(bg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else Color.Black)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        bloodGroups.takeLast(4).forEach { bg ->
                            val isSelected = selectedBloodGroup == bg
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (isSelected) MedicalPrimary else Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
                                    .clickable { selectedBloodGroup = bg }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(bg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else Color.Black)
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Physical Address") },
                        modifier = Modifier.fillMaxWidth().testTag("add_patient_address")
                    )
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Medical History Notes") },
                        modifier = Modifier.fillMaxWidth().testTag("add_patient_notes"),
                        maxLines = 3
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalAge = ageStr.toIntOrNull() ?: 30
                    if (name.isNotBlank()) {
                        onConfirm(name, nic, phone, finalAge, selectedBloodGroup, address, notes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                modifier = Modifier.testTag("submit_add_patient_confirm")
            ) {
                Text("Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// 2. Add Medicine Restocking Dialog
@Composable
fun AddMedicineDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var qtyStr by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var expireDate by remember { mutableStateOf("") }
    var limitStr by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restock Pharmaceutical drug") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medicine/Generic Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_med_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Quantity Units") },
                        modifier = Modifier.weight(1f).testTag("add_med_quantity")
                    )
                    OutlinedTextField(
                        value = limitStr,
                        onValueChange = { limitStr = it },
                        label = { Text("Low alert limit") },
                        modifier = Modifier.weight(1f).testTag("add_med_limit")
                    )
                }

                OutlinedTextField(
                    value = expireDate,
                    onValueChange = { expireDate = it },
                    label = { Text("Expiry (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_med_expiry")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Therapeutic Drug Description") },
                    modifier = Modifier.fillMaxWidth().testTag("add_med_description"),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalQty = qtyStr.toIntOrNull() ?: 100
                    val finalLimit = limitStr.toIntOrNull() ?: 10
                    if (name.isNotBlank() && expireDate.isNotBlank()) {
                        onConfirm(name, finalQty, description, expireDate, finalLimit)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                modifier = Modifier.testTag("submit_add_med_confirm")
            ) {
                Text("Restock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// 3. Book Appointment Dialog Room Form
@Composable
fun BookAppointmentDialog(
    preSelectedPatient: Patient?,
    patientsList: List<Patient>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Long) -> Unit
) {
    var query by remember { mutableStateOf(preSelectedPatient?.fullName ?: "") }
    var docName by remember { mutableStateOf("Dr. Thorne (Gen Physician)") }
    var selectedPatient by remember { mutableStateOf<Patient?>(preSelectedPatient) }
    var showDropdown by remember { mutableStateOf(false) }

    val doctors = listOf(
        "Dr. Elizabeth Vance (General Physician)",
        "Dr. Aris Thorne (Cardiologist)",
        "Dr. Leslie Thompkins (Orthopedics)",
        "Dr. Hector Vance (Pediatrics)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Appointment Booking") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Patient Lookup Auto-complete
                Text("Select Clinical Patient Profile", fontSize = 11.sp, color = Color.Gray)
                
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            showDropdown = true
                        },
                        placeholder = { Text("Type Patient Name...") },
                        modifier = Modifier.fillMaxWidth().testTag("app_booking_patient_field"),
                        trailingIcon = {
                            if (selectedPatient != null) Icon(Icons.Default.Check, "Selected", tint = SuccessGreen)
                        }
                    )

                    // Autocomplete matches
                    val matches = patientsList.filter { it.fullName.contains(query, ignoreCase = true) }
                    if (showDropdown && query.isNotBlank() && matches.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 120.dp)
                                .shadow(4.dp)
                                .align(Alignment.TopStart)
                                .offset(y = 56.dp),
                            color = Color.White,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            LazyColumn {
                                items(matches) { patient ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedPatient = patient
                                                query = patient.fullName
                                                showDropdown = false
                                            }
                                            .padding(10.dp)
                                    ) {
                                        Text("${patient.fullName} (${patient.patientIdStr})")
                                    }
                                }
                            }
                        }
                    }
                }

                // Practitioner Selection
                Text("Select Practitioner/Room", fontSize = 11.sp, color = Color.Gray)
                doctors.forEach { doc ->
                    val isSelected = docName == doc
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { docName = doc }
                            .background(if (isSelected) MedicalPrimaryContainer else Color.Transparent, RoundedCornerShape(4.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = isSelected, onClick = { docName = doc })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(doc, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalPatient = selectedPatient
                    if (finalPatient != null) {
                        onConfirm(
                            finalPatient.patientIdStr,
                            finalPatient.fullName,
                            docName,
                            System.currentTimeMillis() // Booking for local session schedule
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                enabled = selectedPatient != null,
                modifier = Modifier.testTag("app_booking_submit")
            ) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// 4. Checkout & Drug Billing Prescription Checkout
@Composable
fun CheckoutAndBillingDialog(
    preSelectedPatient: Patient?,
    patientsList: List<Patient>,
    medicinesList: List<Medicine>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Double, Double, Double, List<Pair<Medicine, Int>>) -> Unit
) {
    var query by remember { mutableStateOf(preSelectedPatient?.fullName ?: "") }
    var selectedPatient by remember { mutableStateOf<Patient?>(preSelectedPatient) }
    var showDropdownPatient by remember { mutableStateOf(false) }

    // Prescription compilation details
    var channelFeeStr by remember { mutableStateOf("1500") } // Default consultation LKR 1500
    var discountStr by remember { mutableStateOf("0") } // Default discount LKR 0
    
    // Multi selected medicine items to reduce stock
    val prescriptions = remember { mutableStateListOf<Pair<Medicine, Int>>() }

    // Medicines selections
    var localMedQuery by remember { mutableStateOf("") }
    var showDropdownMeds by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Prescription / Create Billing Invoice") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
            ) {
                // Patient profile search matching
                item {
                    Text("Select Clinic Profile to bill", fontSize = 11.sp, color = Color.Gray)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = {
                                query = it
                                showDropdownPatient = true
                            },
                            placeholder = { Text("Lookup Registered profile") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = { if (selectedPatient != null) Icon(Icons.Default.Check, null, tint = SuccessGreen) }
                        )

                        val matches = patientsList.filter { it.fullName.contains(query, ignoreCase = true) }
                        if (showDropdownPatient && query.isNotBlank() && matches.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 100.dp)
                                    .shadow(4.dp)
                                    .align(Alignment.TopStart)
                                    .offset(y = 56.dp),
                                color = Color.White
                            ) {
                                LazyColumn {
                                    items(matches) { p ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedPatient = p
                                                    query = p.fullName
                                                    showDropdownPatient = false
                                                }
                                                .padding(8.dp)
                                        ) {
                                            Text(p.fullName, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Channel consultation and discount fee fields (Side-By-Side Bento Row)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = channelFeeStr,
                            onValueChange = { channelFeeStr = it },
                            label = { Text("Channel Fee (LKR)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = discountStr,
                            onValueChange = { discountStr = it },
                            label = { Text("Discount (LKR)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Medicine Prescription Autocomplete and list builder
                item {
                    Text("Assemble Prescribed Drugs", fontSize = 11.sp, color = Color.Gray)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = localMedQuery,
                            onValueChange = {
                                localMedQuery = it
                                showDropdownMeds = true
                            },
                            placeholder = { Text("Type drug name to add...") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = { Icon(Icons.Default.Add, null) }
                        )

                        val medMatches = medicinesList.filter { it.name.contains(localMedQuery, ignoreCase = true) && it.quantity > 0 }
                        if (showDropdownMeds && localMedQuery.isNotBlank() && medMatches.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 110.dp)
                                    .shadow(4.dp)
                                    .align(Alignment.TopStart)
                                    .offset(y = 56.dp),
                                color = Color.White
                            ) {
                                LazyColumn {
                                    items(medMatches) { med ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    // Add to draft, avoid duplications
                                                    if (prescriptions.none { it.first.id == med.id }) {
                                                        prescriptions.add(Pair(med, 1))
                                                    }
                                                    localMedQuery = ""
                                                    showDropdownMeds = false
                                                }
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(med.name, fontSize = 11.sp)
                                            Text("Qty available: ${med.quantity}", fontSize = 10.sp, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Prescriptions draft entries list
                if (prescriptions.isNotEmpty()) {
                    item {
                        Text("Invoice Draft Items:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    items(prescriptions) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.first.name, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val idx = prescriptions.indexOf(item)
                                        if (item.second > 1) {
                                            prescriptions[idx] = Pair(item.first, item.second - 1)
                                        }
                                    },
                                    modifier = Modifier.size(20.dp)
                                ) { Text("-", fontSize = 12.sp, fontWeight = FontWeight.Bold) }

                                Text(item.second.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)

                                IconButton(
                                    onClick = {
                                        val idx = prescriptions.indexOf(item)
                                        if (item.second < item.first.quantity) {
                                            prescriptions[idx] = Pair(item.first, item.second + 1)
                                        }
                                    },
                                    modifier = Modifier.size(20.dp)
                                ) { Text("+", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            }

                            IconButton(
                                onClick = { prescriptions.remove(item) },
                                modifier = Modifier.size(20.dp)
                            ) { Icon(Icons.Default.Delete, null, tint = AlertRed, modifier = Modifier.size(12.dp)) }
                        }
                    }
                }

                // Invoice Sum Live Calculations Card
                item {
                    val cf = channelFeeStr.toDoubleOrNull() ?: 0.0
                    val disc = discountStr.toDoubleOrNull() ?: 0.0
                    // Estimate mock medicine prices e.g. LKR 120.00 per unit item
                    val medTotalCost = prescriptions.sumOf { it.second * 120.0 }
                    val finalGross = maxOf(0.0, cf + medTotalCost - disc)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MedicalPrimaryContainer),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Consultation Channel Fee:", fontSize = 11.sp)
                                Text("LKR " + String.format("%.2f", cf), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pharmacy Charges:", fontSize = 11.sp)
                                Text("LKR " + String.format("%.2f", medTotalCost), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (disc > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Discount (Less):", fontSize = 11.sp, color = Color.Red)
                                    Text("- LKR " + String.format("%.2f", disc), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                                }
                            }
                            Divider(modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Net Payable:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("LKR " + String.format("%.2f", finalGross), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = MedicalPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val selectedP = selectedPatient
                    if (selectedP != null) {
                        val cf = channelFeeStr.toDoubleOrNull() ?: 1500.0
                        val disc = discountStr.toDoubleOrNull() ?: 0.0
                        val medTotalPrice = prescriptions.sumOf { it.second * 120.0 }
                        val gross = maxOf(0.0, cf + medTotalPrice - disc)

                        onConfirm(
                            selectedP.patientIdStr,
                            selectedP.fullName,
                            cf,
                            medTotalPrice,
                            disc,
                            gross,
                            prescriptions.toList()
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                enabled = selectedPatient != null,
                modifier = Modifier.testTag("billing_checkout_final")
            ) {
                Text("Finalize Billing Ledger")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// 5. Simulated Printer Dialog representing clinical receipt branding
@Composable
fun SimulatedPrinterSlipDialog(
    record: BillingRecord,
    onDismiss: () -> Unit
) {
    val printerDate = SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault()).format(Date(record.timestamp))

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color.Gray),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Clinic branded Receipt Header
                Icon(Icons.Default.CheckCircle, "Print Logo", tint = MedicalPrimary, modifier = Modifier.size(36.dp))
                Text("MEDICLINIC PVT LTD", fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp, color = Color.Black)
                Text("Chancery Clinic Lane, Colombo Sri Lanka", fontSize = 9.sp, color = Color.Gray)
                Text("Phone: +94 11 234 5678", fontSize = 9.sp, color = Color.Gray)

                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color.Black)

                // Transaction parameters
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Date:", fontSize = 10.sp, color = Color.Gray)
                    Text(printerDate, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Invoice No:", fontSize = 10.sp, color = Color.Gray)
                    Text("INV-2026-000${record.id}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Patient ID:", fontSize = 10.sp, color = Color.Gray)
                    Text(record.patientIdStr, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Patient Client Name:", fontSize = 10.sp, color = Color.Gray)
                    Text(record.patientName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Divider(color = Color.LightGray)

                // Charges Details
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Consultation Channel Fee:", fontSize = 11.sp, color = Color.DarkGray)
                    Text("LKR " + String.format("%.2f", record.channelFee), fontSize = 11.sp, color = Color.Black)
                }
                if (record.medicinesIssuedJson.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Issued Prescriptions Pharmacy:", fontSize = 10.sp, color = Color.Gray)
                        Text(
                            text = record.medicinesIssuedJson,
                            fontSize = 10.sp,
                            color = Color.DarkGray,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Pharmacy Charges:", fontSize = 11.sp, color = Color.DarkGray)
                        Text("LKR " + String.format("%.2f", record.medicineCharges), fontSize = 11.sp, color = Color.Black)
                    }
                }

                if (record.discount > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discount (Less):", fontSize = 11.sp, color = Color.Red)
                        Text("- LKR " + String.format("%.2f", record.discount), fontSize = 11.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color.Black, thickness = 2.dp)
                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("NET TOTAL AMOUNT DUE:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                    Text("LKR " + String.format("%.2f", record.totalAmount), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = SuccessGreen)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Method: CASH/CARD - PAID", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                Text("Thank you for choosing MediClinic. Stay safe.", fontSize = 9.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))

                Divider(modifier = Modifier.padding(vertical = 12.dp))

                // Real "Print Bill button" trigger layout
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MedicalPrimary),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth().testTag("simulate_physical_print_bill")
                ) {
                    Icon(Icons.Default.CheckCircle, "Print")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Print Branded Receipt")
                }
            }
        }
    }
}


// --- Helper Checks ---
private fun isToday(millis: Long): Boolean {
    val cal1 = Calendar.getInstance()
    val cal2 = Calendar.getInstance().apply { timeInMillis = millis }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
           cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(viewModel: ClinicViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }
    var forgotStatus by remember { mutableStateOf("") }

    val authError by viewModel.authError.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9)), // Clean modern light slate bg
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Main Bento Log In Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header logo and title
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color(0xFFEFF6FF), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Medical Icon",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "CHANNELING SYSTEM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB),
                        letterSpacing = 1.5.sp
                    )

                    Text(
                        text = "MediClinic Portal",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Text(
                        text = "Enter your clinic credentials below",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    // Error warning bar
                    if (authError != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = authError ?: "",
                                    color = Color(0xFFB91C1C),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Username textfield
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Username",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                viewModel.clearAuthError()
                            },
                            placeholder = { Text("e.g. admin") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Username",
                                    tint = Color(0xFF94A3B8)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_field")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Password textfield
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Password",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                viewModel.clearAuthError()
                            },
                            placeholder = { Text("••••••••") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Password",
                                    tint = Color(0xFF94A3B8)
                                )
                            },
                            trailingIcon = {
                                val image = if (passwordVisible) Icons.Default.Check else Icons.Default.Lock
                                val description = if (passwordVisible) "Hide password" else "Show password"
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(imageVector = image, contentDescription = description)
                                }
                            },
                            visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_field")
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Login submit button
                    Button(
                        onClick = {
                            val success = viewModel.login(username, password)
                            if (success) {
                                triggerSound(viewModel, SoundType.SUCCESS)
                            } else {
                                triggerSound(viewModel, SoundType.ALERT)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_button")
                    ) {
                        Text(
                            text = "Login",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Forgot Password link
                    Text(
                        text = "Forgot Password?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2563EB),
                        modifier = Modifier
                            .clickable {
                                triggerSound(viewModel, SoundType.CLICK)
                                showForgotDialog = true
                            }
                            .padding(4.dp)
                            .testTag("forgot_password_link")
                    )
                }
            }

            // Quick Fill / Demo Credentials Bento Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        triggerSound(viewModel, SoundType.CLICK)
                        username = "admin"
                        password = "admin123"
                        viewModel.clearAuthError()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color.White, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Demo Quick fill",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Demo Access",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E40AF)
                        )
                        Text(
                            text = "Tap to pre-fill standard admin credentials.",
                            fontSize = 10.sp,
                            color = Color(0xFF2563EB)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Fill credentials",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    // Forgot Password Flow Dialog
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = {
                showForgotDialog = false
                forgotEmail = ""
                forgotStatus = ""
            },
            title = {
                Text(
                    text = "Reset Password",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your registered username or recovery email address below. We'll simulate sending a reset linkage passcode.",
                        fontSize = 13.sp,
                        color = Color(0xFF475569)
                    )
                    OutlinedTextField(
                        value = forgotEmail,
                        onValueChange = { forgotEmail = it },
                        placeholder = { Text("Username or recovery email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (forgotStatus.isNotEmpty()) {
                        Text(
                            text = forgotStatus,
                            color = Color(0xFF059669),
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (forgotEmail.isBlank()) {
                            forgotStatus = "Please fill in email or username"
                        } else {
                            forgotStatus = "Success! Recovery instructions have been sent to your registered address."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Send Instructions")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showForgotDialog = false
                        forgotEmail = ""
                        forgotStatus = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

enum class SoundType {
    CLICK, SUCCESS, ALERT, NOTIFY
}

object ClinicSoundManager {
    private var toneGenerator: android.media.ToneGenerator? = null
    
    init {
        try {
            toneGenerator = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 70)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun playClick() {
        try {
            toneGenerator?.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 40)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playSuccess() {
        try {
            toneGenerator?.startTone(android.media.ToneGenerator.TONE_PROP_ACK, 100)
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    fun playAlert() {
        try {
            toneGenerator?.startTone(android.media.ToneGenerator.TONE_PROP_NACK, 200)
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    fun playNotify() {
        try {
            toneGenerator?.startTone(android.media.ToneGenerator.TONE_SUP_CONFIRM, 120)
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }
}

fun triggerSound(viewModel: ClinicViewModel, type: SoundType) {
    if (viewModel.isSoundEnabled.value) {
        when (type) {
            SoundType.CLICK -> ClinicSoundManager.playClick()
            SoundType.SUCCESS -> ClinicSoundManager.playSuccess()
            SoundType.ALERT -> ClinicSoundManager.playAlert()
            SoundType.NOTIFY -> ClinicSoundManager.playNotify()
        }
    }
}
