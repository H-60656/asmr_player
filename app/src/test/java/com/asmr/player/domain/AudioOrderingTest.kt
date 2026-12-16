package com.asmr.player.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioOrderingTest {

    @Test
    fun sortsNumberedTitlesNaturally() {
        val tracks = listOf(track("10"), track("2"), track("1"))
        assertEquals(listOf("1", "2", "10"), AudioOrdering.apply(tracks, false).map { it.title })
    }

    @Test
    fun sortsChineseNumberedTitlesNaturally() {
        val tracks = listOf(track("婉儿夫人10"), track("婉儿夫人2"), track("婉儿夫人1"))
        assertEquals(
            listOf("婉儿夫人1", "婉儿夫人2", "婉儿夫人10"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsRealMoonSuffixedTitlesNaturally() {
        val tracks = listOf(
            track("婉儿夫人7完结"),
            track("婉儿夫人1"),
            track("婉儿夫人6（会议室）"),
            track("婉儿夫人4（坐飞机）"),
            track("婉儿夫人5 跨你夜"),
            track("婉儿夫人3（温泉）"),
            track("婉儿夫人2"),
        )
        assertEquals(
            listOf("婉儿夫人1", "婉儿夫人2", "婉儿夫人3（温泉）", "婉儿夫人4（坐飞机）", "婉儿夫人5 跨你夜", "婉儿夫人6（会议室）", "婉儿夫人7完结"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsMultiSegmentNumbers() {
        val tracks = listOf(track("1-10"), track("1-2"), track("2-1"))
        assertEquals(
            listOf("1-2", "1-10", "2-1"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsChineseOrdinalTitles() {
        val tracks = listOf(track("第十二集"), track("第一集"), track("第十集"))
        assertEquals(
            listOf("第一集", "第十集", "第十二集"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun ignoresQualityNumbersInTitles() {
        val tracks = listOf(track("无损24bit 婉儿夫人10"), track("婉儿夫人1"), track("婉儿夫人2"))
        assertEquals(
            listOf("婉儿夫人1", "婉儿夫人2", "无损24bit 婉儿夫人10"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsChapterAndTrackLabelsWithoutSeparators() {
        val tracks = listOf(track("Chapter10"), track("Chapter2"), track("Chapter01"), track("Track03"))
        assertEquals(
            listOf("Chapter01", "Chapter2", "Track03", "Chapter10"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsDiscAndTrackPrefixes() {
        val tracks = listOf(track("Disc1 Track10"), track("Disc1 Track02"), track("Disc2 Track01"))
        assertEquals(
            listOf("Disc1 Track02", "Disc1 Track10", "Disc2 Track01"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsLetterNumberedTracks() {
        val tracks = listOf(track("A10"), track("B02"), track("A01"))
        assertEquals(
            listOf("A01", "B02", "A10"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsOpeningAndEndingNumberedTracks() {
        val tracks = listOf(track("ED02"), track("OP01"), track("BGM03"))
        assertEquals(
            listOf("OP01", "ED02", "BGM03"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsJapaneseCounterTitles() {
        val tracks = listOf(track("第10話"), track("第一話"), track("第2話"))
        assertEquals(
            listOf("第一話", "第2話", "第10話"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsJapaneseTrackLabels() {
        val tracks = listOf(track("トラック10"), track("トラック2"), track("トラック01"))
        assertEquals(
            listOf("トラック01", "トラック2", "トラック10"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsFullWidthJapaneseNumbers() {
        val tracks = listOf(track("トラック１０"), track("トラック２"), track("トラック０１"))
        assertEquals(
            listOf("トラック０１", "トラック２", "トラック１０"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsFullWidthLetterTracks() {
        val tracks = listOf(track("Ａ１０"), track("Ａ０１"), track("Ａ０２"))
        assertEquals(
            listOf("Ａ０１", "Ａ０２", "Ａ１０"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsJapanesePreludeAndExtras() {
        val tracks = listOf(track("特典"), track("第2話"), track("前編"), track("第1話"))
        assertEquals(
            listOf("前編", "第1話", "第2話", "特典"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun tagUsesExtendedAudioExtensions() {
        assertEquals("AAC", AudioOrdering.tag(track("no hint", url = "https://cdn/a.aac?sign=x")))
        assertEquals("AIFF", AudioOrdering.tag(track("no hint", url = "https://cdn/a.AIFF?sign=x")))
    }

    @Test
    fun doesNotTreatWordWaveAsWavQuality() {
        assertEquals("", AudioOrdering.tag(track("waves 1", url = "https://cdn/a")))
    }

    @Test
    fun sortsDateTitlesNaturally() {
        val tracks = listOf(track("2026.08.10 玩具"), track("2026.07.30 倒数"), track("2026.08.02 喉咙"))
        assertEquals(
            listOf("2026.07.30 倒数", "2026.08.02 喉咙", "2026.08.10 玩具"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun sortsPreludeAndFinaleAroundNumberedTracks() {
        val tracks = listOf(track("终章"), track("第1集"), track("序章"), track("第2集"))
        assertEquals(
            listOf("序章", "第1集", "第2集", "终章"),
            AudioOrdering.apply(tracks, false).map { it.title },
        )
    }

    @Test
    fun bestGroupKeepsChapterFoldersTogether() {
        val tracks = listOf(
            track("2", group = "FLAC", folders = listOf("第2章")),
            track("1", group = "FLAC", folders = listOf("第2章")),
            track("2", group = "FLAC", folders = listOf("第1章")),
            track("1", group = "FLAC", folders = listOf("第1章")),
        )
        assertEquals(
            listOf("1", "2", "1", "2"),
            AudioOrdering.bestGroup(tracks).map { it.title },
        )
        assertEquals(
            listOf("第1章", "第1章", "第2章", "第2章"),
            AudioOrdering.bestGroup(tracks).map { it.folders.last() },
        )
    }

    @Test
    fun keepsCodeLikeTitlesStable() {
        val tracks = listOf(track("a_x3n"), track("a_x1n"), track("b_x2n"))
        assertEquals(listOf("a_x3n", "a_x1n", "b_x2n"), AudioOrdering.apply(tracks, false).map { it.title })
    }

    @Test
    fun qualityFirstKeepsVersionsTogether() {
        val tracks = listOf(
            track("2", group = "FLAC", url = "https://cdn/a.flac"),
            track("1", group = "MP3", url = "https://cdn/a.mp3"),
            track("1", group = "FLAC", url = "https://cdn/a.flac"),
        )
        assertEquals(
            listOf("1", "2", "1"),
            AudioOrdering.apply(tracks, true).map { it.title },
        )
        assertEquals(
            listOf("FLAC", "FLAC", "MP3"),
            AudioOrdering.apply(tracks, true).map { it.versionGroup },
        )
    }

    @Test
    fun tagUsesFileExtension() {
        assertEquals("FLAC", AudioOrdering.tag(track("no hint", url = "https://cdn/a.flac?sign=x")))
    }

    @Test
    fun noSeVersionScoresLower() {
        val normal = track("normal", group = "FLAC", url = "https://cdn/a.flac")
        val noSe = track("无SE", group = "FLAC", url = "https://cdn/a.flac")
        val japaneseNoSe = track("SEなし", group = "FLAC", url = "https://cdn/a.flac")
        assertTrue(AudioOrdering.score(normal) > AudioOrdering.score(noSe))
        assertTrue(AudioOrdering.score(normal) > AudioOrdering.score(japaneseNoSe))
        assertTrue(AudioOrdering.tag(japaneseNoSe).contains("无SE"))
    }

    @Test
    fun bestGroupPicksHighestQualityVersion() {
        val tracks = listOf(
            track("1", group = "MP3", url = "https://cdn/a.mp3"),
            track("1", group = "FLAC", url = "https://cdn/a.flac"),
            track("2", group = "FLAC", url = "https://cdn/a.flac"),
        )
        assertEquals(
            listOf("1", "2"),
            AudioOrdering.bestGroup(tracks).map { it.title },
        )
    }

    private fun track(
        title: String,
        group: String = "",
        url: String = "https://cdn/a.flac",
        folders: List<String> = emptyList(),
    ): AudioTrack = AudioTrack(
        hash = "$group-$title",
        workId = 1L,
        workTitle = "work",
        title = title,
        streamUrl = url,
        downloadUrl = url,
        durationSec = 1.0,
        size = 1L,
        folders = folders,
        versionGroup = group,
    )
}
