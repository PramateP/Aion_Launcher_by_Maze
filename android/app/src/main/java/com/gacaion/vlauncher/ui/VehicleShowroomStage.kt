package com.gacaion.vlauncher.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gacaion.vlauncher.model.OwnerVehicleProfile
import com.gacaion.vlauncher.model.VehicleBrandProfiles
import java.io.IOException

@Composable
fun VehicleShowroomStage(
    modifier: Modifier = Modifier,
    profile: OwnerVehicleProfile,
    isCharging: Boolean = false
) {
    val palette = LocalCockpitPalette.current
    val isMinimal = LocalCockpitThemeSwatch.current.name == "PURE_MINIMAL"
    val backgroundTop by animateColorAsState(
        targetValue = when {
            isMinimal && palette.isDark -> Color(0xFF09090B)
            isMinimal -> Color(0xFFFAFAFA)
            palette.isDark -> Color(0xFF070A0F)
            else -> Color(0xFFF8FAFC)
        },
        animationSpec = tween(450),
        label = "showroomTop"
    )
    val backgroundBottom by animateColorAsState(
        targetValue = when {
            isMinimal && palette.isDark -> Color(0xFF121215)
            isMinimal -> Color(0xFFF4F4F5)
            palette.isDark -> Color(0xFF111722)
            else -> Color(0xFFE2E8F0)
        },
        animationSpec = tween(450),
        label = "showroomBottom"
    )
    val context = LocalContext.current
    val model = VehicleBrandProfiles.byId(profile.modelId)
    val modelImage = when {
        profile.customVehicleImage.isNotBlank() -> profile.customVehicleImage
        profile.modelId.startsWith("AION_V") &&
            (profile.vehicleColor == "Iceland Grey" ||
                (profile.vehicleColor.isBlank() && profile.modelId == "AION_V_500")) ->
            "vehicles/aion-v-grey-34.webp"
        profile.modelId.startsWith("AION_V") -> "vehicles/aion-v-orange-34.png"
        else -> model.vehicleHeroImage.orEmpty()
    }
    val vehicleBitmap = remember(profile.vin, profile.modelId, profile.vehicleColor, modelImage) {
        try {
            val stream = if (modelImage.startsWith("content:") ||
                modelImage.startsWith("file:")
            ) {
                context.contentResolver.openInputStream(Uri.parse(modelImage))
            } else {
                context.assets.open(modelImage)
            }
            stream?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(backgroundTop, backgroundBottom)))
            .border(1.dp, palette.outline.copy(alpha = 0.72f), shape)
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawShowroomBackdrop(
                primary = palette.primary,
                isDark = palette.isDark,
                minimal = isMinimal,
                charging = isCharging
            )
        }
        if (vehicleBitmap != null) {
            Image(
                bitmap = vehicleBitmap,
                contentDescription = model.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .align(Alignment.Center)
            )
        } else {
            androidx.compose.foundation.Canvas(
                Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                drawGenericVehicle(palette.isDark)
            }
        }
    }
}

private fun DrawScope.drawShowroomBackdrop(
    primary: Color,
    isDark: Boolean,
    minimal: Boolean,
    charging: Boolean
) {
    val horizonY = size.height * 0.72f
    if (!minimal && isDark) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.43f),
                radius = size.minDimension * 0.75f
            ),
            radius = size.minDimension * 0.75f,
            center = Offset(size.width * 0.5f, size.height * 0.43f)
        )
    }
    drawLine(
        color = if (minimal) primary.copy(alpha = 0.12f) else primary.copy(alpha = 0.18f),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.dp.toPx()
    )
    drawOval(
        brush = Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = if (isDark) 0.25f else 0.10f), Color.Transparent)
        ),
        topLeft = Offset(size.width * 0.18f, size.height * 0.66f),
        size = Size(size.width * 0.64f, size.height * 0.22f)
    )
    if (!minimal) {
        drawOval(
            color = primary.copy(alpha = if (isDark) 0.44f else 0.24f),
            topLeft = Offset(size.width * 0.25f, size.height * 0.70f),
            size = Size(size.width * 0.50f, size.height * 0.18f),
            style = Stroke(width = 1.2.dp.toPx())
        )
    } else if (charging) {
        drawLine(
            color = Color(0xFF34D399).copy(alpha = 0.34f),
            start = Offset(size.width * 0.35f, size.height * 0.86f),
            end = Offset(size.width * 0.65f, size.height * 0.86f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

private fun DrawScope.drawGenericVehicle(isDark: Boolean) {
    val body = if (isDark) Color(0xFFD8E1EA) else Color(0xFF64748B)
    val glass = if (isDark) Color(0xFF263746) else Color(0xFFCBD5E1)
    val x = size.width * 0.22f
    val y = size.height * 0.31f
    val w = size.width * 0.56f
    val h = size.height * 0.42f
    drawRoundRect(
        color = body,
        topLeft = Offset(x, y + h * 0.22f),
        size = Size(w, h * 0.60f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.23f)
    )
    drawRoundRect(
        color = glass,
        topLeft = Offset(x + w * 0.19f, y),
        size = Size(w * 0.62f, h * 0.38f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.16f)
    )
    listOf(x + w * 0.16f, x + w * 0.73f).forEach { wheelX ->
        drawRoundRect(
            color = Color(0xFF161B22),
            topLeft = Offset(wheelX, y + h * 0.64f),
            size = Size(w * 0.12f, h * 0.27f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.10f)
        )
    }
}
