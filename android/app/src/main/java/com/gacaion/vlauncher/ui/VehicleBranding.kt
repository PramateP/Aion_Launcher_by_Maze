package com.gacaion.vlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.OwnerVehicleProfile
import com.gacaion.vlauncher.model.VehicleBrandProfile

@Composable
internal fun VehicleModelWordmark(
    model: VehicleBrandProfile,
    trimText: String,
    palette: CockpitPalette,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
    ) {
        Surface(
            modifier = Modifier.size(if (compact) 22.dp else 28.dp),
            shape = CircleShape,
            color = palette.primaryContainer
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Text(
                    model.brandLine.name.take(1),
                    color = palette.onPrimaryContainer,
                    fontSize = if (compact) 11.sp else 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Text(
                model.brandLine.name,
                color = palette.primary,
                fontSize = if (compact) 8.sp else 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                "${model.displayName} $trimText".trim(),
                color = palette.textPrimary,
                fontSize = if (compact) 10.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun OwnerPlateBadge(
    profile: OwnerVehicleProfile,
    palette: CockpitPalette,
    compact: Boolean = false
) {
    if (profile.licensePlate.isBlank() && profile.plateProvince.isBlank()) return
    var masked by remember(profile.vin) { mutableStateOf(false) }
    val label = if (masked) {
        "••• ••••"
    } else {
        listOf(profile.licensePlate, profile.plateProvince)
            .filter(String::isNotBlank)
            .joinToString(" · ")
    }
    Text(
        text = label,
        color = palette.textSecondary,
        fontSize = if (compact) 8.sp else 10.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(palette.surfaceHigh)
            .clickable { masked = !masked }
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp)
    )
}

@Composable
internal fun OwnerNickname(profile: OwnerVehicleProfile, palette: CockpitPalette, compact: Boolean = false) {
    if (profile.carNickname.isBlank()) return
    Text(
        profile.carNickname,
        color = palette.textMuted,
        fontSize = if (compact) 8.sp else 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 2.dp)
    )
}
