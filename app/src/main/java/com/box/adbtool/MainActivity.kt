package com.box.adbtool

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.box.adbtool.ui.BoxAdbApp
import com.box.adbtool.ui.theme.BoxAdbTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoxAdbTheme {
                BoxAdbApp()
            }
        }
    }
}
