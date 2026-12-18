package com.music.bitchord.ui.screens

/** One run of notice text; [emphasized] is bold, [highlighted] is bold on a highlight band. */
data class OptimizeNoticeSegment(
    val text: String,
    val emphasized: Boolean = false,
    val highlighted: Boolean = false,
)

data class OptimizeNoticeParagraph(val segments: List<OptimizeNoticeSegment>)

data class OptimizeNotice(
    val title: String,
    val paragraphs: List<OptimizeNoticeParagraph>,
)

/**
 * Parses `legal/liquid_glass_optimize_notice.txt`: the first non-blank line is
 * the heading, blank lines split paragraphs, and `==text==` marks a phrase that
 * is drawn bold on a highlight band. Every other character is kept verbatim.
 */
internal fun parseOptimizeNotice(raw: String): OptimizeNotice {
    val lines = raw.replace("\r\n", "\n").lines()
    val title = lines.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val body = lines.dropWhile { it.isBlank() || it.trim() == title }.joinToString("\n")
    val paragraphs = body
        .split(Regex("\\n\\s*\\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { paragraph ->
            OptimizeNoticeParagraph(parseOptimizeSegments(paragraph.replace('\n', ' ')))
        }
    return OptimizeNotice(title = title, paragraphs = paragraphs)
}

private fun parseOptimizeSegments(text: String): List<OptimizeNoticeSegment> {
    val segments = mutableListOf<OptimizeNoticeSegment>()
    var index = 0
    while (index < text.length) {
        val open = text.indexOf("==", index)
        if (open < 0) {
            if (index < text.length) segments += OptimizeNoticeSegment(text.substring(index))
            break
        }
        val close = text.indexOf("==", open + 2)
        if (close < 0) {
            segments += OptimizeNoticeSegment(text.substring(index))
            break
        }
        if (open > index) segments += OptimizeNoticeSegment(text.substring(index, open))
        val phrase = text.substring(open + 2, close)
        if (phrase.isNotEmpty()) {
            segments += OptimizeNoticeSegment(phrase, emphasized = true, highlighted = true)
        }
        index = close + 2
    }
    return segments
}

/** The plain reading of a paragraph, for tests and accessibility. */
internal fun OptimizeNoticeParagraph.plainText(): String = segments.joinToString("") { it.text }

/** Every highlighted phrase in the notice, in reading order. */
internal fun OptimizeNotice.highlightedPhrases(): List<String> =
    paragraphs.flatMap { paragraph ->
        paragraph.segments.filter { it.highlighted }.map { it.text }
    }
