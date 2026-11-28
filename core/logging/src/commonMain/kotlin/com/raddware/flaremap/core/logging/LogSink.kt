package com.raddware.flaremap.core.logging

/** Where an admitted line goes. The seam between the gate and Kermit, so the gate is tested without a file. */
internal interface LogSink {
    fun write(line: LogLine)
}
