package com.jluqgon214.circlerush

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.jluqgon214.circlerush.ui.game.GameScreen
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

@Composable
fun CircleRushApp() {
    GameScreen()
}

@Preview(showBackground = true)
@Composable
fun CircleRushAppPreview() {
    CircleRushTheme {
        CircleRushApp()
    }
}