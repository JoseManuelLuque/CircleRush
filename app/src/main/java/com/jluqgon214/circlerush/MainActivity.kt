package com.jluqgon214.circlerush

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jluqgon214.circlerush.ui.CircleRushApp
import com.jluqgon214.circlerush.ui.theme.CircleRushTheme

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
