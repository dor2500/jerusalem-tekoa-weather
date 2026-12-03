package com.dor2500.jerusalemweather.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import com.dor2500.jerusalemweather.data.model.WeatherCondition

private const val ATMOSPHERIC_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float2 uParallax;
uniform half4 uTopColor;
uniform half4 uMidColor;
uniform half4 uAccentColor;
uniform float uRainIntensity;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / uResolution;
    float2 p = uv + uParallax * 0.06;

    half4 base = mix(uTopColor, uMidColor, smoothstep(0.0, 0.85, uv.y));

    // Drifting mountain mist / cloud layers
    float n1 = noise(float2(p.x * 3.2 + uTime * 0.04, p.y * 2.4 - uTime * 0.015));
    float n2 = noise(float2(p.x * 6.0 - uTime * 0.06, p.y * 4.5));
    float mist = smoothstep(0.35, 0.85, n1 * 0.65 + n2 * 0.35);

    // Atmospheric glow orb
    float2 orbCenter = float2(0.75 + uParallax.x * 0.08, 0.18 + uParallax.y * 0.08);
    float orbDist = distance(uv, orbCenter);
    float orb = exp(-orbDist * 3.8) * 0.45;

    half4 color = mix(base, uAccentColor, mist * 0.24 + orb);

    // Subtle rain streaks when raining
    if (uRainIntensity > 0.05) {
        float2 rainUv = float2(uv.x * 48.0 + uv.y * 6.0, uv.y * 14.0 - uTime * 2.4);
        float streak = smoothstep(0.86, 0.99, noise(rainUv));
        color += half4(0.65, 0.85, 1.0, 1.0) * streak * uRainIntensity * 0.14;
    }

    return half4(color.rgb, 1.0);
}
"""

/**
 * Full-screen atmospheric background powered by an AGSL RuntimeShader on Android 13+
 * with a smooth animated gradient fallback on older Android versions.
 */
@Composable
fun AtmosphericShaderBackground(
    condition: WeatherCondition,
    isDay: Boolean,
    parallax: Offset,
    modifier: Modifier = Modifier
) {
    val (targetTop, targetMid, targetAccent) = remember(condition, isDay) {
        when (condition) {
            WeatherCondition.CLEAR -> if (isDay) {
                Triple(Color(0xFF0C2D48), Color(0xFF145374), Color(0xFFF59E0B))
            } else {
                Triple(Color(0xFF050814), Color(0xFF0F172A), Color(0xFF38BDF8))
            }
            WeatherCondition.PARTLY_CLOUDY -> Triple(Color(0xFF0B192C), Color(0xFF1E3A5F), Color(0xFF60A5FA))
            WeatherCondition.CLOUDY -> Triple(Color(0xFF111827), Color(0xFF1F2937), Color(0xFF64748B))
            WeatherCondition.RAIN -> Triple(Color(0xFF071320), Color(0xFF132A40), Color(0xFF38BDF8))
            WeatherCondition.STORM -> Triple(Color(0xFF050A14), Color(0xFF1E1B4B), Color(0xFF818CF8))
            WeatherCondition.COLD_WIND -> Triple(Color(0xFF082032), Color(0xFF1B3B5A), Color(0xFF7DD3FC))
        }
    }

    val topColor by animateColorAsState(targetTop, tween(800), label = "topColor")
    val midColor by animateColorAsState(targetMid, tween(800), label = "midColor")
    val accentColor by animateColorAsState(targetAccent, tween(800), label = "accentColor")

    val infinite = rememberInfiniteTransition(label = "shaderTime")
    val time by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 100_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "uTime"
    )

    val rainIntensity = when (condition) {
        WeatherCondition.RAIN -> 0.7f
        WeatherCondition.STORM -> 1.0f
        else -> 0.0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AgslShaderCanvas(
            topColor = topColor,
            midColor = midColor,
            accentColor = accentColor,
            time = time,
            parallax = parallax,
            rainIntensity = rainIntensity,
            modifier = modifier
        )
    } else {
        FallbackGradientCanvas(
            topColor = topColor,
            midColor = midColor,
            accentColor = accentColor,
            parallax = parallax,
            modifier = modifier
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslShaderCanvas(
    topColor: Color,
    midColor: Color,
    accentColor: Color,
    time: Float,
    parallax: Offset,
    rainIntensity: Float,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(ATMOSPHERIC_AGSL) }

    Canvas(modifier = modifier.fillMaxSize()) {
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", time)
        shader.setFloatUniform("uParallax", parallax.x, parallax.y)
        shader.setFloatUniform("uTopColor", topColor.red, topColor.green, topColor.blue, 1f)
        shader.setFloatUniform("uMidColor", midColor.red, midColor.green, midColor.blue, 1f)
        shader.setFloatUniform("uAccentColor", accentColor.red, accentColor.green, accentColor.blue, 1f)
        shader.setFloatUniform("uRainIntensity", rainIntensity)

        drawRect(brush = ShaderBrush(shader))
    }
}

@Composable
private fun FallbackGradientCanvas(
    topColor: Color,
    midColor: Color,
    accentColor: Color,
    parallax: Offset,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, midColor, topColor)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(
                    size.width * (0.75f + parallax.x * 0.08f),
                    size.height * (0.2f + parallax.y * 0.08f)
                ),
                radius = size.minDimension * 0.65f
            )
        )
    }
}
