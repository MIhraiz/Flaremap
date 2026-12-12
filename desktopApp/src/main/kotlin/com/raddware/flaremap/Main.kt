package com.raddware.flaremap

import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.raddware.flaremap.core.designsystem.AppWindowDefaults
import org.jetbrains.skia.Image
import java.awt.Dimension
import java.awt.GraphicsEnvironment

private const val WINDOW_ICON = "flaremap-512.png"

fun main() {
    startFlaremap()
    val windowIcon = loadWindowIcon()
    application {
        val usable = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        val windowState = rememberWindowState(
            size = AppWindowDefaults.initialSizeWithin(usable.width, usable.height),
            position = WindowPosition.Aligned(Alignment.Center),
        )
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = appWindowTitle(),
            icon = windowIcon,
            onPreviewKeyEvent = ::handleShellShortcut,
        ) {
            val minimum = AppWindowDefaults.minimumWithin(usable.width, usable.height)
            window.minimumSize = Dimension(minimum.width, minimum.height)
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
