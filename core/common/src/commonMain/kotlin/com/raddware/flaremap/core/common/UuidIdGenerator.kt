package com.raddware.flaremap.core.common

import org.koin.core.annotation.Single
import kotlin.uuid.Uuid

/** Random (version 4) UUIDs in their 36-character text form. `Uuid.random` is stable from Kotlin 2.4 (KT-02). */
@Single
internal class UuidIdGenerator : IdGenerator {
    override fun next(): String = Uuid.random().toString()
}
