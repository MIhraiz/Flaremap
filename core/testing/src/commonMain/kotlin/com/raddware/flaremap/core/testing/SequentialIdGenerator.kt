package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.IdGenerator

/** An [IdGenerator] for tests: `"<prefix>1"`, `"<prefix>2"` and so on, so a test knows each id in advance. */
public class SequentialIdGenerator(private val prefix: String = "id-") : IdGenerator {
    private var last = 0

    override fun next(): String {
        last++
        return "$prefix$last"
    }
}
