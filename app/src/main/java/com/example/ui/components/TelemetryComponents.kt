package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FogRiskLevel
import com.example.domain.GeoUtils
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SafeEmerald

@Composable
fun FogRiskBadge(
    level: FogRiskLevel,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = when (level) {
            FogRiskLevel.DENSE_FOG -> MaterialTheme.colorScheme.errorContainer
            FogRiskLevel.MODERATE_FOG -> MaterialTheme.colorScheme.secondaryContainer
            FogRiskLevel.LIGHT_MIST -> MaterialTheme.colorScheme.primaryContainer
            FogRiskLevel.CLEAR -> MaterialTheme.colorScheme.tertiaryContainer
            FogRiskLevel.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(250),
        label = "fog_badge_bg",
    )
    val fg = when (level) {
        FogRiskLevel.DENSE_FOG -> MaterialTheme.colorScheme.onErrorContainer
        FogRiskLevel.MODERATE_FOG -> MaterialTheme.colorScheme.onSecondaryContainer
        FogRiskLevel.LIGHT_MIST -> MaterialTheme.colorScheme.onPrimaryContainer
        FogRiskLevel.CLEAR -> MaterialTheme.colorScheme.onTertiaryContainer
        FogRiskLevel.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (level == FogRiskLevel.DENSE_FOG || level == FogRiskLevel.MODERATE_FOG) {
                    Icons.Rounded.WarningAmber
                } else {
                    Icons.Rounded.Visibility
                },
                contentDescription = level.label,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = level.label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
            )
        }
    }
}

@Composable
fun TelemetryStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    supporting: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
fun VisibilityGaugeCard(
    visibilityMeters: Int?,
    tempC: Double?,
    humidity: Int?,
    windKmh: Double?,
    weatherCode: Int?,
    modifier: Modifier = Modifier,
) {
    val fogLevel = GeoUtils.classifyFog(visibilityMeters)
    val accentColor = when (fogLevel) {
        FogRiskLevel.DENSE_FOG -> AlertCrimson
        FogRiskLevel.MODERATE_FOG -> AmberBeacon
        FogRiskLevel.CLEAR -> SafeEmerald
        else -> MaterialTheme.colorScheme.primary
    }
    val progress = ((visibilityMeters ?: 0) / 10_000f).coerceIn(0.05f, 1f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudQueue,
                        contentDescription = "Weather visibility",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Road Visibility",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                FogRiskBadge(level = fogLevel)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = GeoUtils.formatVisibility(visibilityMeters),
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = GeoUtils.weatherCodeLabel(weatherCode),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = fogLevel.guidance,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniWeatherChip(
                    icon = Icons.Rounded.Thermostat,
                    text = tempC?.let { "${it.toInt()}°C" } ?: "--",
                    modifier = Modifier.weight(1f),
                )
                MiniWeatherChip(
                    icon = Icons.Rounded.WaterDrop,
                    text = humidity?.let { "$it% RH" } ?: "--",
                    modifier = Modifier.weight(1f),
                )
                MiniWeatherChip(
                    icon = Icons.Rounded.Air,
                    text = windKmh?.let { "${it.toInt()} km/h" } ?: "--",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MiniWeatherChip(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GpsBufferPill(
    bufferedUnsynced: Int,
    syncedCount: Int,
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = if (bufferedUnsynced > 0) {
        "$bufferedUnsynced queued offline • $syncedCount synced"
    } else if (isOnline) {
        "$syncedCount GPS points synced"
    } else {
        "Offline buffer ready"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (bufferedUnsynced > 0) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (bufferedUnsynced > 0) Icons.Rounded.Sync else Icons.Rounded.MyLocation,
                contentDescription = label,
                tint = if (bufferedUnsynced > 0) AmberBeacon else SafeEmerald,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
