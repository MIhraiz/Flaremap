package com.raddware.flaremap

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
        stopTestApp()
    }

    /** The window's title is the app's name, which is the same in every language (ADR 0012, Q8). */
    @Test
    fun theWindowIsTitledWithTheAppsName() {
        assertEquals(EnglishShellStrings.appName, appWindowTitle())
    }
}
