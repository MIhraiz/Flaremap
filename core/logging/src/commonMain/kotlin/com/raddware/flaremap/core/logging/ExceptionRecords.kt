package com.raddware.flaremap.core.logging

/** At most this many throwables of one chain are recorded: the first and its causes. */
internal const val MAX_EXCEPTIONS: Int = 10

/** At most this many frames per throwable are recorded, so a deep recursion stays small. */
internal const val MAX_FRAMES: Int = 64

/**
 * [throwable] and its causes, each with its type, masked message and frames. A cause seen before ends the chain.
 * Suppressed exceptions are left out: they are not why the throwable was thrown. `toString()` and
 * `stackTraceToString()` are never called, because they carry the unmasked message.
 */
internal fun exceptionRecords(throwable: Throwable, frames: ThrowableFrames): List<ExceptionRecord> {
    val chain = mutableListOf<Throwable>()
    var next: Throwable? = throwable
    while (next != null && chain.size < MAX_EXCEPTIONS) {
        val current: Throwable = next
        if (chain.any { it === current }) break
        chain += current
        next = current.cause
    }
    return chain.map { exception ->
        ExceptionRecord(
            type = exception::class.qualifiedName ?: exception::class.simpleName ?: UNKNOWN_TYPE,
            message = exception.message?.let { MessageMasker.mask(MessageMasker.cut(it)) },
            frames = frames.of(exception).take(MAX_FRAMES),
        )
    }
}

private const val UNKNOWN_TYPE = "unknown"
