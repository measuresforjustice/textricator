package io.mfj.textricator.extractor.pdfbox

import org.junit.Assert.*
import org.junit.Test

class TextBoxPdfTextStripperTest {
    private val stripper = TextBoxPdfTextStripper()

    @Test
    fun expandsUpperC0ControlsToLiteralHex() {
        assertEquals("a\\x1fb", stripper.expandNonPrintableUnicode("a\u001Fb"))
        assertEquals("\\x1a", stripper.expandNonPrintableUnicode("\u001A"))
    }

    @Test
    fun expandsAWordMadeOnlyOfWhitespaceLikeControls() {
        // 0x1C..0x1F are whitespace per Character.isWhitespace.
        // Before the change these passed through raw, and FsmParser's isBlank() check dropped them.
        val out = stripper.expandNonPrintableUnicode("\u001C\u001D\u001E\u001F")
        assertEquals("\\x1c\\x1d\\x1e\\x1f", out)
        assertFalse(out.isBlank())
    }

    @Test
    fun expandsMixedLowAndHighControls() {
        assertEquals("\\x01x\\x1a", stripper.expandNonPrintableUnicode("\u0001x\u001A"))
    }

    @Test
    fun leavesPrintableTextUntouched() {
        assertEquals("hello world", stripper.expandNonPrintableUnicode("hello world"))
        assertEquals("a\u00A0b", stripper.expandNonPrintableUnicode("a\u00A0b"))
        assertEquals("\uD83D\uDE00", stripper.expandNonPrintableUnicode("\uD83D\uDE00")) // surrogate pair intact
    }
}