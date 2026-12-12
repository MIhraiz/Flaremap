package com.raddware.flaremap

import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopWindowTitleTest {
    @BeforeTest
    fun start() {
        startTestApp()
    }

    @AfterTest
    fun stop() {
        stopKoin()
    }

    /** The window's title is the app's name, which is the same in every language (ADR 0012, Q8). */
    @Test
    fun theWindowIsTitledWithTheAppsName() {
        assertEquals(EnglishShellStrings.appName, appWindowTitle())
    }
}
