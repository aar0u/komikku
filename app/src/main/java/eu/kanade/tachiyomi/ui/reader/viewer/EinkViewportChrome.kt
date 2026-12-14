package eu.kanade.tachiyomi.ui.reader.viewer

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.einkGammaFactor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

internal fun View.preserveEinkChrome() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val listener = EinkViewportChrome(Injekt.get<ReaderPreferences>())
    addOnAttachStateChangeListener(listener)
    if (isAttachedToWindow) listener.onViewAttachedToWindow(this)
}

internal fun readerColorMatrix(grayscale: Boolean, inverted: Boolean): ColorMatrix = ColorMatrix().apply {
    if (grayscale) setSaturation(0f)
    if (inverted) {
        postConcat(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class EinkViewportChrome(private val preferences: ReaderPreferences) : View.OnAttachStateChangeListener {
    private val shader by lazy { EinkRenderEffect() }
    private var job: Job? = null
    private var current: Settings? = null

    override fun onViewAttachedToWindow(view: View) {
        val scope = view.findViewTreeLifecycleOwner()?.lifecycleScope ?: return
        apply(
            view,
            settings(preferences.einkDarkening.get(), preferences.einkGamma.get(), preferences.grayscale.get(), preferences.invertedColors.get()),
        )
        job = combine(
            preferences.einkDarkening.changes(),
            preferences.einkGamma.changes(),
            preferences.grayscale.changes(),
            preferences.invertedColors.changes(),
            ::settings,
        )
            .distinctUntilChanged()
            .onEach { apply(view, it) }
            .launchIn(scope)
    }

    override fun onViewDetachedFromWindow(view: View) {
        job?.cancel()
        job = null
    }

    private fun apply(view: View, settings: Settings) {
        if (current == settings) return
        current = settings
        view.setRenderEffect(if (settings.gamma == 1f) null else compensate(settings))
    }

    private fun compensate(settings: Settings): RenderEffect {
        val inverse = shader.create(settings.gamma, 0f, inverseTone = true)
        if (!settings.grayscale && !settings.inverted) return inverse
        // Pre-compensate the eventual painted color, then undo invert so the parent paint can reapply it.
        val filter = ColorMatrixColorFilter(readerColorMatrix(settings.grayscale, settings.inverted))
        val adjusted = RenderEffect.createChainEffect(inverse, RenderEffect.createColorFilterEffect(filter))
        if (!settings.inverted) return adjusted
        val invert = ColorMatrixColorFilter(readerColorMatrix(grayscale = false, inverted = true))
        return RenderEffect.createColorFilterEffect(invert, adjusted)
    }

    private fun settings(enabled: Boolean, gamma: Int, grayscale: Boolean, inverted: Boolean): Settings {
        val factor = if (enabled) einkGammaFactor(gamma) else 1f
        return Settings(factor, factor != 1f && grayscale, factor != 1f && inverted)
    }

    private data class Settings(val gamma: Float, val grayscale: Boolean, val inverted: Boolean)
}
