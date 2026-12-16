package com.asmr.player.ui.screens.home

import com.asmr.player.domain.WorkItem
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSortTest {

    private fun work(
        id: Long,
        title: String,
        duration: Double = 0.0,
        rate: Double = 0.0,
        downloads: Int = 0,
        nsfw: Boolean = false,
        subtitle: Boolean = false,
        releaseDate: String? = null,
    ): WorkItem = WorkItem(
        id = id,
        title = title,
        circleName = "",
        nsfw = nsfw,
        releaseDate = releaseDate,
        durationSec = duration,
        dlCount = downloads,
        rate = rate,
        tags = emptyList(),
        coverPath = "",
        thumbPath = "",
        languageLabel = null,
        hasSubtitle = subtitle,
    )

    @Test
    fun latestSortOrdersByReleaseDateAndSkipsHiddenAndRecommended() {
        val items = listOf(
            work(1, "a", releaseDate = "2026-01-02"),
            work(2, "b", releaseDate = "2026-01-03", nsfw = true),
            work(3, "c"),
            work(4, "d", releaseDate = "2026/1/1"),
            work(5, "e"),
        )
        val shown = HomeSort.visible(
            items = items,
            mode = HomeSort.LATEST,
            hideNsfw = true,
            recommendedIds = setOf(5),
        )
        assertEquals(listOf(1L, 4L, 3L), shown.map { it.id })
    }

    @Test
    fun latestSortSupportsChineseDateAndBreaksTieByNewerId() {
        val items = listOf(
            work(1, "a", releaseDate = "2026年1月5日"),
            work(2, "b", releaseDate = "2026-01-05"),
            work(3, "c", releaseDate = "2025-12-31"),
        )
        val shown = HomeSort.visible(items, HomeSort.LATEST, false, emptySet())
        assertEquals(listOf(2L, 1L, 3L), shown.map { it.id })
    }

    @Test
    fun titleSortUsesDisplayTitleAndStableId() {
        val items = listOf(work(2, "原文二"), work(1, "原文一"), work(3, "原文三"))
        val shown = HomeSort.visible(
            items = items,
            mode = HomeSort.TITLE,
            hideNsfw = false,
            recommendedIds = emptySet(),
            titleOf = { if (it.id == 2L) "A" else "B" },
        )
        assertEquals(listOf(2L, 1L, 3L), shown.map { it.id })
    }

    @Test
    fun durationSortPutsUnknownDurationLast() {
        val items = listOf(work(1, "a", duration = 0.0), work(2, "b", duration = 60.0), work(3, "c", duration = 30.0))
        val shown = HomeSort.visible(items, HomeSort.DURATION, false, emptySet())
        assertEquals(listOf(2L, 3L, 1L), shown.map { it.id })
    }

    @Test
    fun rateSortBreaksTieByDownloadsThenId() {
        val items = listOf(work(3, "a", rate = 4.5, downloads = 10), work(2, "b", rate = 4.5, downloads = 20), work(1, "c", rate = 3.0))
        val shown = HomeSort.visible(items, HomeSort.RATE, false, emptySet())
        assertEquals(listOf(2L, 3L, 1L), shown.map { it.id })
    }

    @Test
    fun randomSortKeepsSourceOrderAndRequestsRandomOrder() {
        val items = listOf(work(3, "c"), work(1, "a"), work(2, "b"))
        val shown = HomeSort.visible(items, HomeSort.RANDOM, false, emptySet())
        assertEquals(listOf(3L, 1L, 2L), shown.map { it.id })
        assertEquals(HomeSort.Query("random", false), HomeSort.queryFor(HomeSort.RANDOM))
        assertEquals(HomeSort.Query("rate_average_2dp", true), HomeSort.queryFor(HomeSort.RATE))
    }

    @Test
    fun subtitleQuerySendsOnlySubtitleFilterToUpstream() {
        assertEquals(null, HomeSort.subtitleQuery(HomeSort.SUBTITLE_ALL))
        assertEquals(1, HomeSort.subtitleQuery(HomeSort.SUBTITLE_ONLY))
        assertEquals(null, HomeSort.subtitleQuery(HomeSort.SUBTITLE_NONE))
    }

    @Test
    fun subtitleFilterSelectsWorksWithOrWithoutSubtitles() {
        val items = listOf(
            work(1, "a", subtitle = true),
            work(2, "b", subtitle = false),
            work(3, "c", subtitle = true),
        )
        val only = HomeSort.visible(
            items = items,
            mode = HomeSort.RANDOM,
            hideNsfw = false,
            recommendedIds = emptySet(),
            subtitleFilter = HomeSort.SUBTITLE_ONLY,
        )
        val none = HomeSort.visible(
            items = items,
            mode = HomeSort.RANDOM,
            hideNsfw = false,
            recommendedIds = emptySet(),
            subtitleFilter = HomeSort.SUBTITLE_NONE,
        )
        assertEquals(listOf(1L, 3L), only.map { it.id })
        assertEquals(listOf(2L), none.map { it.id })
    }
}
