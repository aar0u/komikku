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

    EinkStepSlider(
        preference = preferences.einkGamma,
        valueRange = einkGammaTenthsRange,
        label = stringResource(KMR.strings.pref_eink_gamma),
        valueString = { einkGammaFactor(it).toString() },
    )
    EinkStepSlider(
        preference = preferences.einkLineStrength,
        valueRange = einkLineStrengthRange,
        label = stringResource(KMR.strings.pref_eink_line_thickening),
    )
}
