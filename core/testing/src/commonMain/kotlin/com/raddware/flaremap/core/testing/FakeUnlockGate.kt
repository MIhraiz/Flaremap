package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.UnlockGate
import com.raddware.flaremap.core.platform.UnlockResult

/**
 * [UnlockGate] for tests: records the reason, then answers [nextAnswer], as with App lock on, or [nextDeviceAnswer].
 * Not thread-safe.
 */
public class FakeUnlockGate : UnlockGate {
    private val recorded = mutableListOf<String>()
    private val recordedForDevice = mutableListOf<String>()

    /** What [ask] answers. */
    public var nextAnswer: UnlockResult? = UnlockResult.Unlocked

    /** What [askDevice] answers. */
    public var nextDeviceAnswer: UnlockResult = UnlockResult.Unlocked

    /** Runs while the prompt is open, before it answers: a test waits or throws here. */
    public var whileAsked: suspend () -> Unit = {}

    /** The reason of every [ask] so far, oldest first. */
    public val reasons: List<String> get() = recorded.toList()

    /** The reason of every [askDevice] so far, oldest first. */
    public val deviceReasons: List<String> get() = recordedForDevice.toList()

    override suspend fun ask(reason: String): UnlockResult? {
        recorded += reason
        whileAsked()
        return nextAnswer
    }

    override suspend fun askDevice(reason: String): UnlockResult {
        recordedForDevice += reason
        whileAsked()
        return nextDeviceAnswer
    }
}
