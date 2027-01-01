package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ClinicApp
import com.example.ui.ClinicViewModel
import com.example.ui.theme.ClinicDeskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ClinicViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ClinicDeskTheme(language = state.settings.language) {
                ClinicApp(viewModel = viewModel)
            }
        }
    }
}
