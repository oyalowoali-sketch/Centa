package dev.midnit.centa.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.midnit.centa.ui.screens.CentaHomeScreen
import dev.midnit.centa.ui.theme.CentaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CentaTheme {
                CentaHomeScreen()
            }
        }
    }
}