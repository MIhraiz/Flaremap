package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.FailureDetail
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** What the JVM throws for a library that does not load, raised by the JVM itself (ADR 0015, S1111). */
class DesktopNativeLibraryLoadTest {
    private val libraries = DesktopNativeLibraryLoad()

    @Test
    fun aLibraryThatLoadsHasNoFailure() = runTest {
        var used = 0

        assertNull(libraries.failureOf { used++ })

        assertEquals(1, used)
    }

    @Test
    fun aLibraryThatIsNotThereIsAFailure() = runTest {
        val failure = libraries.failureOf { System.loadLibrary("flaremap-has-no-such-library") }

        assertEquals("java.lang.UnsatisfiedLinkError", failure?.type)
    }

    /** As the bundled SQLite does where it has no library for the machine: its loader throws while its class starts. */
    @Test
    fun aLoaderThatThrowsIsAFailureTheFirstTimeAndEveryTimeAfter() = runTest {
        val first = libraries.failureOf { Loader.use() }
        val later = libraries.failureOf { Loader.use() }

        assertEquals(FailureDetail("java.lang.IllegalStateException", "no library for this machine"), first)
        // Its class is not there any more, and from Java 17 on the JVM names what the first use met.
        assertEquals("java.lang.ExceptionInInitializerError", later?.type)
    }

    @Test
    fun anyOtherFailureIsThrown() = runTest {
        assertFailsWith<IllegalArgumentException> {
            libraries.failureOf { throw IllegalArgumentException("not the loader") }
        }
    }

    private object Loader {
        init {
            error("no library for this machine")
        }

        fun use() = Unit
    }
}
