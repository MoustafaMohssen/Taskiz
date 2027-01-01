package com.moustafa.taskiz.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The drag arithmetic, away from the screen.
 *
 * The bug he reported was "the card follows my finger but the moment it passes
 * over another task it freezes and goes back". The freeze was a composition
 * problem, but the reason nothing was ever saved is here: a target index that was
 * allowed to be -1, and a stored order that was written from a partial list. Both
 * are covered below.
 */
class ReorderTest {

    private val rowHeight = 84f

    private val ids = listOf(10L, 20L, 30L, 40L, 50L, 60L)

    @Test
    fun `dragging the first card to the last position moves it to the end`() {
        val target = Reorder.targetIndex(
            fromIndex = 0,
            travelledPx = 5 * rowHeight,
            rowHeightPx = rowHeight,
            itemCount = ids.size,
        )

        assertEquals(5, target)
        assertEquals(listOf(20L, 30L, 40L, 50L, 60L, 10L), Reorder.move(ids, 0, target))
    }

    @Test
    fun `dragging it back to the top restores the original order`() {
        val dropped = Reorder.move(ids, 0, 5)

        val target = Reorder.targetIndex(
            fromIndex = 5,
            travelledPx = -5 * rowHeight,
            rowHeightPx = rowHeight,
            itemCount = dropped.size,
        )

        assertEquals(0, target)
        assertEquals(ids, Reorder.move(dropped, 5, target))
    }

    @Test
    fun `a finger that travels past the end stops at the last slot`() {
        assertEquals(
            5,
            Reorder.targetIndex(0, travelledPx = 40 * rowHeight, rowHeightPx = rowHeight, itemCount = 6),
        )
        assertEquals(
            0,
            Reorder.targetIndex(5, travelledPx = -40 * rowHeight, rowHeightPx = rowHeight, itemCount = 6),
        )
    }

    @Test
    fun `an out of range target never throws and never changes the list`() {
        // What the old code did was add(-1) on the list, which is the crash he hit
        // when he dragged a card all the way down.
        assertEquals(ids, Reorder.move(ids, 0, -1))
        assertEquals(ids, Reorder.move(ids, -1, 3))
        assertEquals(ids, Reorder.move(ids, 9, 3))
        assertEquals(emptyList<Long>(), Reorder.move(emptyList(), 0, 2))
        assertEquals(-1, Reorder.targetIndex(-1, 100f, rowHeight, 6))
        assertEquals(-1, Reorder.targetIndex(0, 100f, rowHeight, 0))
        assertEquals(2, Reorder.targetIndex(2, 10f, 0f, 6))
    }

    @Test
    fun `the dropped order of today's tasks keeps the rest of the list in place`() {
        val all = listOf(1L, 2L, 3L, 4L)
        val moved = listOf(1L, 3L)

        assertEquals(listOf(3L, 2L, 1L, 4L), Reorder.merge(all, moved, listOf(3L, 1L)))
    }

    @Test
    fun `a drop that is not a permutation of the moved list changes nothing`() {
        val all = listOf(1L, 2L, 3L)

        assertEquals(all, Reorder.merge(all, listOf(1L, 2L), listOf(1L, 2L, 3L)))
        assertEquals(all, Reorder.merge(all, emptyList(), emptyList()))
        assertEquals(all, Reorder.merge(all, listOf(1L, 2L), listOf(2L, 9L)))
    }
}
