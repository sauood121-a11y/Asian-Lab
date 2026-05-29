package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.DatabaseProvider
import com.example.data.repository.ClinicRepository
import com.example.ui.ClinicAppContent
import com.example.ui.ClinicViewModel
import com.example.ui.ClinicViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 1. Initialize Database & DAOs
        val database = DatabaseProvider.getDatabase(applicationContext)
        val clinicDao = database.clinicDao()
        
        // 2. Initialize Repository
        val repository = ClinicRepository(clinicDao)
        
        // 3. Initialize ViewModels
        val factory = ClinicViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[ClinicViewModel::class.java]
        
        // 4. Enable full edge-to-edge drawing
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                ClinicAppContent(viewModel = viewModel)
            }
        }
    }
}
