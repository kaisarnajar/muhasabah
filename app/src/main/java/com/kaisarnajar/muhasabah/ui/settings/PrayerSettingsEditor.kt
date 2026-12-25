package com.kaisarnajar.muhasabah.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.ASR_TIMINGS
import com.kaisarnajar.muhasabah.domain.CALCULATION_METHODS
import com.kaisarnajar.muhasabah.domain.toHijri
import com.kaisarnajar.muhasabah.system.findLocation
import com.kaisarnajar.muhasabah.system.placeName
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.util.Locale

/** The place, and how its prayer times and the Islamic date are worked out. The place can always be typed. */
@Composable
fun PrayerSettingsEditor(onClose: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saver = rememberSaver()
    val before = remember { container.session.session.value?.user?.settings } ?: return
    var name by rememberSaveable { mutableStateOf(before.locationName.orEmpty()) }
    var latitude by rememberSaveable { mutableStateOf(before.latitude?.toString().orEmpty()) }
    var longitude by rememberSaveable { mutableStateOf(before.longitude?.toString().orEmpty()) }
    var method by rememberSaveable { mutableIntStateOf(before.calculationMethod) }
    var asr by rememberSaveable { mutableIntStateOf(before.asrTiming) }
    var offset by rememberSaveable { mutableIntStateOf(before.hijriOffset) }
    var finding by remember { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf<String?>(null) }

    fun find() {
        finding = true
        note = null
        scope.launch {
            val found = findLocation(context)
            if (found == null) {
                note = "Your location couldn't be found. Check that location is on, or type the place below."
            } else {
                latitude = String.format(Locale.ENGLISH, "%.4f", found.latitude)
                longitude = String.format(Locale.ENGLISH, "%.4f", found.longitude)
                name = placeName(context, found.latitude, found.longitude) ?: name
            }
            finding = false
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) find() else note = "Without the permission you can still type the place below."
    }
    val moved = name != before.locationName.orEmpty() || latitude != before.latitude?.toString().orEmpty() || longitude != before.longitude?.toString().orEmpty()

    Editor("Prayer times", saver, moved || method != before.calculationMethod || asr != before.asrTiming || offset != before.hijriOffset, {
        val lat = latitude.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
        val long = longitude.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
        val problems = if (!moved) emptyList() else listOfNotNull(
            ("latitude" to "Use a number from −90 to 90.").takeIf { lat == null },
            ("longitude" to "Use a number from −180 to 180.").takeIf { long == null },
        )
        if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
        else saver.save(onClose) {
            val changes = mutableMapOf<String, JsonElement>()
            if (moved) changes["location"] = body("latitude" to lat, "longitude" to long, "locationName" to name)
            changes += body("calculationMethod" to method, "asrTiming" to asr, "hijriOffset" to offset)
            container.account.saveSettings(JsonObject(changes))
        }
    }, onClose) {
        SectionTitle("Place")
        TextButton({ permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }, enabled = !finding) {
            Icon(Icons.Rounded.MyLocation, null)
            Text(if (finding) "  Finding your location" else "  Use my location")
        }
        note?.let { QuietText(it) }
        Field(name, { name = it }, "Name of the place", keyboard = Sentences)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(latitude, { latitude = it }, "Latitude", Modifier.weight(1f), saver.problem("latitude"), hint = "12.9716")
            Field(longitude, { longitude = it }, "Longitude", Modifier.weight(1f), saver.problem("longitude"), hint = "77.5946")
        }
        SectionTitle("How times are worked out")
        ChoiceField(method, CALCULATION_METHODS.keys.toList(), { method = it }, "Calculation method") { CALCULATION_METHODS[it] ?: "Method $it" }
        ChoiceField(asr, ASR_TIMINGS.keys.toList(), { asr = it }, "Asr") { ASR_TIMINGS[it] ?: "$it" }
        SectionTitle("Islamic date")
        ChoiceField(offset, ((-2..2) + offset).distinct().sorted(), { offset = it }, "Match your moon sighting") {
            val date = container.clock.today().toHijri(it)
            "$date" + if (it == 0) "" else " (${if (it > 0) "+" else "−"}${kotlin.math.abs(it)} ${if (kotlin.math.abs(it) == 1) "day" else "days"})"
        }
    }
}
