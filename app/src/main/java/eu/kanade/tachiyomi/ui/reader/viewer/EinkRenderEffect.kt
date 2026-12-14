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
        shader.setFloatUniform("toneStrength", (gamma - 1f) * EINK_TONE_STRENGTH)
        shader.setFloatUniform("shadowLimit", EINK_SHADOW_LIMIT)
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

const float3 LUMA = float3(0.2126, 0.7152, 0.0722);

float luminanceAt(float2 position) {
    half4 color = page.eval(position);
    return dot(float3(color.rgb), LUMA) + 1.0 - float(color.a);
}

float toneScale(float3 rgb) {
    float peak = max(rgb.r, max(rgb.g, rgb.b));
    if (peak <= shadowLimit || toneStrength == 0.0) return 1.0;
    float span = 1.0 - shadowLimit;
    float t = (peak - shadowLimit) / span;
    float mapped;
    if (inverseTone > 0.0) {
        float b = 1.0 - toneStrength * t;
        mapped = 2.0 * t / (b + sqrt(b * b + 4.0 * toneStrength * t * t));
    } else {
        mapped = t / (1.0 + toneStrength * t * (1.0 - t));
    }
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
        float near = min(
            min(luminanceAt(position - dx), luminanceAt(position + dx)),
            min(luminanceAt(position - dy), luminanceAt(position + dy))
        );
        float edge = max(0.0, center - near);
        gain -= lineStrength * 0.85 * smoothstep(0.08, 0.42, edge) * edge / max(center, 0.001);
    }
    return half4(rgb * (toneScale(rgb) * gain * color.a), color.a);
}
"""
