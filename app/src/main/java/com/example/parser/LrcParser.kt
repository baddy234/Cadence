package com.example.parser

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val embeddedOffsetMs: Long = 0L
)

object LrcParser {
    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetRegex = Regex("""\[offset:([+-]?\d+)]""", RegexOption.IGNORE_CASE)
    private val metaTagRegex = Regex("""^\[(ti|ar|al|au|by|re|ve|length):.*]$""", RegexOption.IGNORE_CASE)

    fun parse(rawContent: String): ParsedLyrics {
        if (rawContent.isBlank()) {
            return ParsedLyrics(emptyList(), isSynced = false)
        }

        var embeddedOffsetMs = 0L
        val timedLines = mutableListOf<LyricLine>()
        val plainLines = mutableListOf<LyricLine>()

        rawContent.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val offsetMatch = offsetRegex.find(trimmed)
            if (offsetMatch != null) {
                embeddedOffsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }

            if (metaTagRegex.matches(trimmed)) {
                return@forEach
            }

            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val lyricText = timestampRegex.replace(trimmed, "").trim()
                if (lyricText.isNotEmpty()) {
                    matches.forEach { m ->
                        val minutes = m.groupValues[1].toLongOrNull() ?: 0L
                        val seconds = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracRaw = m.groupValues[3]
                        val millis = when (fracRaw.length) {
                            0 -> 0L
                            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                            else -> fracRaw.take(3).toLongOrNull() ?: 0L
                        }
                        val totalMs = minutes * 60_000L + seconds * 1_000L + millis
                        timedLines.add(LyricLine(timestampMs = totalMs, text = lyricText))
                    }
                }
            } else {
                plainLines.add(LyricLine(timestampMs = null, text = trimmed))
            }
        }

        return if (timedLines.isNotEmpty()) {
            ParsedLyrics(
                lines = timedLines.sortedBy { it.timestampMs ?: 0L },
                isSynced = true,
                embeddedOffsetMs = embeddedOffsetMs
            )
        } else {
            ParsedLyrics(
                lines = plainLines,
                isSynced = false,
                embeddedOffsetMs = 0L
            )
        }
    }

    fun findActiveLineIndex(
        lyrics: ParsedLyrics,
        positionMs: Long,
        userOffsetMs: Long = 0L
    ): Int {
        if (!lyrics.isSynced || lyrics.lines.isEmpty()) return -1
        val effectivePos = positionMs + userOffsetMs + lyrics.embeddedOffsetMs
        var low = 0
        var high = lyrics.lines.lastIndex
        var activeIndex = -1

        while (low <= high) {
            val mid = (low + high) ushr 1
            val ts = lyrics.lines[mid].timestampMs ?: Long.MAX_VALUE
            if (ts <= effectivePos) {
                activeIndex = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return activeIndex
    }
}
