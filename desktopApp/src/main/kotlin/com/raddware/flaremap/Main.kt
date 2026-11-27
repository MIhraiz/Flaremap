package com.raddware.flaremap

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.jetbrains.skia.Image

private const val WINDOW_ICON = "flaremap-512.png"

fun main() {
    startFlaremap()
    val windowIcon = loadWindowIcon()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Flaremap",
            icon = windowIcon,
        ) {
            App()
        }
    }
}

// The plated app icon from the classpath, decoded once. The Compose resources library is not on
// this module's classpath, so the image is decoded with Skia, which the desktop runtime already has.
private fun loadWindowIcon(): BitmapPainter {
    val stream = checkNotNull(ClassLoader.getSystemResourceAsStream(WINDOW_ICON)) {
        "Window icon $WINDOW_ICON is missing from the classpath"
    }
    val bytes = stream.use { it.readAllBytes() }
    return BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
}
