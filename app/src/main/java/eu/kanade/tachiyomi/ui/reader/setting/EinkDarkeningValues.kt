package eu.kanade.tachiyomi.ui.reader.setting

internal val einkGammaTenthsRange = 10..60
internal val einkLineStrengthRange = 0..100

internal fun einkGammaFactor(tenths: Int): Float = tenths.coerceIn(einkGammaTenthsRange) / 10f
