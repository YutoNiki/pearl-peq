package com.blackpearl.eq.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val RIPPLE_EMBOSS_AGSL = """
uniform float2 iResolution;
uniform float iTime;

float waveHeight(float r, float t) {
    float h = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float delay = fi * 0.17;
        float lt = max(0.0, t - delay);
        if (lt > 0.0) {
            float front = 0.09 + lt * 0.88;
            float dist = r - front;
            float env = exp(-dist * dist * 42.0) * (1.0 - smoothstep(0.45, 0.98, lt));
            float phase = dist * 38.0;
            h += (sin(phase) + 0.22 * sin(phase * 2.0 + 0.5)) * env * (1.0 - fi * 0.16);
        }
    }
    return h;
}

half4 main(float2 fragCoord) {
    float minDim = min(iResolution.x, iResolution.y);
    float2 uv = (fragCoord - 0.5 * iResolution) / minDim;
    float r = length(uv);

    // Finite-difference gradient for crisp 3D embossed liquid surface normal
    float eps = 0.0022;
    float hc = waveHeight(r, iTime);
    float hx = waveHeight(length(uv + float2(eps, 0.0)), iTime);
    float hy = waveHeight(length(uv + float2(0.0, eps)), iTime);

    float strength = 0.115;
    float3 normal = normalize(float3(-(hx - hc) / eps * strength, -(hy - hc) / eps * strength, 1.0));
    float3 viewDir = float3(0.0, 0.0, 1.0);

    // Upper-left key light (classic emboss lighting)
    float3 light1 = normalize(float3(-0.58, -0.68, 0.65));
    float3 hv1 = normalize(light1 + viewDir);
    float diff1 = max(dot(normal, light1), 0.0);
    float spec1 = pow(max(dot(normal, hv1), 0.0), 42.0);
    float glint1 = pow(max(dot(normal, hv1), 0.0), 180.0);

    // Subtle cool lower-right rim reflection on dark water
    float3 light2 = normalize(float3(0.62, 0.56, 0.55));
    float3 hv2 = normalize(light2 + viewDir);
    float spec2 = pow(max(dot(normal, hv2), 0.0), 28.0);

    // Emboss relief contrast: bright crest on lit side, deep obsidian trough on shadow side
    float slope = dot(normal.xy, light1.xy);
    float emboss = clamp(slope * 0.55 + 0.5, 0.0, 1.0);

    // Base dark glossy obsidian water
    float3 baseCol = float3(0.014, 0.012, 0.010);
    float3 col = baseCol;

    // Mask out flat untouched areas so pure black stays pure black
    float activity = clamp(length(normal.xy) * 2.6, 0.0, 1.0);

    // Warm champagne-bronze embossed shading
    float3 litTint = float3(0.84, 0.72, 0.52);
    float3 rimTint = float3(0.56, 0.44, 0.28);
    col += litTint * (diff1 * 0.16 + emboss * 0.14) * activity;
    col += litTint * spec1 * 0.72 * activity;
    col += float3(1.0, 0.94, 0.82) * glint1 * 0.92 * activity;
    col += rimTint * spec2 * 0.34 * activity;

    // Gentle radial vignette + smooth global fade-out near end of animation
    float vig = 1.0 - smoothstep(0.45, 0.95, r);
    float tailFade = 1.0 - smoothstep(0.60, 0.96, iTime);
    col *= vig * tailFade;

    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

@Composable
fun SplashOverlay() {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1650, easing = LinearEasing)
        )
    }
    val p = progress.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Photorealistic 3D embossed water ripples via AGSL GPU shader (Android 13+)
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            remember { runCatching { RuntimeShader(RIPPLE_EMBOSS_AGSL) }.getOrNull() }
        } else {
            null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                shader.setFloatUniform("iResolution", size.width, size.height)
                shader.setFloatUniform("iTime", p)
                drawRect(brush = ShaderBrush(shader))
            }
        } else {
            // Fallback for Android 8-12
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension * 0.65f
                val baseRadius = 42.dp.toPx()
                for (start in floatArrayOf(0.0f, 0.2f, 0.4f)) {
                    val local = ((p - start) / (1f - start)).coerceIn(0f, 1f)
                    if (local > 0f && local < 1f) {
                        val radius = baseRadius + (maxRadius - baseRadius) * local
                        val alpha = (1f - local) * (1f - local) * 0.55f
                        drawCircle(
                            color = Color(0xFFC9AA78).copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }
        }

        // Center 3D glossy Black Pearl emblem (exact center matching ripple origin)
        val logoScale = 0.88f + 0.12f * (p * 3.0f).coerceAtMost(1f)
        val logoAlpha = (p * 5.0f).coerceIn(0f, 1f)
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .size(92.dp)
                .graphicsLayer(
                    scaleX = logoScale,
                    scaleY = logoScale,
                    alpha = logoAlpha
                )
        ) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)

                // Soft drop shadow on dark water
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xCC000000), Color.Transparent),
                        center = Offset(c.x + 3.dp.toPx(), c.y + 5.dp.toPx()),
                        radius = r * 1.18f
                    ),
                    radius = r * 1.18f,
                    center = Offset(c.x + 3.dp.toPx(), c.y + 5.dp.toPx())
                )

                // 3D obsidian / Black Pearl sphere body with subtle warm bronze sheen
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4A3F32),
                            Color(0xFF1D1915),
                            Color(0xFF0A0908),
                            Color(0xFF2B241B)
                        ),
                        center = Offset(c.x - r * 0.32f, c.y - r * 0.34f),
                        radius = r * 1.32f
                    ),
                    radius = r,
                    center = c
                )

                // Glossy champagne-bronze specular highlight (upper-left)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF5E5C8).copy(alpha = 0.42f),
                            Color(0xFFC9AA78).copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(c.x - r * 0.34f, c.y - r * 0.36f),
                        radius = r * 0.46f
                    ),
                    radius = r * 0.46f,
                    center = Offset(c.x - r * 0.34f, c.y - r * 0.36f)
                )

                // Subtle bronze embossed bevel ring
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE2CBA1).copy(alpha = 0.48f),
                            Color.Transparent,
                            Color(0xFFC9AA78).copy(alpha = 0.20f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = r - 0.75.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Embossed 3-bar EQ mark
                val iconSize = size.minDimension * 0.42f
                val barW = iconSize * 0.21f
                val gap = iconSize * 0.19f
                val heights = floatArrayOf(0.56f, 0.94f, 0.44f)
                val totalW = barW * 3 + gap * 2
                val startX = c.x - totalW / 2f
                val bottomY = c.y + iconSize / 2f
                for (i in 0..2) {
                    val h = iconSize * heights[i]
                    val x = startX + i * (barW + gap)
                    // Emboss shadow
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.65f),
                        topLeft = Offset(x + 1.dp.toPx(), bottomY - h + 1.5.dp.toPx()),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    // Champagne-bronze metallic bar
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFF3E2C3), Color(0xFFB39058)),
                            startY = bottomY - h,
                            endY = bottomY
                        ),
                        topLeft = Offset(x, bottomY - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
        }

        Text(
            text = "PearlPEQ",
            color = Color(0xFFE6D6BA).copy(alpha = 0.92f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 74.dp)
                .graphicsLayer(alpha = logoAlpha)
        )
    }
}
