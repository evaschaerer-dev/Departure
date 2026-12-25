package com.eva.abfahrt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.eva.abfahrt.ui.departures.DeparturesScreen
import com.eva.abfahrt.ui.theme.AbfahrtTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbfahrtTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DeparturesScreen(
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
