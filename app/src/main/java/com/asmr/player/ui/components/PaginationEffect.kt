package com.asmr.player.ui.components

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

@Composable
fun PaginationEffect(
    gridState: LazyGridState,
    page: Int,
    loading: Boolean,
    endReached: Boolean,
    onLoadMore: () -> Unit,
) {
    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            shouldLoadMore(info.totalItemsCount, lastVisible)
        }
    }
    LaunchedEffect(nearEnd, page, loading, endReached) {
        if (nearEnd && !loading && !endReached) onLoadMore()
    }
}

internal fun shouldLoadMore(totalItemsCount: Int, lastVisibleIndex: Int): Boolean =
    totalItemsCount > 0 && lastVisibleIndex >= totalItemsCount - 4
