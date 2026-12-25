package com.example.voice

import java.text.Normalizer
import java.util.Locale

enum class VoiceCommand {
    SCAN,
    STOP_SCAN,
    CLOSE_APP
}

/**
 * Matches Vietnamese spoken command variations for:
 * - "Đáp án" / "Đáp An" -> [VoiceCommand.SCAN]
 * - "Ngừng" -> [VoiceCommand.STOP_SCAN]
 * - "Đóng" -> [VoiceCommand.CLOSE_APP]
 */
object VoiceCommandMatcher {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlnumSpaceRegex = Regex("[^a-z0-9\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    private val scanPhraseRegex = Regex("\\bdap\\s+an\\b")
    private val stopPhraseRegex = Regex("\\bngung\\b")

    private val closeDiacriticRegex = Regex("(?<!\\p{L})đóng(?!\\p{L})")
    private val closePlainWholeRegex = Regex("^(?:dong|dong\\s+(?:ung\\s+dung|app|quet|lai))$")

    fun normalize(raw: String): String {
        val replacedD = raw.replace('đ', 'd').replace('Đ', 'd')
        val decomposed = Normalizer.normalize(replacedD, Normalizer.Form.NFD)
        val stripped = combiningMarksRegex.replace(decomposed, "")
        val cleaned = nonAlnumSpaceRegex.replace(stripped.lowercase(Locale.ROOT), " ")
        return multiSpaceRegex.replace(cleaned, " ").trim()
    }

    fun matchCommand(candidates: List<String>): VoiceCommand? {
        if (candidates.isEmpty()) return null

        val normalizedPairs = candidates.map { raw ->
            raw.lowercase(Locale("vi", "VN")).trim() to normalize(raw)
        }

        if (normalizedPairs.any { (lowerRaw, normalized) ->
                normalized.isNotEmpty() && (
                    closeDiacriticRegex.containsMatchIn(lowerRaw) ||
                        closePlainWholeRegex.matches(normalized)
                    )
            }
        ) {
            return VoiceCommand.CLOSE_APP
        }

        if (normalizedPairs.any { (_, normalized) ->
                normalized.isNotEmpty() && stopPhraseRegex.containsMatchIn(normalized)
            }
        ) {
            return VoiceCommand.STOP_SCAN
        }

        if (normalizedPairs.any { (_, normalized) ->
                normalized.isNotEmpty() && scanPhraseRegex.containsMatchIn(normalized)
            }
        ) {
            return VoiceCommand.SCAN
        }

        return null
    }

    fun containsTriggerCommand(candidates: List<String>): Boolean =
        matchCommand(candidates) == VoiceCommand.SCAN
}
