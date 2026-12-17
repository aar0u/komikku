package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import tachiyomi.core.common.preference.Preference
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.material.Slider
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun EinkStepSlider(
    preference: Preference<Int>,
    valueRange: IntRange,
    label: String,
    valueString: (Int) -> String = Int::toString,
) {
    val saved by preference.collectAsState()
    val value = saved.coerceIn(valueRange)
    val haptic = LocalHapticFeedback.current

    fun updateValue(change: (Int) -> Int) {
        val previous = preference.get()
        val next = change(previous.coerceIn(valueRange)).coerceIn(valueRange)
        if (next == previous) return
        preference.set(next)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = SettingsItemsPaddings.Horizontal,
            vertical = SettingsItemsPaddings.Vertical,
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Pill(text = valueString(value), style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            EinkStepButton("−", label, value > valueRange.first) { updateValue { it - 1 } }
            Slider(
                value = value,
                onValueChange = { target -> updateValue { target } },
                modifier = Modifier.weight(1f),
                valueRange = valueRange,
                steps = 0,
            )
            EinkStepButton("+", label, value < valueRange.last) { updateValue { it + 1 } }
        }
    }
}

@Composable
private fun EinkStepButton(symbol: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Text(
            text = symbol,
            modifier = Modifier.clearAndSetSemantics { contentDescription = "$label $symbol" },
            style = MaterialTheme.typography.titleLarge,
        )
    }
}
