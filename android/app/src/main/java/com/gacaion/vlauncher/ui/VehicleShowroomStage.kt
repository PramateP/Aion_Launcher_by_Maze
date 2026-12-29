package com.gacaion.vlauncher.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.model.OwnerVehicleCustomization
import com.gacaion.vlauncher.model.VehicleBrandProfile
import java.io.File

/**
 * Adaptive GPU-friendly Vehicle Showroom Stage (Compose Canvas + layered gradients):
 * - Standard Light ("Daylight Studio"): Pearl-white -> cool alabaster, overhead key-light,
 *   subtle M3 primary floor ring, multi-layered contact shadow.
 * - Standard Dark ("Night Cyber-Lounge"): Deep obsidian anti-glare backdrop, soft radial
 *   back-glow spotlight, 3D perspective elliptical podium ring, deep chassis shadow.
 * - PURE_MINIMAL ("Architectural Matte Zen Stage"): Pure matte plane, hairline horizon
 *   whisper, grounded soft contact shadow, zero neon glow/rings (minimal pulse line only
 *   when actively charging).
 */
@Composable
fun VehicleShowroomStage(
    profile: VehicleBrandProfile,
    customization: OwnerVehicleCustomization,
    isCharging: Boolean,
    compact: Boolean = false,
    showPlateBelow: Boolean = true,
    onTogglePlateMask: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val p = LocalCockpitPalette.current
    val ctx = LocalContext.current
    val colorOpt = remember(profile, customization.colorCode) {
        GacVehicleCatalog.resolveColor(profile, customization.colorCode)
    }

    val heroBitmap = remember(customization.customCarImagePath, colorOpt.assetPath) {
        try {
            if (customization.customCarImagePath.isNotBlank()) {
                val f = File(customization.customCarImagePath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            } else if (!colorOpt.assetPath.isNullOrBlank()) {
                ctx.assets.open(colorOpt.assetPath).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    val subtleColorFilter = remember(customization.customCarImagePath, colorOpt.code, colorOpt.tintHex) {
        if (customization.customCarImagePath.isNotBlank() || colorOpt.tintHex == null) null
        else {
            when (colorOpt.code) {
                "ALPINE_WHITE", "STARLIGHT_WHITE", "CREAM_WHITE", "IVORY_WHITE", "PEARL_WHITE", "CRYSTAL_WHITE" ->
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.12f) })
                "AURORA_SILVER", "SPEED_SILVER", "SILVER_GREY", "TITANIUM_SILVER" ->
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.22f) })
                "ONYX_BLACK", "NIGHT_SHADOW", "OBSIDIAN_BLACK", "CARBON_BLACK", "STEALTH_BLACK" ->
                    ColorFilter.colorMatrix(ColorMatrix().apply {
                        setToSaturation(0.15f)
                        this[0, 0] = 0.58f; this[1, 1] = 0.58f; this[2, 2] = 0.62f
                    })
                else -> null
            }
        }
    }

    val pulseAlpha = if (isCharging) {
        val inf = rememberInfiniteTransition(label = "chargePulse")
        inf.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
            label = "chargeAlpha"
        ).value
    } else 0f

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * if (compact) 0.68f else 0.70f
            val ringCenterY = h * if (compact) 0.73f else 0.75f
            val ringColor = if (isCharging) p.success else p.primary

            // 1. Backdrop gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(p.stageBgTop, p.stageBgBottom)
                )
            )

            if (p.isPureMinimal) {
                // Architectural Matte Zen Stage: hairline horizon whisper + soft grounded shadow only
                drawLine(
                    color = p.outline.copy(alpha = if (p.isDark) 0.72f else 0.85f),
                    start = Offset(w * 0.06f, horizonY),
                    end = Offset(w * 0.94f, horizonY),
                    strokeWidth = 1.dp.toPx()
                )

                val shadowAlpha = if (p.isDark) 0.55f else 0.14f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = shadowAlpha),
                            Color.Black.copy(alpha = shadowAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, ringCenterY),
                        radius = w * 0.38f
                    ),
                    topLeft = Offset(w * 0.16f, ringCenterY - h * 0.07f),
                    size = Size(w * 0.68f, h * 0.13f)
                )

                if (isCharging) {
                    drawLine(
                        color = p.success.copy(alpha = pulseAlpha),
                        start = Offset(w * 0.28f, horizonY),
                        end = Offset(w * 0.72f, horizonY),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            } else {
                // Standard Light ("Daylight Studio") / Dark ("Night Cyber-Lounge")
                if (p.isDark) {
                    val glowAccent = if (isCharging) p.success else p.primary
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowAccent.copy(alpha = if (isCharging) 0.28f * pulseAlpha + 0.08f else 0.22f),
                                glowAccent.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.44f),
                            radius = maxOf(w * 0.48f, h * 0.48f)
                        ),
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = maxOf(w * 0.48f, h * 0.48f)
                    )
                } else {
                    // Overhead key-light
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                Color.White.copy(alpha = 0.25f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.12f),
                            radius = maxOf(w * 0.60f, h * 0.60f)
                        ),
                        center = Offset(w * 0.5f, h * 0.12f),
                        radius = maxOf(w * 0.60f, h * 0.60f)
                    )
                    // Floor horizon
                    drawLine(
                        color = p.outline.copy(alpha = 0.55f),
                        start = Offset(0f, horizonY),
                        end = Offset(w, horizonY),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 3D perspective elliptical floor podium rings
                val outerW = w * 0.80f
                val outerH = h * (if (compact) 0.20f else 0.22f)
                val outerTopLeft = Offset((w - outerW) / 2f, ringCenterY - outerH / 2f)
                drawOval(
                    color = ringColor.copy(alpha = if (p.isDark) (if (isCharging) 0.55f * pulseAlpha + 0.2f else 0.46f) else 0.26f),
                    topLeft = outerTopLeft,
                    size = Size(outerW, outerH),
                    style = Stroke(width = if (p.isDark) 2.2.dp.toPx() else 1.4.dp.toPx())
                )
                val innerW = outerW * 0.82f
                val innerH = outerH * 0.72f
                drawOval(
                    color = ringColor.copy(alpha = if (p.isDark) 0.20f else 0.12f),
                    topLeft = Offset((w - innerW) / 2f, ringCenterY - innerH / 2f),
                    size = Size(innerW, innerH),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Multi-layered soft contact shadow under tires & chassis
                val deepShadow = if (p.isDark) 0.72f else 0.22f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = deepShadow),
                            Color.Black.copy(alpha = deepShadow * 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, ringCenterY),
                        radius = w * 0.36f
                    ),
                    topLeft = Offset(w * 0.15f, ringCenterY - h * 0.08f),
                    size = Size(w * 0.70f, h * 0.16f)
                )
            }
        }

        // 2. Hero Vehicle Render (Custom Photo / Asset PNG-WebP / Vector Silhouette)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (compact) 14.dp else 20.dp,
                    end = if (compact) 14.dp else 20.dp,
                    top = if (compact) 6.dp else 10.dp,
                    bottom = if (showPlateBelow && customization.licensePlate.isNotBlank()) (if (compact) 26.dp else 36.dp) else (if (compact) 10.dp else 14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (heroBitmap != null) {
                Image(
                    bitmap = heroBitmap,
                    contentDescription = profile.displayName,
                    contentScale = ContentScale.Fit,
                    colorFilter = subtleColorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                GacVectorVehicleSilhouette(
                    modelId = profile.modelId,
                    primaryColor = if (isCharging) p.success else p.primary,
                    bodyTint = Color(colorOpt.swatchHex),
                    modifier = Modifier.fillMaxSize(0.92f)
                )
            }
        }

        // 3. Tap-to-mask Thai License Plate Badge cleanly below chassis
        if (showPlateBelow && customization.licensePlate.isNotBlank()) {
            ThaiLicensePlateBadge(
                plate = customization.licensePlate,
                province = customization.plateProvince,
                masked = customization.plateMasked,
                compact = compact,
                onToggleMask = onTogglePlateMask,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (compact) 4.dp else 6.dp)
            )
        }
    }
}
