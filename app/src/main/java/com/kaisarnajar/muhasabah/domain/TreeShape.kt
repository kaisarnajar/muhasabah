package com.kaisarnajar.muhasabah.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class Leaf(val x: Int, val y: Int, val rx: Int, val ry: Int, val turn: Int, val shade: Int)

/** A bent line from one point to another. */
class Branch(val fromX: Float, val fromY: Float, val bendX: Float, val bendY: Float, val toX: Float, val toY: Float, val width: Float)

/** The website's tree: the same seed grows the same branches and leaves here. */
object TreeShape {
    val branches = mutableListOf<Branch>()

    /** In the order in which they turn green. */
    val leaves: List<Leaf>

    private val all = mutableListOf<Leaf>()
    private var state = 71L

    init {
        grow(330.0, 560.0, -PI / 2, 132.0, 25.0, 5)
        leaves = all.filter { it.y < 460 }.map { it to -it.y + random(-45.0, 45.0) }.sortedBy { it.second }.map { it.first }
    }

    fun grown(progress: Float): Int = (leaves.size * progress.coerceIn(0f, 1f)).roundToInt()

    private fun random(min: Double, max: Double): Double {
        state = state * 16807 % Int.MAX_VALUE
        return min + state.toDouble() / Int.MAX_VALUE * (max - min)
    }

    private fun addLeaf(x: Double, y: Double) {
        all += Leaf(
            x.roundToInt(), y.roundToInt(), random(9.0, 15.0).roundToInt(), random(5.0, 8.0).roundToInt(),
            random(0.0, 179.0).roundToInt(), random(0.0, 3.0).toInt(),
        )
    }

    private fun grow(x: Double, y: Double, angle: Double, length: Double, width: Double, depth: Int) {
        val endX = x + length * cos(angle)
        val endY = y + length * sin(angle)
        val bendX = (x + endX) / 2 + random(-0.12, 0.12) * length
        val bendY = (y + endY) / 2
        branches += Branch(x.toFloat(), y.toFloat(), bendX.toFloat(), bendY.toFloat(), endX.toFloat(), endY.toFloat(), width.toFloat())
        if (depth < 3) {
            addLeaf(endX, endY)
            repeat(2) { addLeaf(endX + random(-24.0, 24.0), endY + random(-22.0, 22.0)) }
            if (depth > 0) addLeaf(bendX + random(-16.0, 16.0), bendY + random(-14.0, 14.0))
        }
        if (depth == 0) return
        for (side in if (depth % 2 == 1) listOf(-1.0, 1.0) else listOf(-1.0, 0.12, 1.0)) {
            grow(endX, endY, angle + side * random(0.34, 0.56), length * random(0.7, 0.82), width * 0.64, depth - 1)
        }
    }
}
