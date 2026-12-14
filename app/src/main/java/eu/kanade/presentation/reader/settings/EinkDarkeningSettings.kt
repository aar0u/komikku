package eu.kanade.presentation.reader.settings

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.einkGammaFactor
import eu.kanade.tachiyomi.ui.reader.setting.einkGammaTenthsRange
import eu.kanade.tachiyomi.ui.reader.setting.einkLineStrengthRange
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun EinkDarkeningSettings(preferences: ReaderPreferences) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val enabled by preferences.einkDarkening.collectAsState()
    CheckboxItem(
        label = stringResource(KMR.strings.pref_eink_darkening),
        pref = preferences.einkDarkening,
    )
    if (!enabled) return

    val gamma by preferences.einkGamma.collectAsState()
    SliderItem(
        value = gamma.coerceIn(einkGammaTenthsRange),
        valueRange = einkGammaTenthsRange,
        steps = 0,
        label = stringResource(KMR.strings.pref_eink_gamma),
        valueString = einkGammaFactor(gamma).toString(),
        onChange = { preferences.einkGamma.set(it) },
    )
    val lineStrength by preferences.einkLineStrength.collectAsState()
    SliderItem(
        value = lineStrength.coerceIn(einkLineStrengthRange),
        valueRange = einkLineStrengthRange,
        steps = 0,
        label = stringResource(KMR.strings.pref_eink_line_thickening),
        onChange = { preferences.einkLineStrength.set(it) },
    )
}
