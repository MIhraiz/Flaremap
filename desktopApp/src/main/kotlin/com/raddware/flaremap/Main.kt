package com.raddware.flaremap

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() {
    startFlaremap()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Flaremap",
        ) {
            App()
        }
    }
}
