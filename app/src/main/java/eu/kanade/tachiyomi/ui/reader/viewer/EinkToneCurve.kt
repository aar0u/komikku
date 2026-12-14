package eu.kanade.tachiyomi.ui.reader.viewer

internal const val EINK_SHADOW_LIMIT = 0.4f
internal const val EINK_FULL_BOOST_START = 0.75f
internal const val EINK_FULL_BOOST_END = 0.86f
internal const val EINK_HIGHLIGHT_LIMIT = 0.96f
internal const val EINK_MIDTONE_INVERSE_STEPS = 16

internal fun einkToneStrength(gamma: Float): Float = (gamma.coerceAtMost(5f) - 1f) * 0.4f

// Keep the rise shallower than the identity curve so the mapping stays invertible.
internal fun einkMidtoneBoost(gamma: Float): Float = (gamma - 5f).coerceAtLeast(0f) * 0.14f
