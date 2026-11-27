package com.example.parser

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleParser {
    private val cueRangeRegex = Regex(
        """(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})"""
    )
    private val htmlTagRegex = Regex("""<[^>]+>""")

    fun parse(rawContent: String): List<SubtitleCue> {
        if (rawContent.isBlank()) return emptyList()

        val normalized = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val blocks = normalized.split(Regex("""\n\s*\n"""))
        val cues = mutableListOf<SubtitleCue>()

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            if (lines.first().startsWith("WEBVTT", ignoreCase = true) ||
                lines.first().startsWith("NOTE", ignoreCase = true) ||
                lines.first().startsWith("STYLE", ignoreCase = true)
            ) {
                continue
            }

            val timeLineIndex = lines.indexOfFirst { cueRangeRegex.containsMatchIn(it) }
            if (timeLineIndex == -1) continue

            val match = cueRangeRegex.find(lines[timeLineIndex]) ?: continue
            val startMs = parseTimeParts(
                hoursRaw = match.groupValues[1],
                minutesRaw = match.groupValues[2],
                secondsRaw = match.groupValues[3],
                millisRaw = match.groupValues[4]
            )
            val endMs = parseTimeParts(
                hoursRaw = match.groupValues[5],
                minutesRaw = match.groupValues[6],
                secondsRaw = match.groupValues[7],
                millisRaw = match.groupValues[8]
            )

            val cueText = lines
                .drop(timeLineIndex + 1)
                .joinToString("\n") { line ->
                    htmlTagRegex.replace(line, "")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&nbsp;", " ")
                        .trim()
                }
                .trim()

            if (cueText.isNotEmpty() && endMs > startMs) {
                cues.add(SubtitleCue(startMs = startMs, endMs = endMs, text = cueText))
            }
        }

        return cues.sortedBy { it.startMs }
    }

    fun findActiveCues(
        cues: List<SubtitleCue>,
        positionMs: Long,
        offsetMs: Long = 0L
    ): List<SubtitleCue> {
        if (cues.isEmpty()) return emptyList()
        val effectivePos = positionMs + offsetMs
        return cues.filter { effectivePos in it.startMs..it.endMs }
    }

    private fun parseTimeParts(
        hoursRaw: String,
        minutesRaw: String,
        secondsRaw: String,
        millisRaw: String
    ): Long {
        val hours = hoursRaw.removeSuffix(":").toLongOrNull() ?: 0L
        val minutes = minutesRaw.toLongOrNull() ?: 0L
        val seconds = secondsRaw.toLongOrNull() ?: 0L
        val millis = millisRaw.toLongOrNull() ?: 0L
        return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
    }
}
