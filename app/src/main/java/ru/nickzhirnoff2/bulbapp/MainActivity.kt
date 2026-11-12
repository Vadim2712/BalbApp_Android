package ru.nickzhirnoff2.bulbapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.nickzhirnoff2.bulbapp.ui.theme.BulbTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BulbTheme {
                // Placeholder root, replaced by the app navigation once screens land.
            }
        }
    }
}
