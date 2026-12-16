package com.asmr.player.domain

import java.util.Locale

enum class SearchOrder(val apiValue: String, val label: String) {
    RELEASE("release", "发售时间"),
    RATING("rating", "评分"),
    DL_COUNT("dl_count", "下载量"),
    CREATE_DATE("create_date", "收录时间"),
    PRICE("price", "价格"),
    RANDOM("random", "随机"),
}

data class SearchFilters(
    val includeTags: List<String> = emptyList(),
    val excludeTags: List<String> = emptyList(),
    val voiceActors: List<String> = emptyList(),
    val circle: String = "",
    val minRating: Float? = null,
    val subtitleOnly: Boolean = false,
    val order: SearchOrder = SearchOrder.RELEASE,
    val descending: Boolean = true,
) {
    val activeCount: Int
        get() = listOf(
            includeTags.isNotEmpty(),
            excludeTags.isNotEmpty(),
            voiceActors.isNotEmpty(),
            circle.isNotBlank(),
            minRating != null,
            subtitleOnly,
            order != SearchOrder.RELEASE || !descending,
        ).count { it }

    val active: Boolean
        get() = activeCount > 0

    fun queryExpression(keyword: String): String {
        val filters = buildList {
            includeTags.forEach { add("\$tag:${clean(it)}\$") }
            excludeTags.forEach { add("\$-tag:${clean(it)}\$") }
            voiceActors.forEach { add("\$va:${clean(it)}\$") }
            circle.takeIf { it.isNotBlank() }?.let { add("\$circle:${clean(it)}\$") }
            minRating?.let { add("\$rate:${String.format(Locale.US, "%.1f", it)}\$") }
            keyword.trim().takeIf { it.isNotBlank() }?.let { add(it) }
        }
        return filters.joinToString(" ")
    }

    fun matches(work: WorkItem): Boolean {
        val tags = work.tags.map { it.lowercase(Locale.ROOT) }
        if (includeTags.any { tag -> tags.none { it.contains(tag.lowercase(Locale.ROOT)) } }) return false
        if (excludeTags.any { tag -> tags.any { it.contains(tag.lowercase(Locale.ROOT)) } }) return false
        if (circle.isNotBlank() && !work.circleName.contains(circle, ignoreCase = true)) return false
        if (minRating != null && work.rate < minRating) return false
        if (subtitleOnly && !work.hasSubtitle) return false
        return true
    }

    private fun clean(value: String): String =
        value.trim().replace("\$", "").replace(":", "").replace("\n", " ").replace("\r", " ")
}
