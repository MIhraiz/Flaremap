package com.raddware.flaremap

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The manifest's launch theme draws the launch screen; the app's own theme replaces it for the window.
        setTheme(R.style.Theme_Flaremap)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            App()
        }
        holdFirstFrameUntilSettingsRead(findViewById<View>(android.R.id.content))
    }
}
