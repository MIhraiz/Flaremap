package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Case 3: how long a save takes before it reads the text, which is when the form changes. */
internal val DRAFT_OPEN_TIME: Duration = 200.milliseconds

/** Case 4: long enough to press "Leave" while the write runs. */
internal val WRITE_TIME: Duration = 2.seconds

/** Case 5: a value takes this long per unit to write, so the larger, earlier one finishes last. */
internal val VALUE_WRITE_STEP: Duration = 100.milliseconds

/** Case 3's fake drafts. */
internal class DemoDraftRepository {
    /** Opens the draft for writing; the save reads its text after this. */
    suspend fun open() {
        delay(DRAFT_OPEN_TIME)
    }
}

/** Case 4: [Cancelled] is a write stopped before it finished, as when its caller's Store is cancelled. */
internal enum class WriteStatus { NotStarted, Running, Finished, Cancelled }

/** Case 4's fake: a write that must finish. */
internal interface DemoWriteRepository {
    val status: StateFlow<WriteStatus>

    suspend fun write()
}

/** As the sketch would: the write runs in its caller, so it stops when the caller's Store is cancelled. */
internal class SketchWriteRepository : DemoWriteRepository {
    private val work = WriteWork()
    override val status: StateFlow<WriteStatus> = work.status

    override suspend fun write() = work.run()
}

/** Gap 4's proposed fix: the write runs on the application scope and the caller awaits it (MVI-11). */
internal class CandidateWriteRepository(private val applicationScope: ApplicationScope) : DemoWriteRepository {
    private val work = WriteWork()
    override val status: StateFlow<WriteStatus> = work.status

    override suspend fun write() = applicationScope.finish { work.run() }
}

private class WriteWork {
    private val _status = MutableStateFlow(WriteStatus.NotStarted)
    val status: StateFlow<WriteStatus> = _status.asStateFlow()

    suspend fun run() {
        _status.value = WriteStatus.Running
        try {
            delay(WRITE_TIME)
            _status.value = WriteStatus.Finished
        } finally {
            if (_status.value != WriteStatus.Finished) _status.value = WriteStatus.Cancelled
        }
    }
}

/** Case 5's fake: a value with updates to subscribe to, and writes that take [VALUE_WRITE_STEP] per unit. */
internal class DemoValueRepository {
    private val _subscribers = MutableStateFlow(0)

    /** How many subscriptions to [observe] are active. */
    val subscribers: StateFlow<Int> = _subscribers.asStateFlow()

    /** Never completes; counted in [subscribers] while it is collected. */
    fun observe(): Flow<Unit> = flow {
        _subscribers.update { it + 1 }
        try {
            awaitCancellation()
        } finally {
            _subscribers.update { it - 1 }
        }
    }

    suspend fun set(value: Int) {
        delay(VALUE_WRITE_STEP * value)
    }
}
