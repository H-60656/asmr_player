package com.asmr.player.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFiltersTest {

    private val work = WorkItem(
        id = 1L,
        title = "雨の日、耳元で囁く",
        circleName = "Crescendo",
        nsfw = true,
        releaseDate = "2025-01-01",
        durationSec = 3600.0,
        dlCount = 100,
        rate = 4.6,
        tags = listOf("耳语", "舔耳", "治愈"),
        coverPath = "",
        thumbPath = "",
        languageLabel = "日语",
        hasSubtitle = true,
    )

    @Test
    fun queryExpressionUsesUpstreamFilterSyntax() {
        val filters = SearchFilters(
            includeTags = listOf("耳语"),
            excludeTags = listOf("猎奇"),
            voiceActors = listOf("小石川うに"),
            circle = "Crescendo",
            minRating = 4.0f,
        )
        assertEquals(
            "\$tag:耳语\$ \$-tag:猎奇\$ \$va:小石川うに\$ \$circle:Crescendo\$ \$rate:4.0\$ 睡眠",
            filters.queryExpression("睡眠"),
        )
    }

    @Test
    fun blankKeywordProducesOnlyFilterExpression() {
        val filters = SearchFilters(includeTags = listOf("耳语"), subtitleOnly = true)
        assertEquals("\$tag:耳语\$", filters.queryExpression(""))
        assertEquals(2, filters.activeCount)
    }

    @Test
    fun localMatchChecksTagsCircleRatingAndSubtitle() {
        val filters = SearchFilters(
            includeTags = listOf("耳语"),
            excludeTags = listOf("猎奇"),
            circle = "crescendo",
            minRating = 4.5f,
            subtitleOnly = true,
        )
        assertTrue(filters.matches(work))
        assertFalse(filters.copy(excludeTags = listOf("舔耳")).matches(work))
        assertFalse(filters.copy(minRating = 4.8f).matches(work))
        assertFalse(filters.copy(subtitleOnly = false).copy(circle = "Other").matches(work))
    }

    @Test
    fun defaultFilterIsInactive() {
        assertFalse(SearchFilters().active)
        assertEquals(SearchOrder.RELEASE, SearchFilters().order)
    }
}
