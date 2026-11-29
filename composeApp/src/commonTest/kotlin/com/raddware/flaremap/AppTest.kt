package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.raddware.flaremap.core.common.AppDirectories
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The root as the platform entries show it, with the application's Koin started over test directories. */
class AppTest {
    @BeforeTest
    fun start() {
        assertIs<TestDirectories>(startTestApp().get<AppDirectories>())
    }

    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun rootFillsTheSpaceItIsGiven() = runComposeUiTest {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                Box(Modifier.fillMaxSize().testTag("parent")) {
                    App(Modifier.testTag("root"))
                }
            }
        }

        val root = onNodeWithTag("root").assertIsDisplayed()
        assertEquals(onNodeWithTag("parent").getBoundsInRoot(), root.getBoundsInRoot())
    }
}
