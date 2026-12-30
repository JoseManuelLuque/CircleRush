package com.pibardoslabs.circlerush

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pibardoslabs.circlerush.ui.CircleRushApp
import com.pibardoslabs.circlerush.ui.theme.CircleRushTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CircleRushTheme {
                CircleRushApp()
            }
        }
    }
}
