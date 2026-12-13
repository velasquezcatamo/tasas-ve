package com.carlosv.tasasve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.carlosv.tasasve.ui.TasasScreen
import com.carlosv.tasasve.ui.theme.TasasVeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TasasVeTheme {
                TasasScreen()
            }
        }
    }
}
