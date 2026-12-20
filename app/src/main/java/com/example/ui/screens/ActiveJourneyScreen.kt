package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TripEntity
import com.example.data.local.TripPointEntity
import com.example.data.local.TripStatus
import com.example.domain.GeoUtils
import com.example.ui.components.GpsBufferPill
import com.example.ui.components.LeafletRouteMap
import com.example.ui.components.TelemetryStatCard
import com.example.ui.components.VisibilityGaugeCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SafeEmerald
import java.util.Locale

@Composable
fun ActiveJourneyScreen(
    trip: TripEntity,
    points: List<TripPointEntity>,
    remainingMillis: Long,
    isOnline: Boolean,
    isRefreshing: Boolean,
    onConfirmArrival: () -> Unit,
    onCancelTrip: () -> Unit,
    onSyncGps: () -> Unit,
    onCopyGuardianLink: () -> Unit,
    onShareGuardian: () -> Unit,
    onSendAlertEmail: () -> Unit,
    onSendAlertSms: () -> Unit,
    onSimulateOverdue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOverdue = trip.status == TripStatus.OVERDUE_ALERTED || remainingMillis <= 0L
    val heroColor by animateColorAsState(
        targetValue = if (isOverdue) AlertCrimson else NavyDeep,
        label = "active_hero_color",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Escalation Alert Banner when overdue
            AnimatedVisibility(visible = isOverdue) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Escalation active",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = "Safety Alert Escalated — Check-in Overdue",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "Confirm arrival below or notify ${trip.contactName} (${trip.contactEmail}) immediately with your live coordinates and visibility reading.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onSendAlertEmail,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("alert_email_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlertCrimson,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.btn_send_alert_email))
                            }
                            if (trip.contactPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = onSendAlertSms,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("alert_sms_button"),
                                ) {
                                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.btn_send_alert_sms))
                                }
                            }
                        }
                    }
                }
            }

            // Countdown & Route Hero Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = heroColor,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${trip.travelerName} → ${trip.destName.substringBefore(",")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.weight(1f),
                        )
                        if (trip.isDemoMode) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AmberBright,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = "Demo mode active",
                                        tint = NavyDeep,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "DEMO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = GeoUtils.formatCountdown(remainingMillis),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily),
                        color = Color.White,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = if (isOverdue) "OVERDUE SINCE" else "EXPECTED ARRIVAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                            Text(
                                text = GeoUtils.formatClock(trip.deadlineMillis),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = AmberBright,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "GUARDIAN",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                            Text(
                                text = trip.contactEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Primary Safe Arrival CTA right below countdown for zero-fumbling outdoor fog use
            Button(
                onClick = onConfirmArrival,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("pahunch_gaye_button"),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafeEmerald,
                    contentColor = Color.White,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "${stringResource(R.string.btn_pahunch_gaye)} — I arrived safely",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Interactive OSM Leaflet Map (with offline Canvas radar fallback)
            LeafletRouteMap(
                originLat = trip.originLat,
                originLon = trip.originLon,
                originLabel = trip.originName,
                destLat = trip.destLat,
                destLon = trip.destLon,
                destLabel = trip.destName,
                currentLat = trip.currentLat,
                currentLon = trip.currentLon,
                points = points,
                isOnline = isOnline,
                isOverdue = isOverdue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            )

            // Buffer status & sync control row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GpsBufferPill(
                    bufferedUnsynced = trip.bufferedPointCount,
                    syncedCount = trip.syncedPointCount,
                    isOnline = isOnline,
                )
                FilledTonalButton(
                    onClick = onSyncGps,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("sync_gps_button"),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.btn_sync_gps))
                }
            }

            // Telemetry Stat Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TelemetryStatCard(
                    icon = Icons.Rounded.Route,
                    label = "Remaining",
                    value = String.format(Locale.US, "%.2f km", trip.remainingDistanceKm),
                    supporting = if (trip.remainingDistanceKm <= 0.5) "Inside 500 m geofence" else "To ${trip.destName.substringBefore(",")}",
                    accent = AmberBeacon,
                    modifier = Modifier.weight(1f),
                )
                TelemetryStatCard(
                    icon = Icons.Rounded.LocationOn,
                    label = "Current Fix",
                    value = GeoUtils.formatCoords(trip.currentLat, trip.currentLon).substringBefore(","),
                    supporting = trip.currentLocationLabel,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }

            // Live Weather Visibility Card (Open-Meteo)
            VisibilityGaugeCard(
                visibilityMeters = trip.lastVisibilityMeters,
                tempC = trip.lastTempC,
                humidity = trip.lastHumidity,
                windKmh = trip.lastWindKmh,
                weatherCode = trip.lastWeatherCode,
            )

            // Guardian Sharing Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCopyGuardianLink,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_map_link_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Copy link")
                }
                Button(
                    onClick = onShareGuardian,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_guardian_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Share live")
                }
            }

            // Footer utility actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onCancelTrip,
                    modifier = Modifier.testTag("cancel_trip_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(R.string.btn_cancel_trip))
                }

                if (trip.isDemoMode && !isOverdue) {
                    TextButton(
                        onClick = onSimulateOverdue,
                        modifier = Modifier.testTag("test_escalation_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AlertCrimson,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Test alert", color = AlertCrimson)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
