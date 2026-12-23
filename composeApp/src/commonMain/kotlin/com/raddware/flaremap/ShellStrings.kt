package com.raddware.flaremap

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.pick

/**
 * The texts of `:composeApp`: the app's name, the shell's navigation and its message and, in its [crash] part, the
 * debug crash overlay (ADR 0012, L10N-02). They are in `commonMain`, so the strings are the same in every build (S12).
 */
internal interface ShellStrings {
    /** The app's name, in Latin script in both languages (owner, ADR 0012 Q8); the desktop window's title. */
    val appName: String

    /** The Today destination. */
    val navToday: String

    /** The Illnesses destination. */
    val navIllnesses: String

    /** The Insights destination. */
    val navInsights: String

    /** The quick-log button's spoken name. */
    val quickLog: String

    /** The quick-log button's short label, on the docked rail. */
    val quickLogShort: String

    /** The toast after a first Back at the root (S15, draft wording). */
    val exitHint: String

    /** The question before a change drops an editor with unsaved changes (S995). */
    val discardTitle: String

    /** The question's text; true for a check-in or metric over the editor too, which is lost with it (S995). */
    val discardBody: String

    /** The question's answer that changes nothing. */
    val keepEditing: String

    /** The question's answer that goes on and loses what is unsaved. */
    val discard: String

    /** The question's close button's spoken name. */
    val closeQuestion: String

    /** The start error: whether anyone exists could not be read (S1004, draft wording). */
    val startDidNotLoad: String

    /** What the start error's actions are called. */
    val startError: StartError

    /** The debug crash overlay's texts. */
    val crash: Crash

    /** The offer of the last run's crash record at the start (follow-ups design F2). */
    val crashOffer: CrashOffer

    /** The toast when the offered crash record could not be deleted. */
    val crashRecordNotDeleted: String

    /** The offer of the last run's crash record (ADR 0008; F2, the body shortened to one sentence, S546). */
    interface CrashOffer {
        val title: String

        /** The body on a phone: the record is on "this phone". */
        val bodyPhone: String

        /** The body on the desktop: the record is on "this device". */
        val bodyDesktop: String

        val viewReport: String

        val dismiss: String

        /** The Close button's spoken name (S540). */
        val close: String
    }

    /** The start error's texts that its logic needs; the screen's own come with it (ADR 0015, UI-14 draft wording). */
    interface StartError {
        /** The button, and the reason the device's unlock shows before the copy. */
        val saveCopy: String

        /** The question's button, and the reason the device's unlock shows before the delete. */
        val deleteEverything: String
    }

    /** The debug crash overlay's texts (ADR 0010). */
    interface Crash {
        /** The banner's title for one crash. */
        val bannerTitle: String

        /** The banner's action that opens the record. */
        val details: String

        /** The banner's dismiss button's spoken name. */
        val dismiss: String

        /** The record's title for one crash. */
        val recordTitle: String

        /** The record's title for several crashes. */
        val recordTitleSeveral: String

        /** The record's close button's spoken name. */
        val close: String

        /** The stack trace's spoken name. */
        val trace: String

        /** Copy's label. */
        val copy: String

        /** Copy's label once the record is copied. */
        val copied: String

        /** Copy's label when the record could not be copied. */
        val copyFailed: String

        /** The banner's title for [count] crashes. */
        fun crashCount(count: Int): String

        /** How often a record came: [count] times. */
        fun repeated(count: Int): String
    }
}

/** This module's texts in [language]. */
internal fun shellStrings(language: AppLanguage): ShellStrings =
    language.pick(english = EnglishShellStrings, arabic = ArabicShellStrings)
