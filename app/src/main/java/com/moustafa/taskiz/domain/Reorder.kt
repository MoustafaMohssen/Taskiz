package com.moustafa.taskiz.domain

import kotlin.math.roundToInt

/**
 * The arithmetic of dragging a card, kept out of the screen so it can be tested
 * without a gesture, a layout or a phone.
 *
 * The screen measures a drag in pixels; everything below is in list indices.
 * Both conversions clamp instead of trusting the caller: a finger that travels
 * past the end of the list, a card that was deleted mid-drag, or an empty list
 * all have to end as "nothing moved" rather than as an exception.
 */
object Reorder {

    /**
     * The slot a card dragged from [fromIndex] should land in, given how far the
     * finger has travelled. Returns -1 when there is nothing to move.
     */
    fun targetIndex(
        fromIndex: Int,
        travelledPx: Float,
        rowHeightPx: Float,
        itemCount: Int,
    ): Int {
        if (itemCount <= 0) return -1
        if (fromIndex !in 0 until itemCount) return -1
        if (rowHeightPx <= 0f) return fromIndex
        val rows = (travelledPx / rowHeightPx).roundToInt()
        return (fromIndex + rows).coerceIn(0, itemCount - 1)
    }

    /** [ids] with the item at [fromIndex] moved to [toIndex], both clamped. */
    fun move(ids: List<Long>, fromIndex: Int, toIndex: Int): List<Long> {
        if (ids.isEmpty()) return ids
        if (fromIndex !in ids.indices) return ids
        val to = toIndex.coerceIn(0, ids.lastIndex)
        if (to == fromIndex) return ids
        return ids.toMutableList().apply { add(to, removeAt(fromIndex)) }
    }

    /**
     * The full stored order after a drag inside a partial list.
     *
     * Today shows only the tasks that are due, but the order is one column over
     * every task. Writing positions 0..n-1 from the due list alone made a task
     * that is not due today collide with a visible one, which is why a reorder
     * looked saved and then came back in a different shape the next day. So the
     * moved tasks are put back into the slots they already occupied and
     * everything else keeps its place.
     */
    fun merge(allIds: List<Long>, movedIds: List<Long>, newOrder: List<Long>): List<Long> {
        if (movedIds.isEmpty() || allIds.isEmpty()) return allIds
        val moved = movedIds.toSet()
        val order = if (newOrder.size == movedIds.size && newOrder.toSet() == moved) {
            newOrder
        } else {
            movedIds
        }
        val slots = allIds.indices.filter { allIds[it] in moved }
        if (slots.size != order.size) return allIds
        val result = allIds.toMutableList()
        slots.forEachIndexed { index, slot -> result[slot] = order[index] }
        return result
    }
}
