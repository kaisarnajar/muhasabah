package com.kaisarnajar.muhasabah.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius

/** Small gold plus signs, as behind the pages of the website. */
@Composable
fun Modifier.pattern(): Modifier {
    val color = AppTheme.colors.gold.copy(alpha = 0.09f)
    return drawWithCache {
        val step = 30.dp.toPx()
        val arm = 5.dp.toPx()
        val half = 1.dp.toPx()
        val signs = Path()
        var y = arm
        while (y < size.height + arm) {
            var x = arm
            while (x < size.width + arm) {
                signs.addRect(Rect(x - arm, y - half, x + arm, y + half))
                signs.addRect(Rect(x - half, y - arm, x + half, y - half))
                signs.addRect(Rect(x - half, y + half, x + half, y + arm))
                x += step
            }
            y += step
        }
        onDrawBehind { drawPath(signs, color) }
    }
}

/** The emerald of the website's menu and page heads. */
@Composable
fun Modifier.emerald(): Modifier = with(AppTheme.colors) {
    background(Brush.linearGradient(listOf(deepStart, deep, deepEnd))).pattern()
}

@Composable
fun Modifier.card(raised: Dp = 0.dp): Modifier = with(AppTheme.colors) {
    shadow(raised, Radius.panel).clip(Radius.panel).background(surface).border(1.dp, line, Radius.panel)
}

/** True inside a card, where the items of a list are lines and not cards of their own. */
val LocalInCard = staticCompositionLocalOf { false }

/** A part of a page on a card. [gold] draws its upper edge in gold. */
@Composable
fun Panel(modifier: Modifier = Modifier, gold: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val edge = AppTheme.colors.gold
    CompositionLocalProvider(LocalInCard provides true) {
        Column(
            modifier.fillMaxWidth().card(raised = 3.dp)
                .then(if (gold) Modifier.drawWithContent { drawContent(); drawRect(edge, Offset.Zero, Size(size.width, 3.dp.toPx())) } else Modifier)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            content = content,
        )
    }
}

/** The edge of one item of a list: a card on the page, a line inside a card. */
@Composable
fun Modifier.listItem(): Modifier = if (LocalInCard.current) underline().clip(Radius.control) else padding(vertical = 4.dp).card()

@Composable
fun Modifier.listItemPadding(vertical: Dp = 8.dp): Modifier = padding(horizontal = if (LocalInCard.current) 0.dp else 16.dp, vertical = vertical)

@Composable
fun IconTile(icon: ImageVector) {
    Box(Modifier.size(42.dp).clip(Radius.control).background(AppTheme.colors.sunken), Alignment.Center) {
        Icon(icon, null, Modifier.size(21.dp), tint = AppTheme.colors.goldText)
    }
}
