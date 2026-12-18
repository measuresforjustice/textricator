package io.mfj.textricator.extractor.pdfbox

import org.junit.Assert.*
import org.junit.Test

class TextBoxPdfTextStripperTest {
  private val stripper = TextBoxPdfTextStripper()

  private val controls: List<Int> = (0x00..0x1F) + (0x7F..0x9F)

  @Test
  fun everyControlIsEscapedToFourPrintableChars() {
    assertEquals(65, controls.size)  // pins the intended set
    for (cp in controls) {
      val out = stripper.expandNonPrintableUnicode(cp.toChar().toString())
      assertEquals("U+%04X length".format(cp), 4, out.length)
      assertTrue("U+%04X prefix".format(cp), out.startsWith("\\x"))
      assertEquals("U+%04X round-trips".format(cp), cp, out.substring(2).toInt(16))
      assertTrue("U+%04X is lowercase hex".format(cp), out == out.lowercase())
    }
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

  @Test
  fun exactlyTheJavaControlCharactersAreEscaped() {
    var escaped = 0
    for (c in Char.MIN_VALUE..Char.MAX_VALUE) {
      val s = c.toString()
      val out = stripper.expandNonPrintableUnicode(s)
      if (Character.getType(c) == Character.CONTROL.toInt()) {
        assertNotEquals("U+%04X should be escaped".format(c.code), s, out)
        escaped++
      } else {
        assertEquals("U+%04X should be untouched".format(c.code), s, out)
      }
    }
    assertEquals(65, escaped)
  }

  @Test
  fun boundaryCharactersAroundEachRange() {
    assertEquals("\\x00", stripper.expandNonPrintableUnicode("\u0000"))
    assertEquals("\\x1f", stripper.expandNonPrintableUnicode("\u001F"))
    assertEquals(" ",     stripper.expandNonPrintableUnicode("\u0020"))   // first printable
    assertEquals("~",     stripper.expandNonPrintableUnicode("\u007E"))   // just before DEL
    assertEquals("\\x7f", stripper.expandNonPrintableUnicode("\u007F"))   // DEL
    assertEquals("\\x80", stripper.expandNonPrintableUnicode("\u0080"))   // first C1
    assertEquals("\\x9f", stripper.expandNonPrintableUnicode("\u009F"))   // last C1
    assertEquals("\u00A0", stripper.expandNonPrintableUnicode("\u00A0"))  // NBSP, just after C1
  }

  @Test
  fun lineTerminatorControlsAreEscaped() {
    // The old regex used matches() with '.', which could not cross these.
    assertEquals("\\x0aa\\x0a", stripper.expandNonPrintableUnicode("\na\n"))
    assertEquals("\\x0d", stripper.expandNonPrintableUnicode("\r"))
    assertEquals("\\x85", stripper.expandNonPrintableUnicode("\u0085"))  // NEL
  }

  @Test
  fun runsAndPositionsAreHandled() {
    assertEquals("", stripper.expandNonPrintableUnicode(""))
    assertEquals("\\x01\\x02\\x7f", stripper.expandNonPrintableUnicode("\u0001\u0002\u007F"))   // adjacent
    assertEquals("\\x01abc", stripper.expandNonPrintableUnicode("\u0001abc"))                    // start
    assertEquals("abc\\x1f", stripper.expandNonPrintableUnicode("abc\u001F"))                    // end
  }

  @Test
  fun nonBmpAndLiteralEscapesAreUntouched() {
    assertEquals("\uD83D\uDE00", stripper.expandNonPrintableUnicode("\uD83D\uDE00"))    // emoji
    assertEquals("\\x1f", stripper.expandNonPrintableUnicode("\\x1f"))                   // literal text stays
  }
}
