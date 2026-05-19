package io.github.justmiho.droidsocks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.justmiho.droidsocks.ui.HomeScreen
import io.github.justmiho.droidsocks.ui.theme.DroidSockSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidSockSTheme {
                HomeScreen()
            }
        }
    }
}
