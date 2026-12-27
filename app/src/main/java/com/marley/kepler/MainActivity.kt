package com.marley.kepler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.marley.kepler.ui.KeplerApp
import com.marley.kepler.ui.theme.KeplerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KeplerTheme {
                KeplerApp()
            }
        }
    }
}
