package com.equilux.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiScanTest {
    @Test
    fun stringResourcesContainNoEmoji() {
        val stringsFile = File("src/main/res/values/strings.xml")
        assertTrue("strings.xml missing at ${stringsFile.absolutePath}", stringsFile.isFile)
        val bad = findEmoji(stringsFile.readText())
        assertTrue("Emoji or pictographs found in strings.xml: $bad", bad.isEmpty())
    }

    private fun findEmoji(text: String): List<String> {
        val matches = mutableListOf<String>()
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            if (isEmojiCodePoint(codePoint)) {
                matches.add("U+%04X".format(codePoint))
            }
            index += Character.charCount(codePoint)
        }
        return matches
    }

    private fun isEmojiCodePoint(codePoint: Int): Boolean =
        codePoint in 0x1F000..0x1FAFF ||
            codePoint in 0x2600..0x27BF ||
            codePoint == 0x2B50 ||
            codePoint == 0x2B55 ||
            codePoint == 0xFE0F ||
            codePoint == 0x200D
}
