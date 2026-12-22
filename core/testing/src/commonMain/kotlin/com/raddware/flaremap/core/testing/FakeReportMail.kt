package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.platform.ReportMail

/** [ReportMail] for tests: records each draft and file, then answers [nextAnswer]. Not thread-safe. */
public class FakeReportMail(override val canShare: Boolean = true) : ReportMail {
    private val openedDrafts = mutableListOf<MailDraft>()
    private val sharedFiles = mutableListOf<MailFile>()

    /** What [open] and [share] answer. */
    public var nextAnswer: MailResult = MailResult.Opened

    /** Runs while the mail app or the dialog is opening, before the answer: a test waits or throws here. */
    public var whileOpening: suspend () -> Unit = {}

    /** Every draft opened so far, oldest first. */
    public val drafts: List<MailDraft> get() = openedDrafts.toList()

    /** Every file shared so far, oldest first. */
    public val shared: List<MailFile> get() = sharedFiles.toList()

    /** How many times [clear] was called. */
    public var clears: Int = 0
        private set

    override suspend fun open(draft: MailDraft): MailResult {
        openedDrafts += draft
        whileOpening()
        return nextAnswer
    }

    override suspend fun share(file: MailFile): MailResult {
        sharedFiles += file
        whileOpening()
        return nextAnswer
    }

    /** What [clear] answers: whether no report file is left. */
    public var clearAnswer: Boolean = true

    override suspend fun clear(): Boolean {
        clears++
        return clearAnswer
    }
}
