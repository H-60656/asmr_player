package com.asmr.player.ui.screens.home

import com.asmr.player.domain.WorkItem
import java.text.Collator
import java.util.Locale

object HomeSort {

    const val RANDOM = 0
    const val LATEST = 1
    const val TITLE = 2
    const val DURATION = 3
    const val RATE = 4

    const val SUBTITLE_ALL = 0
    const val SUBTITLE_ONLY = 1
    const val SUBTITLE_NONE = 2

    data class Query(val order: String?, val descending: Boolean)

    fun subtitleQuery(filter: Int): Int? = when (filter) {
        SUBTITLE_ONLY -> 1
        else -> null
    }

    fun queryFor(mode: Int): Query = when (mode) {
        RANDOM -> Query("random", false)
        LATEST -> Query("release", true)
        TITLE -> Query("release", true)
        DURATION -> Query("release", true)
        RATE -> Query("rate_average_2dp", true)
        else -> Query("release", true)
    }

    fun visible(
        items: List<WorkItem>,
        mode: Int,
        hideNsfw: Boolean,
        recommendedIds: Set<Long>,
        subtitleFilter: Int = SUBTITLE_ALL,
        titleOf: (WorkItem) -> String = { it.title },
    ): List<WorkItem> {
        val filtered = items.filter { work ->
            (!hideNsfw || !work.nsfw) && when (subtitleFilter) {
                SUBTITLE_ONLY -> work.hasSubtitle
                SUBTITLE_NONE -> !work.hasSubtitle
                else -> true
            }
        }
        val base = filtered.filterNot { it.id in recommendedIds }
        return when (mode) {
            TITLE -> {
                val collator = Collator.getInstance(Locale.CHINA).apply {
                    strength = Collator.SECONDARY
                }
                base.sortedWith { left, right ->
                    val compared = collator.compare(titleOf(left), titleOf(right))
                    if (compared != 0) compared else left.id.compareTo(right.id)
                }
            }
            DURATION -> base.sortedWith(
                compareByDescending<WorkItem> { it.durationSec > 0 }
                    .thenByDescending { it.durationSec }
                    .thenBy { it.id },
            )
            RATE -> base.sortedWith(
                compareByDescending<WorkItem> { it.rate }
                    .thenByDescending { it.dlCount }
                    .thenBy { it.id },
            )
            LATEST -> {
                val dated = base.map { it to releaseKey(it) }
                dated.sortedWith(
                    compareByDescending<Pair<WorkItem, Int?>> { it.second != null }
                        .thenByDescending { it.second ?: 0 }
                        .thenByDescending { it.first.id },
                ).map { it.first }
            }
            else -> base
        }
    }

    private val releasePattern = Regex("""(\d{4})[-/.年](\d{1,2})[-/.月](\d{1,2})""")

    private fun releaseKey(work: WorkItem): Int? {
        val raw = work.releaseDate?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val normalized = raw.replace("日", "")
        val match = releasePattern.find(normalized) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return year * 10_000 + month * 100 + day
    }
}
