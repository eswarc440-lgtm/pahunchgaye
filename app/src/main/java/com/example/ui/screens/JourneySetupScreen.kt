package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavedContactEntity
import com.example.domain.CorridorPreset
import com.example.domain.KnownCorridors
import com.example.ui.state.TripFormState
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AmberBright
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyInk
import com.example.ui.theme.NavyMid

@Composable
fun JourneySetupScreen(
    form: TripFormState,
    contacts: List<SavedContactEntity>,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onUpdateForm: ((TripFormState) -> TripFormState) -> Unit,
    onSelectCorridor: (CorridorPreset) -> Unit,
    onSelectContact: (SavedContactEntity) -> Unit,
    onStartTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // High-visibility fog-safety hero card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(NavyDeep, NavyInk, NavyMid)
                        )
                    )
                    .padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberBright.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = AmberBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Fog-Safety Journey Monitor",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "Real-time GPS, visibility & auto-escalation",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeroTag(text = "500 m Geofence")
                        HeroTag(text = "Offline Buffer")
                        HeroTag(text = "Live OSM Map")
                    }
                }
            }

            // Quick rural corridor presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick corridors",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KnownCorridors.presets.forEach { preset ->
                        SuggestionChip(
                            onClick = { onSelectCorridor(preset) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Route,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("corridor_chip_${preset.id}"),
                        )
                    }
                }
            }

            // Route card (stacked full-width fields per mobile-first UX polish)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Route & ETA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!hasLocationPermission) {
                            FilterChip(
                                selected = false,
                                onClick = onRequestLocationPermission,
                                label = { Text("Enable GPS") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("enable_gps_chip"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = form.originInput,
                        onValueChange = { v -> onUpdateForm { it.copy(originInput = v) } },
                        label = { Text(stringResource(R.string.label_origin)) },
                        placeholder = { Text(stringResource(R.string.hint_origin_gps)) },
                        leadingIcon = { Icon(Icons.Rounded.MyLocation, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("origin_input"),
                    )

                    OutlinedTextField(
                        value = form.destinationInput,
                        onValueChange = { v -> onUpdateForm { it.copy(destinationInput = v) } },
                        label = { Text(stringResource(R.string.label_destination)) },
                        placeholder = { Text("e.g., Nuzvid or Hanuman Junction") },
                        leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("destination_input"),
                    )

                    OutlinedTextField(
                        value = form.etaMinutesInput,
                        onValueChange = { v ->
                            if (v.all { it.isDigit() } && v.length <= 3) {
                                onUpdateForm { it.copy(etaMinutesInput = v) }
                            }
                        },
                        label = { Text(stringResource(R.string.label_eta_minutes)) },
                        placeholder = { Text("45") },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("eta_minutes_input"),
                    )
                }
            }

            // Traveler & Trusted Guardian Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Traveler & Trusted Contact",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    if (contacts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            contacts.forEach { contact ->
                                FilterChip(
                                    selected = form.contactEmail.equals(contact.email, ignoreCase = true),
                                    onClick = { onSelectContact(contact) },
                                    label = { Text(contact.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = form.travelerName,
                        onValueChange = { v -> onUpdateForm { it.copy(travelerName = v) } },
                        label = { Text(stringResource(R.string.label_your_name)) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("traveler_name_input"),
                    )

                    OutlinedTextField(
                        value = form.travelerEmail,
                        onValueChange = { v -> onUpdateForm { it.copy(travelerEmail = v) } },
                        label = { Text(stringResource(R.string.label_your_email)) },
                        leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("traveler_email_input"),
                    )

                    OutlinedTextField(
                        value = form.contactEmail,
                        onValueChange = { v -> onUpdateForm { it.copy(contactEmail = v) } },
                        label = { Text(stringResource(R.string.label_contact_email)) },
                        leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_email_input"),
                    )

                    OutlinedTextField(
                        value = form.contactPhone,
                        onValueChange = { v -> onUpdateForm { it.copy(contactPhone = v) } },
                        label = { Text(stringResource(R.string.label_contact_phone)) },
                        placeholder = { Text("Optional for emergency SMS") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_phone_input"),
                    )
                }
            }

            // Tracking Modes Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeToggleRow(
                        icon = Icons.Rounded.MyLocation,
                        title = stringResource(R.string.label_share_live_gps),
                        subtitle = "Updates map pin, distance & offline breadcrumb queue",
                        checked = form.shareLiveGps,
                        onCheckedChange = { checked -> onUpdateForm { it.copy(shareLiveGps = checked) } },
                        tag = "share_live_gps_switch",
                    )

                    ModeToggleRow(
                        icon = Icons.Rounded.Bolt,
                        title = stringResource(R.string.label_demo_mode),
                        subtitle = "Rapid test: compresses ETA & moves marker along route",
                        checked = form.demoMode,
                        onCheckedChange = { checked -> onUpdateForm { it.copy(demoMode = checked) } },
                        tag = "demo_mode_switch",
                        accent = AmberBeacon,
                    )
                }
            }

            // Error callout
            AnimatedVisibility(visible = !form.errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Validation error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = form.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            // Primary Start CTA
            Button(
                onClick = onStartTrip,
                enabled = !form.isStarting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_trip_button"),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberBeacon,
                    contentColor = Color.White,
                ),
            ) {
                if (form.isStarting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.btn_start_trip),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HeroTag(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.14f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun ModeToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}
