package com.saidtudio.laporfasilitas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.saidtudio.laporfasilitas.ui.navigation.AppRoot
import com.saidtudio.laporfasilitas.ui.theme.LaporFasilitasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as LaporFasilitasApp).container
        setContent {
            LaporFasilitasTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppRoot(container = container, modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
