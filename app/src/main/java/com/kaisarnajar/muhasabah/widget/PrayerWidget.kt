package com.kaisarnajar.muhasabah.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.kaisarnajar.muhasabah.MainActivity
import com.kaisarnajar.muhasabah.MuhasabahApp
import com.kaisarnajar.muhasabah.domain.NextPrayer
import com.kaisarnajar.muhasabah.domain.Prayer
import com.kaisarnajar.muhasabah.domain.PrayerSchedule
import com.kaisarnajar.muhasabah.domain.PrayerStatus
import com.kaisarnajar.muhasabah.domain.formatTime
import com.kaisarnajar.muhasabah.domain.prayerStatus
import com.kaisarnajar.muhasabah.domain.toDayTimes
import com.kaisarnajar.muhasabah.ui.components.WindowShapes
import com.kaisarnajar.muhasabah.ui.theme.DarkColors
import com.kaisarnajar.muhasabah.ui.theme.LightColors
import kotlinx.coroutines.flow.first

private data class WidgetData(val signedIn: Boolean, val next: NextPrayer?, val prayers: List<PrayerStatus>?)

/** The next prayer and today's five. Nothing else of the account ever shows on the home screen. */
class PrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = load(context)
        provideContent { Content(data) }
    }

    private suspend fun load(context: Context): WidgetData {
        val app = (context.applicationContext as MuhasabahApp).container
        app.ready.first { it }
        if (app.session.session.value == null) return WidgetData(false, null, null)
        val today = app.clock.today()
        val times = app.home.prayerTimes.get()?.days?.map { it.toDayTimes() }.orEmpty()
        val day = app.home.dashboard.get()?.spiritual?.takeIf { it.date == today } ?: app.home.day(today).get()
        return WidgetData(
            true, PrayerSchedule(times).next(app.clock.now()),
            day?.let { d -> Prayer.entries.map { p -> d.habits.find { it.name == p.habit }?.prayerStatus ?: PrayerStatus.NONE } },
        )
    }

    @Composable
    private fun Content(data: WidgetData) {
        fun color(light: Color, dark: Color) = ColorProvider(day = light, night = dark)
        val text = color(LightColors.text, DarkColors.text)
        val quiet = color(LightColors.quietText, DarkColors.quietText)
        val done = data.prayers?.count { it != PrayerStatus.NONE }
        Column(
            GlanceModifier.fillMaxSize().cornerRadius(24.dp).background(color(LightColors.surface, DarkColors.surface))
                .clickable(actionStartActivity<MainActivity>()).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!data.signedIn) {
                Text("Muhasabah", style = TextStyle(text, 18.sp, FontWeight.Bold))
                Text("Open the app to sign in", style = TextStyle(quiet, 13.sp))
                return@Column
            }
            if (data.next != null) {
                Text(data.next.prayer.habit, style = TextStyle(quiet, 14.sp, FontWeight.Medium))
                Text(formatTime(data.next.at.toLocalTime()), style = TextStyle(text, 26.sp, FontWeight.Bold), maxLines = 1)
            } else {
                Text("Open the app for prayer times", style = TextStyle(quiet, 14.sp))
            }
            if (data.prayers != null) {
                Spacer(GlanceModifier.height(10.dp))
                Row(GlanceModifier.fillMaxWidth().semantics { contentDescription = "$done of 5 prayers today" }) {
                    data.prayers.forEachIndexed { i, status ->
                        if (i > 0) Spacer(GlanceModifier.width(5.dp))
                        Image(ImageProvider(windowPicture(Prayer.entries[i], status)), null, GlanceModifier.size(20.dp, 30.dp))
                    }
                }
            }
        }
    }
}

private const val PICTURE_WIDTH = 80
private const val PICTURE_HEIGHT = 120

/** The window of the app itself, as a picture: a widget can't draw. */
private fun windowPicture(prayer: Prayer, status: PrayerStatus): Bitmap {
    val image = ImageBitmap(PICTURE_WIDTH, PICTURE_HEIGHT)
    val size = Size(PICTURE_WIDTH.toFloat(), PICTURE_HEIGHT.toFloat())
    val shapes = WindowShapes(100 * size.height / size.width)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        with(shapes) {
            draw(prayer, if (status == PrayerStatus.NONE) 1f else 0f, if (status == PrayerStatus.JAMAAT) 1f else 0f, LightColors)
        }
    }
    return image.asAndroidBitmap()
}

class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()

    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        (context.applicationContext as MuhasabahApp).container.scheduleReminders()
    }
}
