package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.StorageCause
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

    /** The start error's texts, with its question and its email. */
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

    /** The start error's texts (start-error draft, 2026-12-22; ADR 0015; draft wording, UI-14). */
    interface StartError {
        /** What is wrong for [cause] and what to do. */
        fun words(cause: StorageCause): StartErrorWords

        /** "Try again" while the attempt runs. */
        val tryingAgain: String

        /** The button, and the reason the device's unlock shows before the copy. */
        val saveCopy: String

        /** "Save a copy" while the copy is made. */
        val saving: String

        val updateApp: String

        /** The button that opens the question. */
        val startFreshLabel: String

        /** Under that button: what it does. */
        val startFreshHint: String

        val copySaved: String

        /** The copy's file [name], and that it is private. */
        fun copySavedLine(name: String): String

        val copyNotWritten: String

        val copyNotWrittenLine: String

        val copyNotRead: String

        val copyNotReadLine: String

        /** The device's unlock could not be shown. */
        val unlockNotConfirmed: String

        val unlockNotConfirmedLine: String

        /** The placeholder behind "Update the app". */
        val updateNotBuilt: String

        val updateNotBuiltLine: String

        /** A card's Dismiss button's spoken name. */
        val dismiss: String

        /** The question "Start fresh?". */
        val startFresh: StartFresh

        /** "Report a problem". */
        val report: ProblemEmail
    }

    /** The question "Start fresh?" (ADR 0015, decision 4). */
    interface StartFresh {
        val title: String

        /** What is deleted, and what is not. */
        val text: String

        val saveCopyFirst: String

        /** In place of that suggestion once a copy was saved. */
        val copyWasSaved: String

        /** The same while everything is deleted, which cannot be cancelled. */
        val copyWasSavedBefore: String

        /** The box that turns the delete on. */
        val understood: String

        val cancel: String

        /** The question's button, and the reason the device's unlock shows before the delete. */
        val deleteEverything: String

        /** That button while everything is deleted. */
        val deleting: String

        /** The delete could not begin. */
        val nothingDeleted: String

        val nothingDeletedLine: String

        /** The delete broke in a way nobody foresaw, so the words promise nothing. */
        val deleteBroke: String

        val deleteBrokeLine: String

        /** In place of the question: the app finishes the delete by itself (S1081). */
        val unfinishedTitle: String

        val unfinishedText: String

        /** The question's second button then, and its Close button's spoken name. */
        val close: String
    }

    /** "Report a problem": the button, its sheet and the email it shows; the email itself is in English (S523). */
    interface ProblemEmail {
        /** The button and the sheet's title. */
        val title: String

        val text: String

        val to: String

        val subject: String

        val message: String

        /** What the message does not hold. */
        val isMasked: String

        val openEmail: String

        val copy: String

        /** Copy's label once the message is copied. */
        val copied: String

        /** Copy's label when the message could not be copied. */
        val copyFailed: String

        /** The sheet's Close button's spoken name. */
        val close: String

        /** Nothing opened an email; [address] is where to send the message. */
        fun noMailApp(address: String): String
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

/** What the start error says of one cause: its [title], [what] is wrong, and [advice] on what to do. */
internal data class StartErrorWords(val title: String, val what: String, val advice: String)

/** This module's texts in [language]. */
internal fun shellStrings(language: AppLanguage): ShellStrings =
    language.pick(english = EnglishShellStrings, arabic = ArabicShellStrings)
