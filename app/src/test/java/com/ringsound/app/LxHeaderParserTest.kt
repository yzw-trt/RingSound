package com.ringsound.app

import com.ringsound.app.data.LrcParser
import com.ringsound.app.data.formatDuration
import com.ringsound.app.lx.LxHeaderParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LxHeaderParserTest {
    @Test
    fun parsesStandardHeader() {
        val script = """
            /**
             * @name 野花
             * @description 测试音源
             * @version 1.2.0
             * @author pdone
             * @homepage https://example.com
             */
            const { EVENT_NAMES, request, on, send } = globalThis.lx
        """.trimIndent()
        val header = LxHeaderParser.parse(script)
        assertEquals("野花", header.name)
        assertEquals("测试音源", header.description)
        assertEquals("1.2.0", header.version)
        assertEquals("pdone", header.author)
        assertEquals("https://example.com", header.homepage)
        assertTrue(LxHeaderParser.looksLikeLxScript(script))
    }

    @Test
    fun parsesFlowerStyleShortHeader() {
        val script = """
            /**
             * @name 野花🌷
             * @version 1
             */
            (function(){ const lx = globalThis.lx })()
        """.trimIndent()
        val header = LxHeaderParser.parse(script)
        assertEquals("野花🌷", header.name)
        assertEquals("1", header.version)
        assertTrue(LxHeaderParser.looksLikeLxScript(script))
    }

    @Test
    fun rejectsPlainJavascript() {
        val script = "console.log('hello')"
        assertEquals("", LxHeaderParser.parse(script).name)
        assertFalse(LxHeaderParser.looksLikeLxScript(script))
    }

    @Test
    fun parsesLrcAndDuration() {
        val lines = LrcParser.parse("[00:01.50]第一句\n[00:04.00]第二句")
        assertEquals(2, lines.size)
        assertEquals(1500L, lines[0].timeMs)
        assertEquals("第二句", lines[1].text)
        assertEquals(0, LrcParser.lineIndex(lines, 2000))
        assertEquals(1, LrcParser.lineIndex(lines, 4000))
        assertEquals("04:12", formatDuration(252_000))
    }
}
