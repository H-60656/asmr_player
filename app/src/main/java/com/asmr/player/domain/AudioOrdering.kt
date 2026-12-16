package com.asmr.player.domain

object AudioOrdering {

    private val QUALITY = AudioFormats.qualityScores
    private val BOOST = listOf("高音质", "最高音效", "96k", "48k", "24bit", "32bit", "母带", "320k", "无损", "hires", "hi-res", "ロスレス", "ハイレゾ", "高音質", "最高音質")
    private val NO_SE = listOf("无se", "无 se", "無se", "無 se", "nose", "无效果", "無效果", "无音效", "無音效", "seなし", "se無し", "効果音なし", "効果音無し", "ノーse", "ノー・se", "エフェクトなし")
    private val QUALITY_TOKEN = Regex("(?i)(?<![a-z0-9])\\d{1,4}\\s*(?:kbps|khz|bit|hz|k|ch|比特|声道)(?![a-z0-9])")
    private val SEASON_EPISODE = Regex("(?i)s\\s*(\\d{1,3})\\s*e\\s*(\\d{1,4})")
    private val SERIES_TOKEN = Regex("(?i)(?:series|cd|disc|disk|ep|part|vol|シリーズ|ディスク|パート|トラック)\\s*(\\d{1,4})")
    private val LABEL_TOKEN = Regex(
        "(?i)(?<![a-z])(?:chapter|ch|scene|track|trk|section|sec|number|no|episode|ep|volume|vol|disc|disk|cd|part|file|トラック|パート|ディスク|シーン|番号|ファイル)(?![a-z])[._-]?",
    )
    private val ALPHA_TRACK = Regex("(?i)(?<![a-z0-9])(?:op|ed|bgm|[a-z])(\\d{1,3})(?![a-z0-9])")
    private val QUALITY_TOKENS = QUALITY.keys.associateWith {
        Regex("(?i)(?<![a-z0-9])" + Regex.escape(it) + "(?![a-z0-9])")
    }
    private val CHINESE_ORDINAL = Regex("第?([零〇一二三四五六七八九十百]+)(?:集|话|話|章|篇|編|轨|部|卷|巻|季|期|幕|夜|回|弾)")
    private val NUMBER = Regex("(?<![A-Za-z0-9])(\\d{1,4})(?![A-Za-z0-9])")
    private val PRELUDE = listOf("序章", "序言", "前言", "预告", "intro", "prologue", "opening", "プロローグ", "オープニング", "前編", "前篇", "上巻")
    private val FINALE = listOf("终章", "尾声", "后记", "完结感言", "ending", "finale", "エピローグ", "エンディング", "後編", "後篇", "下巻", "最終話", "最終章", "最終回", "完結編", "おまけ", "特典", "映像特典", "ボーナス")
    private val UNNUMBERED = listOf(999_998)
    private val FINALE_KEY = listOf(999_999)

    fun tag(track: AudioTrack): String {
        val text = text(track)
        val quality = extension(track).takeIf { it in QUALITY }
            ?: qualityInText(text)
        val noSe = NO_SE.any { text.contains(it) }
        return listOfNotNull(
            quality?.uppercase(),
            if (noSe) "无SE" else null,
        ).joinToString(" · ")
    }

    fun score(track: AudioTrack): Int {
        val text = text(track)
        val fileScore = QUALITY[extension(track)] ?: 0
        val textScore = qualityInText(text)?.let { QUALITY[it] } ?: 0
        var score = maxOf(fileScore, textScore)
        score += BOOST.count { text.contains(it) } * 8
        score -= NO_SE.count { text.contains(it) } * 35
        return score
    }

    fun bestGroup(tracks: List<AudioTrack>): List<AudioTrack> {
        if (tracks.isEmpty()) return tracks
        val groups = tracks.groupBy { it.versionGroup }
        val best = groups.maxByOrNull { (_, list) -> list.maxOf(::score) }?.key ?: return tracks
        return naturalOrder(groups[best].orEmpty())
    }

    fun apply(tracks: List<AudioTrack>, qualityFirst: Boolean): List<AudioTrack> {
        if (tracks.size < 2) return tracks
        if (!qualityFirst) return naturalOrder(tracks)
        return tracks.groupBy { it.versionGroup }
            .entries
            .sortedByDescending { (_, list) -> list.maxOf(::score) }
            .flatMap { (_, list) -> naturalOrder(list) }
    }

    private fun naturalOrder(tracks: List<AudioTrack>): List<AudioTrack> {
        if (tracks.none { orderKey(it) != UNNUMBERED }) return tracks
        return tracks.sortedWith { left, right ->
            val leftKey = orderKey(left)
            val rightKey = orderKey(right)
            when {
                leftKey == UNNUMBERED && rightKey == UNNUMBERED -> 0
                else -> compareKeys(leftKey, rightKey).takeIf { it != 0 } ?: compareTitle(left, right)
            }
        }
    }

    private fun compareTitle(left: AudioTrack, right: AudioTrack): Int {
        val byTitle = left.title.compareTo(right.title, ignoreCase = true)
        return if (byTitle != 0) byTitle else score(right).compareTo(score(left))
    }

    private fun compareKeys(left: List<Int>, right: List<Int>): Int {
        val size = minOf(left.size, right.size)
        for (index in 0 until size) {
            val byPart = left[index].compareTo(right[index])
            if (byPart != 0) return byPart
        }
        return left.size.compareTo(right.size)
    }

    private fun orderKey(track: AudioTrack): List<Int> {
        val folderKey = track.folders.flatMap(::numbersIn)
        val titleKey = numbersIn(track.title)
        val key = folderKey + titleKey
        if (key.isNotEmpty()) return key
        val title = track.title.lowercase()
        return when {
            PRELUDE.any { title.contains(it) } -> listOf(-1)
            FINALE.any { title.contains(it) } -> FINALE_KEY
            else -> UNNUMBERED
        }
    }

    private fun numbersIn(value: String): List<Int> {
        val base = AudioFormats.normalizeText(AudioFormats.stripAudioExtension(value).trim())
        if (base.isEmpty()) return emptyList()
        val normalized = QUALITY_TOKEN.replace(base, " ")
        val withSeason = SEASON_EPISODE.replace(normalized) { match ->
            " ${match.groupValues[1]} ${match.groupValues[2]} "
        }
        val withLabels = LABEL_TOKEN.replace(withSeason, " ")
        val withSeries = SERIES_TOKEN.replace(withLabels) { match ->
            " ${match.groupValues[1]} "
        }
        val withAlpha = ALPHA_TRACK.replace(withSeries) { match ->
            " ${match.groupValues[1]} "
        }
        val withChinese = CHINESE_ORDINAL.replace(withAlpha) { match ->
            chineseNumber(match.groupValues[1])?.let { " $it " } ?: match.value
        }
        return NUMBER.findAll(withChinese).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
    }

    private fun chineseNumber(value: String): Int? {
        var total = 0
        var current = 0
        for (char in value) {
            when (char) {
                '百' -> {
                    total += (if (current == 0) 1 else current) * 100
                    current = 0
                }
                '十' -> {
                    total += (if (current == 0) 1 else current) * 10
                    current = 0
                }
                else -> current = when (char) {
                    '零', '〇' -> 0
                    '一' -> 1
                    '二' -> 2
                    '三' -> 3
                    '四' -> 4
                    '五' -> 5
                    '六' -> 6
                    '七' -> 7
                    '八' -> 8
                    '九' -> 9
                    else -> return null
                }
            }
        }
        return total + current
    }

    private fun qualityInText(text: String): String? =
        QUALITY_TOKENS.entries
            .filter { (_, pattern) -> pattern.containsMatchIn(text) }
            .maxByOrNull { (key, _) -> QUALITY[key] ?: 0 }
            ?.key

    private fun extension(track: AudioTrack): String =
        listOf(track.streamUrl, track.downloadUrl, track.title)
            .asSequence()
            .map(AudioFormats::extensionOf)
            .firstOrNull { it in QUALITY }
            .orEmpty()

    private fun text(track: AudioTrack): String =
        AudioFormats.normalizeText((track.folders + track.title).joinToString(" ")).lowercase()
}
