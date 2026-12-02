package com.echo.accessibility.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.echo.accessibility.audio.SoundCategory
import com.echo.accessibility.audio.VibrationPattern
import com.echo.accessibility.data.CategoryPreferences

@Composable
internal fun SettingsScreen(
    preferences: Map<SoundCategory, CategoryPreferences>,
    onToggle: (SoundCategory, Boolean) -> Unit,
    onSave: (SoundCategory, VibrationPattern) -> Unit,
    onPreview: (VibrationPattern) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<SoundCategory?>(null) }

    Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
    SectionTitle("Sound alerts")

    preferences.forEach { (category, settings) ->
        EchoPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CategoryIcon(category)
                Column(Modifier.weight(1f)) {
                    Text(category.title, style = MaterialTheme.typography.titleMedium)
                    Text(patternSummary(settings.pattern), color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { onToggle(category, it) },
                    modifier = Modifier.semantics { contentDescription = "${category.title} alerts" },
                )
            }
            Column {
                TextButton(
                    onClick = { onPreview(settings.pattern) },
                    modifier = Modifier.semantics { contentDescription = "Preview ${category.title} vibration" },
                ) { Text("Preview vibration") }
                TextButton(
                    onClick = { editing = category },
                    modifier = Modifier.semantics { contentDescription = "Edit ${category.title} vibration" },
                ) { Text("Edit pattern") }
            }
        }
    }

    editing?.let { category ->
        preferences[category]?.let { settings ->
            PatternDialog(
                category,
                settings.pattern,
                onPreview,
                onSave = { pattern ->
                    onSave(category, pattern)
                    editing = null
                },
                onDismiss = { editing = null },
            )
        }
    }
}

@Composable
private fun PatternDialog(
    category: SoundCategory,
    initial: VibrationPattern,
    onPreview: (VibrationPattern) -> Unit,
    onSave: (VibrationPattern) -> Unit,
    onDismiss: () -> Unit,
) {
    var pulses by rememberSaveable(category) { mutableIntStateOf(initial.pulses) }
    var pulseMs by rememberSaveable(category) { mutableIntStateOf(initial.pulseMs) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${category.title} vibration") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PatternSetting("Pulse count", pulses, VibrationPattern.PULSE_COUNTS, 1) { pulses = it }
                PatternSetting("Pulse length", pulseMs, VibrationPattern.PULSE_LENGTHS, 30, " ms") { pulseMs = it }
                TextButton(onClick = { onPreview(VibrationPattern(pulses, pulseMs)) }) { Text("Preview vibration") }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(VibrationPattern(pulses, pulseMs)) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PatternSetting(
    label: String,
    value: Int,
    range: IntRange,
    step: Int,
    unit: String = "",
    onChange: (Int) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = { onChange((value - step).coerceAtLeast(range.first)) },
                enabled = value > range.first,
                modifier = Modifier.semantics { contentDescription = "Decrease ${label.lowercase()}" },
            ) { Text("−") }
            Text("$value$unit")
            TextButton(
                onClick = { onChange((value + step).coerceAtMost(range.last)) },
                enabled = value < range.last,
                modifier = Modifier.semantics { contentDescription = "Increase ${label.lowercase()}" },
            ) { Text("+") }
        }
    }
}

private fun patternSummary(pattern: VibrationPattern): String {
    val pulseLabel = if (pattern.pulses == 1) "pulse" else "pulses"
    return "${pattern.pulses} $pulseLabel · ${pattern.pulseMs} ms each"
}
