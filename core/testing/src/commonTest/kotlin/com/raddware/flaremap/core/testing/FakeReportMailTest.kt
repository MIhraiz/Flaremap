package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeReportMailTest {
    /** The hook runs once the draft or file is recorded and before the answer. */
    @Test
    fun itRecordsRunsTheHookAndAnswers() = runTest {
        val mail = FakeReportMail()
        val file = MailFile("report.txt", "text")
        val draft = MailDraft("to@example.com", "subject", "body", file)
        mail.whileOpening = {
            mail.nextAnswer = if (mail.shared.isEmpty()) MailResult.NoMailApp else MailResult.NotSaved
        }

        assertEquals(MailResult.NoMailApp, mail.open(draft))
        assertEquals(MailResult.NotSaved, mail.share(file))
        assertEquals(listOf(draft), mail.drafts)
        assertEquals(listOf(file), mail.shared)
        mail.clear()
        assertEquals(1, mail.clears)
    }
}
