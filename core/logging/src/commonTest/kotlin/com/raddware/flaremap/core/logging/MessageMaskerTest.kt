package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.logging.MessageMasker.EMAIL
import com.raddware.flaremap.core.logging.MessageMasker.MAX_MESSAGE_LENGTH
import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import com.raddware.flaremap.core.logging.MessageMasker.TRUNCATED_MESSAGE_NOTE
import com.raddware.flaremap.core.logging.MessageMasker.cut
import com.raddware.flaremap.core.logging.MessageMasker.mask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class MessageMaskerTest {
    @Test
    fun aMessageWithoutEmailOrNumberIsKept() {
        assertEquals("Cannot save the entry", mask("Cannot save the entry"))
        assertEquals("", mask(""))
    }

    @Test
    fun eachRunOfAsciiDigitsBecomesOneMark() {
        assertEquals("Index $NUMBER out of bounds for length $NUMBER", mask("Index 5 out of bounds for length 12"))
        assertEquals("$NUMBER", mask("0123456789"))
    }

    @Test
    fun separatorsStayAndTheDigitsAroundThemAreMasked() {
        assertEquals("weight $NUMBER.$NUMBER kg", mask("weight 72.5 kg"))
        assertEquals("$NUMBER-$NUMBER-$NUMBER", mask("2026-11-28"))
        assertEquals("+$NUMBER ($NUMBER) $NUMBER-$NUMBER", mask("+1 (555) 123-4567"))
        assertEquals("$NUMBER,$NUMBER", mask("1,250"))
        assertEquals("$NUMBER:$NUMBER", mask("07:45"))
    }

    @Test
    fun digitsInsideWordsAreMasked() {
        assertEquals("room$NUMBER-b$NUMBER", mask("room12-b3"))
        assertEquals("${NUMBER}x${NUMBER}F", mask("0x1F"))
        assertEquals("id=$NUMBER", mask("id=42"))
    }

    @Test
    fun digitsOfOtherScriptsAreMasked() {
        assertEquals("الوزن $NUMBER", mask("الوزن ٧٢"))
        assertEquals("$NUMBER", mask("۱۲۳"))
        assertEquals("$NUMBER", mask("१२३"))
        assertEquals("$NUMBER", mask("１２３"))
    }

    @Test
    fun otherNumberCharactersAreMasked() {
        assertEquals("m$NUMBER", mask("m²"))
        assertEquals("$NUMBER cup", mask("½ cup"))
        assertEquals("chapter $NUMBER", mask("chapter Ⅻ"))
        assertEquals("$NUMBER", mask("3½"))
    }

    @Test
    fun anEmailBecomesOneMark() {
        assertEquals("No account for $EMAIL", mask("No account for jane.doe@example.com"))
        assertEquals("$EMAIL and $EMAIL", mask("a@b.co and c+tag@d.org"))
    }

    @Test
    fun punctuationTouchingAnEmailIsMaskedWithIt() {
        assertEquals("$EMAIL $EMAIL", mask("a@b.co, c@d.org."))
    }

    @Test
    fun emailsAreMaskedBeforeDigitsSoAnEmailWithDigitsIsOneMark() {
        assertEquals("to $EMAIL now", mask("to user42@mail9.example.com now"))
    }

    @Test
    fun anythingShapedLikeAnEmailIsMasked() {
        assertEquals("$EMAIL", mask("admin@localhost"))
        assertEquals("$EMAIL", mask("com.example.Entry@1f2e3d"))
        assertEquals("<$EMAIL>", mask("<jane@example.com>"))
    }

    @Test
    fun anAtSignWithoutTextOnBothSidesIsNotAnEmail() {
        assertEquals("@Composable", mask("@Composable"))
        assertEquals("user @ example", mask("user @ example"))
        assertEquals("trailing@", mask("trailing@"))
    }

    @Test
    fun aLineBreakEndsAnEmail() {
        assertEquals("$EMAIL\n$EMAIL", mask("a@b\nc@d"))
    }

    @Test
    fun maskingTwiceGivesTheSameText() {
        val once = mask("jane@example.com paid 12.50 on ٢٠٢٦-١١-٢٨ for ½ m²")

        assertEquals(once, mask(once))
        assertEquals("$EMAIL paid $NUMBER.$NUMBER on $NUMBER-$NUMBER-$NUMBER for $NUMBER m$NUMBER", once)
    }

    /** Names and other words have no reliable pattern (ADR 0008); this test pins that they are kept. */
    @Test
    fun namesAndWordsAreKept() {
        assertEquals("No person named Jane Doe", mask("No person named Jane Doe"))
    }

    /** The regular expression this scan replaced took about 11 seconds on such a token (C14 review). */
    @Test
    fun aLongTokenWithoutAnAtSignIsMaskedInLinearTime() {
        val token = "a".repeat(LONG_TOKEN)
        val start = TimeSource.Monotonic.markNow()

        val masked = mask(token)

        assertTrue(start.elapsedNow() < LINEAR_LIMIT, "took ${start.elapsedNow()}")
        assertEquals(token, masked)
    }

    @Test
    fun aLongTokenWithAtSignsIsMaskedInLinearTime() {
        val half = LONG_TOKEN / 2
        val token = "a".repeat(half) + "@" + "b".repeat(half) + "@@" + "c".repeat(half)
        val start = TimeSource.Monotonic.markNow()

        val masked = mask(token)

        assertTrue(start.elapsedNow() < LINEAR_LIMIT, "took ${start.elapsedNow()}")
        assertEquals("$EMAIL@@" + "c".repeat(half), masked)
    }

    @Test
    fun aMessageUpToTheLimitIsNotCut() {
        val message = "x".repeat(MAX_MESSAGE_LENGTH)

        assertEquals(message, cut(message))
    }

    @Test
    fun aLongerMessageIsCutWithANoteAndNeverInsideASurrogatePair() {
        assertEquals("x".repeat(MAX_MESSAGE_LENGTH) + TRUNCATED_MESSAGE_NOTE, cut("x".repeat(MAX_MESSAGE_LENGTH + 1)))

        val pairAtTheCut = "x".repeat(MAX_MESSAGE_LENGTH - 1) + "😀" + "tail"
        assertEquals("x".repeat(MAX_MESSAGE_LENGTH - 1) + TRUNCATED_MESSAGE_NOTE, cut(pairAtTheCut))
    }

    @Test
    fun aCutMessageMasksTwiceTheSame() {
        val once = mask(cut("1".repeat(MAX_MESSAGE_LENGTH * 2)))

        assertEquals("$NUMBER$TRUNCATED_MESSAGE_NOTE", once)
        assertEquals(once, mask(once))
    }

    private companion object {
        const val LONG_TOKEN = 50_000
        val LINEAR_LIMIT = 1.seconds
    }
}
