package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TripEntity
import com.example.ui.screens.ActiveJourneyScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.JourneySetupScreen
import com.example.ui.state.AppTab
import com.example.ui.state.PahunchViewModel
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AmberBright
import com.example.ui.theme.NavyInk
import com.example.ui.theme.SafeEmeraldBright
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PahunchApp(viewModel: PahunchViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val locGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(locGranted)
    }

    val requestPermissions = {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NavyInk),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    tint = AmberBright,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "Pahunch Gaye?",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (state.activeTrip != null) "Monitoring active journey" else "Fog-Safety Live Tracker",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            modifier = Modifier.padding(end = 12.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = if (state.isOnline) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (state.isOnline) Icons.Rounded.Wifi else Icons.Rounded.SignalWifiOff,
                                    contentDescription = if (state.isOnline) "Online" else "Offline",
                                    tint = if (state.isOnline) SafeEmeraldBright else AmberBeacon,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (state.isOnline) "Online" else "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.isOnline) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                )
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = state.currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = state.currentTab,
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            AppTab.JOURNEY -> {
                                val active = state.activeTrip
                                if (active != null) {
                                    ActiveJourneyScreen(
                                        trip = active,
                                        points = state.activeTripPoints,
                                        remainingMillis = state.remainingMillis,
                                        isOnline = state.isOnline,
                                        isRefreshing = state.isRefreshingTelemetry,
                                        onConfirmArrival = { viewModel.confirmSafeArrival(byGeofence = false) },
                                        onCancelTrip = viewModel::cancelActiveTrip,
                                        onSyncGps = viewModel::manualSyncGpsAndWeather,
                                        onCopyGuardianLink = {
                                            copyToClipboard(context, viewModel.buildGuardianShareText(active))
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Live map link & telemetry copied")
                                            }
                                        },
                                        onShareGuardian = {
                                            shareText(context, "Pahunch Gaye? Live Tracking", viewModel.buildGuardianShareText(active))
                                        },
                                        onSendAlertEmail = {
                                            launchAlertEmail(context, active, viewModel.buildGuardianShareText(active))
                                        },
                                        onSendAlertSms = {
                                            launchAlertSms(context, active, viewModel.buildGuardianShareText(active))
                                        },
                                        onSimulateOverdue = viewModel::simulateOverdueEscalation,
                                    )
                                } else {
                                    JourneySetupScreen(
                                        form = state.form,
                                        contacts = state.contacts,
                                        hasLocationPermission = state.hasLocationPermission,
                                        onRequestLocationPermission = requestPermissions,
                                        onUpdateForm = viewModel::updateForm,
                                        onSelectCorridor = viewModel::applyCorridorPreset,
                                        onSelectContact = viewModel::applyContactToForm,
                                        onStartTrip = viewModel::startTrip,
                                    )
                                }
                            }

                            AppTab.HISTORY -> HistoryScreen(
                                trips = state.historyTrips,
                                onDeleteTrip = viewModel::deleteHistoryTrip,
                            )

                            AppTab.CONTACTS -> ContactsScreen(
                                contacts = state.contacts,
                                profile = state.profile,
                                onAddContact = viewModel::saveContact,
                                onSetPrimary = viewModel::setPrimaryContact,
                                onUseInTrip = viewModel::applyContactToForm,
                                onDeleteContact = viewModel::deleteContact,
                                onSaveProfile = viewModel::saveTravelerIdentity,
                                onToggleAutoGeofence = viewModel::setAutoGeofence,
                                onToggleSoundAlert = viewModel::setSoundAlert,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.JOURNEY -> if (selected) Icons.Rounded.Navigation else Icons.Outlined.Navigation
        AppTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
        AppTab.CONTACTS -> if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield
    }
    Icon(
        imageVector = icon,
        contentDescription = tab.label,
        tint = if (selected) MaterialTheme.colorScheme.primary else LocalContentColor.current,
    )
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Pahunch Gaye Live Link", text))
}

private fun shareText(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share live tracking"))
}

private fun launchAlertEmail(context: Context, trip: TripEntity, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${Uri.encode(trip.contactEmail)}")
        putExtra(Intent.EXTRA_SUBJECT, "URGENT: Pahunch Gaye? Overdue Check-In — ${trip.travelerName}")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        shareText(context, "URGENT Check-In Alert", body)
    }
}

private fun launchAlertSms(context: Context, trip: TripEntity, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("smsto:${Uri.encode(trip.contactPhone)}")
        putExtra("sms_body", body)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        shareText(context, "URGENT Check-In Alert", body)
    }
}
