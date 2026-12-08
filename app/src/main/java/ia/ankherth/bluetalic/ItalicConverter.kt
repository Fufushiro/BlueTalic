package ia.ankherth.bluetalic

import java.text.Normalizer

object ItalicConverter {
    fun toItalic(text: String): String {
        val result = StringBuilder(text.length)
        var index = 0

        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            when {
                codePoint in 0x0041..0x005A || codePoint in 0x0061..0x007A ->
                    result.appendCodePoint(toItalicCodePoint(codePoint))
                codePoint <= 0x7F || codePoint in 0xD800..0xDFFF ->
                    result.appendCodePoint(codePoint)
                else -> appendAccentedLatinOrOriginal(result, codePoint)
            }
            index += Character.charCount(codePoint)
        }

        return result.toString()
    }

    private fun appendAccentedLatinOrOriginal(result: StringBuilder, codePoint: Int) {
        val original = String(Character.toChars(codePoint))
        val decomposed = Normalizer.normalize(original, Normalizer.Form.NFD)
        val base = decomposed.codePointAt(0)
        val marksStart = Character.charCount(base)

        if (!isAsciiLatinLetter(base) || marksStart == decomposed.length) {
            result.append(original)
            return
        }

        var index = marksStart
        while (index < decomposed.length) {
            val mark = decomposed.codePointAt(index)
            if (Character.getType(mark) != Character.NON_SPACING_MARK.toInt()) {
                result.append(original)
                return
            }
            index += Character.charCount(mark)
        }

        result.appendCodePoint(toItalicCodePoint(base))
        index = marksStart
        while (index < decomposed.length) {
            val mark = decomposed.codePointAt(index)
            result.appendCodePoint(mark)
            index += Character.charCount(mark)
        }
    }

    private fun isAsciiLatinLetter(codePoint: Int): Boolean =
        codePoint in 0x0041..0x005A || codePoint in 0x0061..0x007A

    private fun toItalicCodePoint(codePoint: Int): Int = when (codePoint) {
        in 0x0041..0x005A -> codePoint - 0x0041 + 0x1D608
        in 0x0061..0x007A -> codePoint - 0x0061 + 0x1D622
        else -> codePoint
    }

    // Letters without an NFD decomposition to an ASCII base plus non-spacing marks (for
    // example ß, ø, æ, œ, đ, ł, and ı) remain unchanged. Accented Greek and Cyrillic are
    // also untouched, and accent rendering depends on the font used by the device/app.
}
