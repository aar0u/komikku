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
    fun create(gamma: Float, lineStrength: Float): RenderEffect {
        shader.setFloatUniform("gamma", gamma)
        shader.setFloatUniform("lineStrength", lineStrength)
        return RenderEffect.createRuntimeShaderEffect(shader, "page")
    }
}

private const val EINK_SHADER = """
uniform shader page;
uniform float gamma;
uniform float lineStrength;

const float3 LUMA = float3(0.2126, 0.7152, 0.0722);

float luminanceAt(float2 position) {
    half4 color = page.eval(position);
    return dot(float3(color.rgb), LUMA) + 1.0 - float(color.a);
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
    return half4(pow(rgb, float3(gamma)) * gain * color.a, color.a);
}
"""
