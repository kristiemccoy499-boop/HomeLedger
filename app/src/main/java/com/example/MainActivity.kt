package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.HomeLedgerScreen
import com.example.ui.theme.HomeLedgerTheme
import com.example.viewmodel.HomeLedgerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeLedgerTheme {
                val viewModel: HomeLedgerViewModel = viewModel()
                HomeLedgerScreen(viewModel = viewModel)
            }
        }
    }
}
