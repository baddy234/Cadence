package com.example

import com.example.parser.LrcParser
import com.example.parser.SubtitleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun lrcParser_extractsSyncedLinesAndFindsActiveLine() {
        val lrc = """
            [ti:Midnight Echo]
            [ar:Synth Atelier]
            [00:01.00]Shadows settle on the console
            [00:05.50][00:12.00]Indigo meters breathing in the dark
            [00:09.00]Hold the frequency
        """.trimIndent()
        val parsed = LrcParser.parse(lrc)
        assertTrue(parsed.isSynced)
        assertEquals(4, parsed.lines.size)
        assertEquals("Indigo meters breathing in the dark", parsed.lines[1].text)
        assertEquals(1, LrcParser.findActiveLineIndex(parsed, 6_000L))
        assertEquals(3, LrcParser.findActiveLineIndex(parsed, 12_500L))
    }

    @Test
    fun lrcParser_fallsBackToPlainTextWhenUntimed() {
        val plain = "First line\nSecond line"
        val parsed = LrcParser.parse(plain)
        assertFalse(parsed.isSynced)
        assertEquals(2, parsed.lines.size)
        assertEquals(-1, LrcParser.findActiveLineIndex(parsed, 1_000L))
    }

    @Test
    fun subtitleParser_parsesWebVttAndSrtCues() {
        val vtt = """
            WEBVTT

            00:01.000 --> 00:04.500
            <i>Studio</i> session active
        """.trimIndent()
        val vttCues = SubtitleParser.parse(vtt)
        assertEquals(1, vttCues.size)
        assertEquals("Studio session active", vttCues.first().text)
        assertEquals(1, SubtitleParser.findActiveCues(vttCues, 2_500L).size)
        assertEquals(0, SubtitleParser.findActiveCues(vttCues, 5_000L).size)

        val srt = """
            1
            00:00:02,000 --> 00:00:06,250
            Line one
            Line two
        """.trimIndent()
        val srtCues = SubtitleParser.parse(srt)
        assertEquals(1, srtCues.size)
        assertEquals("Line one\nLine two", srtCues.first().text)
        assertEquals(1, SubtitleParser.findActiveCues(srtCues, 4_000L).size)
    }
}
