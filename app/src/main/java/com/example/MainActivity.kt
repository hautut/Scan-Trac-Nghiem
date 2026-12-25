package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.firebase.configureAppCheck
import com.example.overlay.ScreenScanStateHolder
import com.example.ui.screens.QuizScannerScreen
import com.example.ui.theme.KhoanhDungTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Must configure App Check with launch intent before setContent or any Firebase operation.
        configureAppCheck(this, intent)

        lifecycleScope.launch {
            ScreenScanStateHolder.closeAppEvents.collect {
                finishAndRemoveTask()
            }
        }

        enableEdgeToEdge()
        setContent {
            KhoanhDungTheme {
                QuizScannerScreen()
            }
        }
    }
}
