package eu.kanade.tachiyomi.ui.reader.viewer

import android.annotation.TargetApi
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build

/**
 * Reuse the shader when settings change so Android only compiles it once per instance.
 */
@TargetApi(Build.VERSION_CODES.TIRAMISU)
internal class EinkRenderEffect {
    private val shader = RuntimeShader(EINK_SHADER)

    /** [lineStrength] is a fraction from 0 to 1. */
    fun create(gamma: Float, lineStrength: Float, inverseTone: Boolean = false): RenderEffect {
        shader.setFloatUniform("toneStrength", einkToneStrength(gamma))
        shader.setFloatUniform("shadowLimit", EINK_SHADOW_LIMIT)
        shader.setFloatUniform("highlightLimit", EINK_HIGHLIGHT_LIMIT)
        shader.setFloatUniform("midtoneBoost", einkMidtoneBoost(gamma))
        shader.setFloatUniform("inverseTone", if (inverseTone) 1f else 0f)
        shader.setFloatUniform("lineStrength", lineStrength)
        return RenderEffect.createRuntimeShaderEffect(shader, "page")
    }
}

private const val EINK_SHADER = """
uniform shader page;
uniform float toneStrength;
uniform float shadowLimit;
uniform float inverseTone;
uniform float lineStrength;
uniform float highlightLimit;
uniform float midtoneBoost;

const float3 LUMA = float3(0.2126, 0.7152, 0.0722);

float luminanceAt(float2 position) {
    half4 color = page.eval(position);
    return dot(float3(color.rgb), LUMA) + 1.0 - float(color.a);
}

float boostMidtones(float value) {
    if (midtoneBoost == 0.0 || value <= shadowLimit || value >= highlightLimit) return value;
    float rise = smoothstep(shadowLimit, $EINK_FULL_BOOST_START, value);
    float fade = 1.0 - smoothstep($EINK_FULL_BOOST_END, highlightLimit, value);
    return value - midtoneBoost * rise * fade;
}

float undoMidtoneBoost(float value) {
    if (midtoneBoost == 0.0 || value <= shadowLimit || value >= highlightLimit) return value;
    float low = value;
    float high = min(highlightLimit, value + midtoneBoost);
    for (int i = 0; i < $EINK_MIDTONE_INVERSE_STEPS; ++i) {
        float mid = (low + high) * 0.5;
        if (boostMidtones(mid) < value) low = mid;
        else high = mid;
    }
    return (low + high) * 0.5;
}

float toneScale(float3 rgb) {
    float peak = max(rgb.r, max(rgb.g, rgb.b));
    if (peak <= shadowLimit || toneStrength == 0.0) return 1.0;
    float span = 1.0 - shadowLimit;
    if (inverseTone > 0.0) {
        float t = (peak - shadowLimit) / span;
        float b = 1.0 - toneStrength * t;
        float mapped = 2.0 * t / (b + sqrt(b * b + 4.0 * toneStrength * t * t));
        return undoMidtoneBoost(shadowLimit + span * mapped) / peak;
    }
    float t = (boostMidtones(peak) - shadowLimit) / span;
    float mapped = t / (1.0 + toneStrength * t * (1.0 - t));
    return (shadowLimit + span * mapped) / peak;
}

half4 main(float2 position) {
    half4 color = page.eval(position);
    if (color.a == 0.0) return color;
    float3 rgb = clamp(float3(color.rgb) / float(color.a), 0.0, 1.0);
    float gain = 1.0;
    if (lineStrength > 0.0) {
        float center = dot(rgb, LUMA);
        float2 dx = float2(1.0, 0.0);
        float2 dy = float2(0.0, 1.0);
        float mean = 0.25 * (
            luminanceAt(position - dx) + luminanceAt(position + dx) +
            luminanceAt(position - dy) + luminanceAt(position + dy)
        );
        // Darken only the darker side of a local edge so letters keep their light gaps.
        float stroke = max(0.0, mean - center);
        float lightSurround = smoothstep(0.55, 0.83, mean);
        float midtone = smoothstep(0.35, 0.52, center) * (1.0 - smoothstep(0.90, 0.98, center));
        gain -= lineStrength * 1.4 * smoothstep(0.02, 0.16, stroke) * stroke * lightSurround * midtone / max(center, 0.001);
    }
    return half4(rgb * (toneScale(rgb) * gain * color.a), color.a);
}
"""
