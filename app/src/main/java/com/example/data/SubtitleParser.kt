package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

enum class SubtitleSizePreset(val label: String, val sp: Float) {
    SMALL("Küçük", 13f),
    MEDIUM("Orta", 16f),
    LARGE("Büyük", 20f),
    XLARGE("Çok Büyük", 24f)
}

enum class SubtitleBgPreset(val label: String, val alpha: Float) {
    NONE("Yok", 0f),
    SOFT("Yarı Saydam", 0.55f),
    SOLID("Koyu", 0.85f)
}

data class SubtitleStyleConfig(
    val size: SubtitleSizePreset = SubtitleSizePreset.MEDIUM,
    val background: SubtitleBgPreset = SubtitleBgPreset.SOLID
)

object SubtitleParser {
    private val timeLineRegex = Regex(
        """(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})"""
    )
    private val htmlTagRegex = Regex("<[^>]+>")

    suspend fun loadFromUri(context: Context, uri: Uri): Result<List<SubtitleCue>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Altyazı dosyası okunamadı.")
                val content = input.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                parse(content)
            }
        }

    fun parse(rawContent: String): List<SubtitleCue> {
        val cleaned = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
        val blocks = cleaned.split(Regex("\n\\s*\n"))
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
            val timeIdx = lines.indexOfFirst { timeLineRegex.containsMatchIn(it) }
            if (timeIdx == -1) continue
            val match = timeLineRegex.find(lines[timeIdx]) ?: continue

            val startMs = groupsToMs(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3],
                match.groupValues[4]
            )
            val endMs = groupsToMs(
                match.groupValues[5],
                match.groupValues[6],
                match.groupValues[7],
                match.groupValues[8]
            )
            if (endMs <= startMs) continue

            val text = lines.drop(timeIdx + 1)
                .joinToString("\n")
                .replace(htmlTagRegex, "")
                .trim()
            if (text.isNotEmpty()) {
                cues.add(SubtitleCue(startMs, endMs, text))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun groupsToMs(hRaw: String, mRaw: String, sRaw: String, msRaw: String): Long {
        val hours = hRaw.removeSuffix(":").toLongOrNull() ?: 0L
        val minutes = mRaw.toLongOrNull() ?: 0L
        val seconds = sRaw.toLongOrNull() ?: 0L
        val millis = msRaw.toLongOrNull() ?: 0L
        return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
    }

    fun findActiveCue(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? {
        if (cues.isEmpty()) return null
        var low = 0
        var high = cues.lastIndex
        while (low <= high) {
            val mid = (low + high) ushr 1
            val cue = cues[mid]
            when {
                positionMs < cue.startMs -> high = mid - 1
                positionMs > cue.endMs -> low = mid + 1
                else -> return cue
            }
        }
        return null
    }
}
