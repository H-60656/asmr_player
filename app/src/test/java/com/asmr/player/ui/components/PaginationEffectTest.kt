package com.asmr.player.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationEffectTest {

    @Test
    fun nearEndTriggersLoadMore() {
        assertTrue(shouldLoadMore(totalItemsCount = 20, lastVisibleIndex = 16))
    }

    @Test
    fun notNearEndDoesNotTriggerLoadMore() {
        assertFalse(shouldLoadMore(totalItemsCount = 20, lastVisibleIndex = 10))
    }

    @Test
    fun emptyListDoesNotTriggerLoadMore() {
        assertFalse(shouldLoadMore(totalItemsCount = 0, lastVisibleIndex = -1))
    }

    @Test
    fun singleItemAtStartStillTriggersFill() {
        assertTrue(shouldLoadMore(totalItemsCount = 1, lastVisibleIndex = 0))
    }
}
