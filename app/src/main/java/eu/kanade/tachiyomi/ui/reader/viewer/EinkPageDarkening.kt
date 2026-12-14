package eu.kanade.tachiyomi.ui.reader.viewer

import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.einkGammaFactor
import eu.kanade.tachiyomi.ui.reader.setting.einkLineStrengthRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

internal fun View.bindEinkPageDarkening(preferences: ReaderPreferences, scope: CoroutineScope) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val darkening = EinkPageDarkening(this)
    darkening.apply(
        EinkDarkeningValues.from(preferences.einkDarkening.get(), preferences.einkGamma.get(), preferences.einkLineStrength.get()),
    )
    combine(
        preferences.einkDarkening.changes(),
        preferences.einkGamma.changes(),
        preferences.einkLineStrength.changes(),
    ) { enabled, gamma, strength -> EinkDarkeningValues.from(enabled, gamma, strength) }
        .distinctUntilChanged()
        .onEach(darkening::apply)
        .launchIn(scope)
}

private data class EinkDarkeningValues(val gamma: Float, val strength: Float) {
    companion object {
        fun from(enabled: Boolean, gammaTenths: Int, lineStrength: Int): EinkDarkeningValues = if (enabled) {
            EinkDarkeningValues(einkGammaFactor(gammaTenths), lineStrength.coerceIn(einkLineStrengthRange) / 100f)
        } else {
            EinkDarkeningValues(1f, 0f)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class EinkPageDarkening(private val viewport: View) {
    private val effect by lazy { EinkRenderEffect() }
    private var current: EinkDarkeningValues? = null

    fun apply(values: EinkDarkeningValues) {
        if (current == values) return
        current = values
        // Filter the viewport, not each page: a tall strip would need its own offscreen layer.
        viewport.setRenderEffect(
            if (values.gamma == 1f && values.strength == 0f) null else effect.create(values.gamma, values.strength),
        )
    }
}
