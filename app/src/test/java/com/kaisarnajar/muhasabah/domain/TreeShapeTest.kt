package com.kaisarnajar.muhasabah.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TreeShapeTest {
    /** Read from the website's GoalTree. */
    @Test
    fun `it is the website's tree`() {
        assertEquals(129, TreeShape.branches.size)
        assertEquals(408, TreeShape.leaves.size)
        assertEquals(Leaf(534, 301, 14, 5, 103, 2), TreeShape.leaves.first())
        assertEquals(Leaf(471, 198, 14, 7, 47, 2), TreeShape.leaves[100])
        assertEquals(Leaf(367, 113, 11, 6, 100, 0), TreeShape.leaves.last())
    }

    @Test
    fun `it has as many leaves as the progress`() {
        assertEquals(0, TreeShape.grown(0f))
        assertEquals(204, TreeShape.grown(0.5f))
        assertEquals(408, TreeShape.grown(1.2f))
    }
}
