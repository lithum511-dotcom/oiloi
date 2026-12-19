package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.firebase.configureAppCheck
import com.example.ui.BlueChatApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute BEFORE any Firebase service initialization or Compose ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            BlueChatApp()
        }
    }
}
