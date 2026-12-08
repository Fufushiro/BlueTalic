package ia.ankherth.bluetalic

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItalicConverterTest {
    @Test
    fun emptyStringRemainsEmpty() {
        assertEquals("", ItalicConverter.toItalic(""))
    }

    @Test
    fun convertsAllUppercaseLettersToExpectedCodePoints() {
        val actual = codePoints(ItalicConverter.toItalic("ABCDEFGHIJKLMNOPQRSTUVWXYZ"))
        val expected = (0x1D608..0x1D621).toList().toIntArray()

        assertArrayEquals(expected, actual)
    }

    @Test
    fun convertsAllLowercaseLettersToExpectedCodePoints() {
        val actual = codePoints(ItalicConverter.toItalic("abcdefghijklmnopqrstuvwxyz"))
        val expected = (0x1D622..0x1D63B).toList().toIntArray()

        assertArrayEquals(expected, actual)
    }

    @Test
    fun lowercaseHMapsToAssignedSansSerifItalicCharacter() {
        val italicH = codePoints(ItalicConverter.toItalic("h")).single()

        // U+1D629 is assigned; unlike the serif italic block, this block has no h hole.
        // This is why the app switched styles in version 1.1.
        assertEquals(0x1D629, italicH)
        assertTrue(Character.isDefined(italicH))
    }

    @Test
    fun preservesDigitsWhitespaceAndPunctuation() {
        val text = "0123456789 !?.,;:-_()[]{}'\"/@#$%&*+=\\\t\n\r\n"

        assertEquals(text, ItalicConverter.toItalic(text))
    }

    @Test
    fun convertsOnlyLettersInMixedTextAndPreservesItsStructure() {
        val actual = codePoints(ItalicConverter.toItalic("Hello, World 123!"))
        val expected = intArrayOf(
            0x1D60F, 0x1D626, 0x1D62D, 0x1D62D, 0x1D630,
            ','.code, ' '.code,
            0x1D61E, 0x1D630, 0x1D633, 0x1D62D, 0x1D625,
            ' '.code, '1'.code, '2'.code, '3'.code, '!'.code
        )

        assertArrayEquals(expected, actual)
    }

    @Test
    fun preservesEmojisAndOtherSupplementaryCharacters() {
        val text = "\uD83D\uDE00 \uD834\uDD1E"

        assertArrayEquals(codePoints(text), codePoints(ItalicConverter.toItalic(text)))
    }

    @Test
    fun convertsLettersAroundAnEmojiWithoutCorruptingIt() {
        val actual = codePoints(ItalicConverter.toItalic("a\uD83D\uDE00b"))

        assertArrayEquals(intArrayOf(0x1D622, 0x1F600, 0x1D623), actual)
    }

    @Test
    fun preservesNonLatinAlphabets() {
        val text = "Привет Ελληνικά 日本語 العربية"

        assertEquals(text, ItalicConverter.toItalic(text))
    }

    @Test
    fun conversionIsIdempotentForAlreadyConvertedText() {
        val convertedOnce = ItalicConverter.toItalic("Hello, World 123!")

        assertEquals(convertedOnce, ItalicConverter.toItalic(convertedOnce))
    }

    @Test
    fun convertsSingleLetterAndLongTextWithoutChangingCodePointCount() {
        assertArrayEquals(intArrayOf(0x1D622), codePoints(ItalicConverter.toItalic("a")))

        val longText = "a".repeat(10_000)
        val converted = ItalicConverter.toItalic(longText)
        val convertedCodePoints = codePoints(converted)

        assertEquals(10_000, convertedCodePoints.size)
        assertTrue(convertedCodePoints.all { it == 0x1D622 })
    }

    @Test
    fun preservesUnpairedHighAndLowSurrogatesIncludingAtStringEnd() {
        val unpairedHigh = String(charArrayOf('\uD800'))
        val unpairedLow = String(charArrayOf('\uDC00'))
        val text = "a$unpairedHigh" + "b$unpairedLow"

        assertEquals(
            "\uD835\uDE22$unpairedHigh\uD835\uDE23$unpairedLow",
            ItalicConverter.toItalic(text)
        )
        assertEquals(unpairedHigh, ItalicConverter.toItalic(unpairedHigh))
        assertEquals(unpairedLow, ItalicConverter.toItalic(unpairedLow))
    }

    @Test
    fun accentedLatinLettersAreConvertedToItalicBaseAndCombiningMark() {
        val actual = codePoints(ItalicConverter.toItalic("áéíóúñüç"))
        val expected = intArrayOf(
            italicBase('a'), 0x0301,
            italicBase('e'), 0x0301,
            italicBase('i'), 0x0301,
            italicBase('o'), 0x0301,
            italicBase('u'), 0x0301,
            italicBase('n'), 0x0303,
            italicBase('u'), 0x0308,
            italicBase('c'), 0x0327
        )

        assertArrayEquals(expected, actual)
    }

    @Test
    fun convertsUppercaseAccentedLatinLetters() {
        val actual = codePoints(ItalicConverter.toItalic("ÁÉÑÜÇÅ"))
        val expected = intArrayOf(
            italicBase('A'), 0x0301,
            italicBase('E'), 0x0301,
            italicBase('N'), 0x0303,
            italicBase('U'), 0x0308,
            italicBase('C'), 0x0327,
            italicBase('A'), 0x030A
        )

        assertArrayEquals(expected, actual)
    }

    @Test
    fun composedAndDecomposedAccentedLettersHaveIdenticalOutput() {
        val composed = ItalicConverter.toItalic("á")
        val decomposed = ItalicConverter.toItalic("a\u0301")

        assertArrayEquals(codePoints(composed), codePoints(decomposed))
        assertArrayEquals(intArrayOf(italicBase('a'), 0x0301), codePoints(composed))
    }

    @Test
    fun preservesMultipleCombiningMarksInCanonicalOrder() {
        val actual = codePoints(ItalicConverter.toItalic("ǖệ"))
        val expected = intArrayOf(
            italicBase('u'), 0x0308, 0x0304,
            italicBase('e'), 0x0323, 0x0302
        )

        assertArrayEquals(expected, actual)
    }

    @Test
    fun convertsAccentsInRealisticMixedText() {
        val actual = codePoints(
            ItalicConverter.toItalic("Canción, niño, pingüino, Ángel, François, naïve, über, Việt")
        )
        val expected = ArrayList<Int>()
        fun letter(value: Char) {
            expected.add(italicBase(value))
        }
        fun accent(base: Char, vararg marks: Int) {
            letter(base)
            expected.addAll(marks.toList())
        }
        fun raw(value: String) {
            expected.addAll(codePoints(value).toList())
        }

        letter('C'); letter('a'); letter('n'); letter('c'); letter('i')
        accent('o', 0x0301); letter('n'); raw(", ")
        letter('n'); letter('i'); accent('n', 0x0303); letter('o'); raw(", ")
        letter('p'); letter('i'); letter('n'); letter('g'); accent('u', 0x0308)
        letter('i'); letter('n'); letter('o'); raw(", ")
        accent('A', 0x0301); letter('n'); letter('g'); letter('e'); letter('l'); raw(", ")
        letter('F'); letter('r'); letter('a'); letter('n'); accent('c', 0x0327)
        letter('o'); letter('i'); letter('s'); raw(", ")
        letter('n'); letter('a'); accent('i', 0x0308); letter('v'); letter('e'); raw(", ")
        accent('u', 0x0308); letter('b'); letter('e'); letter('r'); raw(", ")
        letter('V'); letter('i'); accent('e', 0x0323, 0x0302); letter('t')

        assertArrayEquals(expected.toIntArray(), actual)
    }

    @Test
    fun leavesLatinLettersWithoutSupportedCanonicalDecompositionUnchanged() {
        val text = "ßøæłđ"

        assertEquals(text, ItalicConverter.toItalic(text))
    }

    @Test
    fun leavesAccentedGreekAndCyrillicUnchanged() {
        val text = "ά й"

        assertEquals(text, ItalicConverter.toItalic(text))
    }

    @Test
    fun leavesHangulAndKanaWithDakutenExactlyUnchanged() {
        val text = "한국어 が ぱ"

        assertEquals(text, ItalicConverter.toItalic(text))
    }

    @Test
    fun doesNotConvertKelvinSignWhoseDecompositionHasNoCombiningMark() {
        val kelvinSign = "\u212A"

        assertEquals(kelvinSign, ItalicConverter.toItalic(kelvinSign))
    }

    @Test
    fun leavesStandaloneAndLeadingCombiningMarksIntact() {
        val combiningAcute = String(Character.toChars(0x0301))

        assertEquals(combiningAcute, ItalicConverter.toItalic(combiningAcute))
        assertArrayEquals(
            intArrayOf(0x0301, italicBase('a'), 0x0301),
            codePoints(ItalicConverter.toItalic("${combiningAcute}a$combiningAcute"))
        )
    }

    @Test
    fun conversionIsIdempotentForAccentedText() {
        val convertedOnce = ItalicConverter.toItalic("Canción, niño, über")

        assertEquals(convertedOnce, ItalicConverter.toItalic(convertedOnce))
    }

    @Test
    fun preservesEmojiAndUnpairedSurrogatesBesideAccentedLetters() {
        val unpairedHigh = String(charArrayOf('\uD800'))
        val unpairedLow = String(charArrayOf('\uDC00'))
        val text = "á\uD83D\uDE00ñ${unpairedHigh}ü$unpairedLow"
        val expected = intArrayOf(
            italicBase('a'), 0x0301, 0x1F600,
            italicBase('n'), 0x0303, 0xD800,
            italicBase('u'), 0x0308, 0xDC00
        )

        assertArrayEquals(expected, codePoints(ItalicConverter.toItalic(text)))
    }

    private fun italicBase(letter: Char): Int = when (letter) {
        in 'A'..'Z' -> letter.code - 'A'.code + 0x1D608
        in 'a'..'z' -> letter.code - 'a'.code + 0x1D622
        else -> error("Expected an ASCII Latin letter")
    }

    private fun codePoints(text: String): IntArray {
        val result = ArrayList<Int>()
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            result.add(codePoint)
            index += Character.charCount(codePoint)
        }
        return result.toIntArray()
    }
}
