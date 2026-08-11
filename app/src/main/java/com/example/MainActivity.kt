package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.BatchProcessScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.MainViewModel

enum class StudioScreenRoute {
    HOME,
    STUDIO,
    BATCH
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudioTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val mainViewModel: MainViewModel = viewModel()
    var currentScreen by remember { mutableStateOf(StudioScreenRoute.HOME) }
    var selectedBatchUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Modifier.padding(innerPadding)
        when (currentScreen) {
            StudioScreenRoute.HOME -> {
                HomeScreen(
                    viewModel = mainViewModel,
                    onNavigateToStudio = { currentScreen = StudioScreenRoute.STUDIO },
                    onNavigateToBatch = { uris ->
                        selectedBatchUris = uris
                        currentScreen = StudioScreenRoute.BATCH
                    }
                )
            }
            StudioScreenRoute.STUDIO -> {
                StudioScreen(
                    viewModel = mainViewModel,
                    onBackClick = { currentScreen = StudioScreenRoute.HOME }
                )
            }
            StudioScreenRoute.BATCH -> {
                BatchProcessScreen(
                    imageUris = selectedBatchUris,
                    viewModel = mainViewModel,
                    onBackClick = { currentScreen = StudioScreenRoute.HOME }
                )
            }
        }
    }
}
