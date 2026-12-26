package info.bkrs.lookup

const val MAX_QUERY = 50

fun query(text: String, start: Int = 0, end: Int = 0): String =
    (if (start == end) text else text.substring(minOf(start, end), maxOf(start, end))).trim()

fun String.tooLong() = codePointCount(0, length) > MAX_QUERY

fun hanOnly(text: String): String = buildString {
    text.codePoints().filter { Character.isIdeographic(it) }.forEach { appendCodePoint(it) }
}
