package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.domain.Leaf
import com.kaisarnajar.muhasabah.domain.TreeShape
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.TreeColors

private const val TREE_WIDTH = 580f
private const val TREE_HEIGHT = 560f
private const val BLOSSOM_EVERY = 11

/** A tree with as many green leaves as the [progress], from 0 to 1. Without a [label] it is only decoration. */
@Composable
fun GoalTree(progress: Float, modifier: Modifier = Modifier, label: String? = null) {
    val soil = AppTheme.colors.soil
    val shown by animateFloatAsState(progress, if (AppTheme.reducedMotion) snap() else tween(500), label = "leaves")
    Spacer(
        modifier.aspectRatio(TREE_WIDTH / TREE_HEIGHT)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .drawWithCache {
                val wood = TreeShape.branches.map { b ->
                    Path().apply { moveTo(b.fromX, b.fromY); quadraticTo(b.bendX, b.bendY, b.toX, b.toY) } to Stroke(b.width, cap = StrokeCap.Round)
                }
                val ground = Path().apply {
                    moveTo(40f, 600f)
                    cubicTo(120f, 548f, 230f, 552f, 330f, 552f)
                    cubicTo(430f, 552f, 560f, 548f, 620f, 600f)
                    close()
                }
                onDrawBehind {
                    val grown = TreeShape.grown(shown)
                    scale(size.width / TREE_WIDTH, Offset.Zero) {
                        translate(-40f, -40f) {
                            drawCircle(TreeColors.moon, 250f, Offset(330f, 290f))
                            wood.forEach { (path, stroke) -> drawPath(path, TreeColors.bark, style = stroke) }
                            TreeShape.leaves.forEachIndexed { i, leaf -> drawLeaf(leaf, if (i < grown) TreeColors.leaves[leaf.shade] else TreeColors.bud) }
                            for (i in 0 until grown step BLOSSOM_EVERY) {
                                val at = TreeShape.leaves[i].let { Offset(it.x.toFloat(), it.y.toFloat()) }
                                drawCircle(TreeColors.blossom, 8f, at)
                                drawCircle(Color.White, 2.8f, at)
                            }
                            drawPath(ground, soil)
                        }
                    }
                }
            },
    )
}

private fun DrawScope.drawLeaf(leaf: Leaf, color: Color) {
    val center = Offset(leaf.x.toFloat(), leaf.y.toFloat())
    rotate(leaf.turn.toFloat(), center) {
        drawOval(color, center - Offset(leaf.rx.toFloat(), leaf.ry.toFloat()), Size(leaf.rx * 2f, leaf.ry * 2f))
    }
}

private val SPROUT_LEAVES = listOf(
    Triple(13f, 33f, -28f), Triple(31f, 29f, 28f), Triple(12f, 24f, -28f), Triple(32f, 20f, 28f), Triple(15f, 15f, -30f), Triple(22f, 8f, 90f),
)
const val GOAL_LEAVES = 6

/** The tree at the size of a list: a stem with [grown] of its [of] leaves green. */
@Composable
fun Sprout(grown: Int, modifier: Modifier = Modifier, of: Int = GOAL_LEAVES, size: Dp = 44.dp) {
    val colors = AppTheme.colors
    Canvas(modifier.size(size)) {
        scale(this.size.width / 44f, Offset.Zero) {
            drawLine(colors.quietText.copy(alpha = 0.6f), Offset(22f, 41f), Offset(22f, 13f), 2.5f, StrokeCap.Round)
            SPROUT_LEAVES.take(of).forEachIndexed { i, (x, y, turn) ->
                rotate(turn, Offset(x, y)) {
                    drawOval(if (i < grown) colors.accent else colors.quietText.copy(alpha = 0.28f), Offset(x - 8, y - 4.5f), Size(16f, 9f))
                }
            }
        }
    }
}
