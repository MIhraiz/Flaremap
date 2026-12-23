package com.raddware.flaremap

import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.platform.UnlockGate
import com.raddware.flaremap.core.platform.UnlockResult
import org.koin.core.annotation.Single

/** The device's own unlock before the data's files are touched, with its reason in the app's language (ADR 0015). */
@Single
internal class StartErrorUnlock(private val gate: UnlockGate, private val languages: LanguageSource) {
    private val texts: ShellStrings.StartError get() = shellStrings(languages.language.value).startError

    suspend fun forCopy(): UnlockResult = gate.askDevice(texts.saveCopy)

    suspend fun forDelete(): UnlockResult = gate.askDevice(texts.startFresh.deleteEverything)
}
