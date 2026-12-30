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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.model.OwnerVehicleCustomization
import com.gacaion.vlauncher.model.VehicleBrandProfile
import java.io.File

/**
 * Adaptive GPU-friendly Vehicle Showroom Stage (Compose Canvas + layered gradients):
 * - Standard Light ("Daylight Studio"): Soft pearl-alabaster base with gentle overhead
 *   key-light and M3 primary-tinted Ambient Aura behind the vehicle + soft contact shadow.
 * - Standard Dark ("Night Cyber-Lounge"): Anti-glare obsidian backdrop with a wide
 *   multi-layered Ambient Aura bloom behind the car + natural soft contact shadow (no floor rings).
 * - PURE_MINIMAL ("Architectural Matte Zen Stage"): Pure matte plane with ultra-subtle
 *   monochrome ambient mist (or gentle emerald charging breath) and soft contact shadow.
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
            val auraCenterY = h * if (compact) 0.45f else 0.46f
            val shadowCenterY = h * if (compact) 0.72f else 0.74f
            val auraColor = if (isCharging) p.success else p.primary

            // 1. Base backdrop gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(p.stageBgTop, p.stageBgBottom)
                )
            )

            // 2. Soft Ambient Aura behind the vehicle (no floor rings or horizon lines)
            if (p.isPureMinimal) {
                val minimalMistColor = if (isCharging) p.success else p.textPrimary
                val minimalMistAlpha = when {
                    isCharging -> 0.14f * pulseAlpha + 0.04f
                    p.isDark -> 0.065f
                    else -> 0.035f
                }
                val mistW = w * 0.90f
                val mistH = h * 0.78f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            minimalMistColor.copy(alpha = minimalMistAlpha),
                            minimalMistColor.copy(alpha = minimalMistAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, auraCenterY),
                        radius = maxOf(mistW, mistH) * 0.55f
                    ),
                    topLeft = Offset((w - mistW) / 2f, auraCenterY - mistH / 2f),
                    size = Size(mistW, mistH)
                )
            } else {
                val outerAuraAlpha = if (p.isDark) {
                    if (isCharging) 0.24f * pulseAlpha + 0.12f else 0.28f
                } else {
                    if (isCharging) 0.14f * pulseAlpha + 0.06f else 0.16f
                }
                val outerW = w * 1.04f
                val outerH = h * 0.88f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            auraColor.copy(alpha = outerAuraAlpha),
                            auraColor.copy(alpha = outerAuraAlpha * 0.42f),
                            auraColor.copy(alpha = outerAuraAlpha * 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, auraCenterY),
                        radius = maxOf(outerW, outerH) * 0.54f
                    ),
                    topLeft = Offset((w - outerW) / 2f, auraCenterY - outerH / 2f),
                    size = Size(outerW, outerH)
                )

                // Soft inner core mist behind the body
                val innerW = w * 0.62f
                val innerH = h * 0.50f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            auraColor.copy(alpha = if (p.isDark) 0.14f else 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, auraCenterY),
                        radius = maxOf(innerW, innerH) * 0.56f
                    ),
                    topLeft = Offset((w - innerW) / 2f, auraCenterY - innerH / 2f),
                    size = Size(innerW, innerH)
                )

                // Gentle overhead key-light in Daylight Studio mode
                if (!p.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f),
                                Color.White.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.10f),
                            radius = maxOf(w * 0.56f, h * 0.56f)
                        ),
                        center = Offset(w * 0.5f, h * 0.10f),
                        radius = maxOf(w * 0.56f, h * 0.56f)
                    )
                }
            }

            // 3. Soft natural chassis contact shadow beneath the wheels
            val shadowAlpha = when {
                p.isPureMinimal && p.isDark -> 0.55f
                p.isPureMinimal -> 0.14f
                p.isDark -> 0.68f
                else -> 0.20f
            }
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = shadowAlpha),
                        Color.Black.copy(alpha = shadowAlpha * 0.38f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, shadowCenterY),
                    radius = w * 0.38f
                ),
                topLeft = Offset(w * 0.15f, shadowCenterY - h * 0.075f),
                size = Size(w * 0.70f, h * 0.15f)
            )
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
