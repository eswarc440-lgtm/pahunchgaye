package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.TripPointEntity
import com.example.domain.GEOFENCE_RADIUS_METERS
import com.example.ui.theme.AmberBright
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyInk
import com.example.ui.theme.SafeEmeraldBright
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LeafletRouteMap(
    originLat: Double,
    originLon: Double,
    originLabel: String,
    destLat: Double,
    destLon: Double,
    destLabel: String,
    currentLat: Double,
    currentLon: Double,
    points: List<TripPointEntity>,
    isOnline: Boolean,
    isOverdue: Boolean,
    modifier: Modifier = Modifier,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    val mapHtml = remember(originLat, originLon, destLat, destLon) {
        buildLeafletHtml(
            originLat = originLat,
            originLon = originLon,
            originLabel = escapeJs(originLabel),
            destLat = destLat,
            destLon = destLon,
            destLabel = escapeJs(destLabel),
            currentLat = currentLat,
            currentLon = currentLon,
            geofenceMeters = GEOFENCE_RADIUS_METERS,
        )
    }

    LaunchedEffect(currentLat, currentLon, points.size, isOverdue, pageLoaded) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageLoaded) return@LaunchedEffect
        val trailJson = points.joinToString(prefix = "[", postfix = "]") { pt ->
            String.format(Locale.US, "[%.5f,%.5f]", pt.latitude, pt.longitude)
        }
        val js = String.format(
            Locale.US,
            "if (window.updateJourney) { window.updateJourney(%.5f, %.5f, %s, %s); }",
            currentLat,
            currentLon,
            trailJson,
            if (isOverdue) "true" else "false",
        )
        wv.evaluateJavascript(js, null)
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isOnline) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(AndroidColor.parseColor("#E7EEF6"))
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.defaultTextEncodingName = "UTF-8"
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    pageLoaded = true
                                }
                            }
                            loadDataWithBaseURL(
                                "https://tile.openstreetmap.org/",
                                mapHtml,
                                "text/html",
                                "UTF-8",
                                null,
                            )
                            webViewRef = this
                        }
                    },
                )
            } else {
                OfflineSchematicRouteMap(
                    originLat = originLat,
                    originLon = originLon,
                    destLat = destLat,
                    destLon = destLon,
                    currentLat = currentLat,
                    currentLon = currentLon,
                    points = points,
                    isOverdue = isOverdue,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Top-left live/offline badge pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(999.dp),
                color = NavyDeep.copy(alpha = 0.84f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!isOnline) {
                        Icon(
                            imageVector = Icons.Rounded.SignalWifiOff,
                            contentDescription = "Offline schematic map",
                            tint = AmberBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Offline Radar • 500 m Geofence",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isOverdue) Color(0xFFEF4444) else SafeEmeraldBright)
                        )
                        Text(
                            text = "OSM Live • 500 m Geofence",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            // Top-right fit-route button
            if (isOnline) {
                FilledTonalIconButton(
                    onClick = {
                        webViewRef?.evaluateJavascript(
                            "if (window.fitRoute) { window.fitRoute(); }",
                            null,
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .testTag("map_fit_route_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitScreen,
                        contentDescription = "Fit route on map",
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineSchematicRouteMap(
    originLat: Double,
    originLon: Double,
    destLat: Double,
    destLon: Double,
    currentLat: Double,
    currentLon: Double,
    points: List<TripPointEntity>,
    isOverdue: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 10f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse_radius",
    )

    Canvas(
        modifier = modifier
            .background(NavyInk)
            .padding(24.dp)
    ) {
        val allLats = listOf(originLat, destLat, currentLat) + points.map { it.latitude }
        val allLons = listOf(originLon, destLon, currentLon) + points.map { it.longitude }
        val minLat = allLats.minOrNull() ?: originLat
        val maxLat = allLats.maxOrNull() ?: destLat
        val minLon = allLons.minOrNull() ?: originLon
        val maxLon = allLons.maxOrNull() ?: destLon
        val latSpan = (maxLat - minLat).coerceAtLeast(0.01)
        val lonSpan = (maxLon - minLon).coerceAtLeast(0.01)
        val pad = 40f

        fun toOffset(lat: Double, lon: Double): Offset {
            val x = pad + ((lon - minLon) / lonSpan).toFloat() * (size.width - pad * 2)
            val y = size.height - pad - ((lat - minLat) / latSpan).toFloat() * (size.height - pad * 2)
            return Offset(x, y)
        }

        // Subtle radar grid
        val gridColor = Color.White.copy(alpha = 0.08f)
        for (i in 1..4) {
            val x = size.width * i / 5f
            val y = size.height * i / 5f
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
        }

        val originPt = toOffset(originLat, originLon)
        val destPt = toOffset(destLat, destLon)
        val currPt = toOffset(currentLat, currentLon)

        // Planned dashed corridor
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = originPt,
            end = destPt,
            strokeWidth = 5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f),
            cap = StrokeCap.Round,
        )

        // Traveled breadcrumbs
        if (points.size >= 2) {
            for (i in 0 until points.lastIndex) {
                drawLine(
                    color = AmberBright,
                    start = toOffset(points[i].latitude, points[i].longitude),
                    end = toOffset(points[i + 1].latitude, points[i + 1].longitude),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                )
            }
        } else {
            drawLine(
                color = AmberBright,
                start = originPt,
                end = currPt,
                strokeWidth = 6f,
                cap = StrokeCap.Round,
            )
        }

        // 500 m geofence ring around destination
        drawCircle(
            color = SafeEmeraldBright.copy(alpha = 0.2f),
            radius = 36f,
            center = destPt,
        )
        drawCircle(
            color = SafeEmeraldBright,
            radius = 36f,
            center = destPt,
            style = Stroke(width = 3f),
        )

        // Origin pin
        drawCircle(color = Color(0xFF60A5FA), radius = 10f, center = originPt)
        // Destination pin
        drawCircle(color = SafeEmeraldBright, radius = 12f, center = destPt)

        // Current pulsing beacon
        val beaconColor = if (isOverdue) Color(0xFFEF4444) else AmberBright
        drawCircle(color = beaconColor.copy(alpha = 0.28f), radius = pulse, center = currPt)
        drawCircle(color = beaconColor, radius = 11f, center = currPt)
        drawCircle(color = Color.White, radius = 4.5f, center = currPt)
    }
}

private fun escapeJs(value: String): String =
    value.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")

private fun buildLeafletHtml(
    originLat: Double,
    originLon: Double,
    originLabel: String,
    destLat: Double,
    destLon: Double,
    destLabel: String,
    currentLat: Double,
    currentLon: Double,
    geofenceMeters: Double,
): String = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <style>
    html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #e7eef6; }
    .leaflet-tile { border: 0 !important; outline: 0 !important; }
    .leaflet-pane img { max-width: none !important; max-height: none !important; }
    .pulse-dot {
      width: 16px; height: 16px; border-radius: 50%;
      background: #f59e0b; border: 3px solid #ffffff;
      box-shadow: 0 0 0 8px rgba(245, 158, 11, 0.30);
    }
    .pulse-dot.overdue {
      background: #ef4444;
      box-shadow: 0 0 0 10px rgba(239, 68, 68, 0.38);
    }
  </style>
</head>
<body>
  <div id="map"></div>
  <script>
    const origin = [$originLat, $originLon];
    const dest = [$destLat, $destLon];
    const map = L.map('map', { zoomControl: false, attributionControl: true });

    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OSM'
    }).addTo(map);

    const plannedLine = L.polyline([origin, dest], {
      color: '#0f2744', weight: 3, opacity: 0.55, dashArray: '8, 8'
    }).addTo(map);

    const traveledLine = L.polyline([origin, [$currentLat, $currentLon]], {
      color: '#d97706', weight: 4.5, opacity: 0.95
    }).addTo(map);

    L.circle(dest, {
      radius: $geofenceMeters,
      color: '#0b875b',
      fillColor: '#10b981',
      fillOpacity: 0.18,
      weight: 2
    }).addTo(map);

    L.circleMarker(origin, {
      radius: 7, fillColor: '#2563eb', color: '#fff', weight: 2.5, fillOpacity: 1
    }).bindPopup('Start: $originLabel').addTo(map);

    L.circleMarker(dest, {
      radius: 8, fillColor: '#0b875b', color: '#fff', weight: 2.5, fillOpacity: 1
    }).bindPopup('Destination: $destLabel (500 m geofence)').addTo(map);

    const currentIcon = L.divIcon({
      className: '',
      html: '<div id="livePin" class="pulse-dot"></div>',
      iconSize: [22, 22],
      iconAnchor: [11, 11]
    });
    const currentMarker = L.marker([$currentLat, $currentLon], { icon: currentIcon }).addTo(map);

    window.fitRoute = function() {
      map.fitBounds(plannedLine.getBounds().pad(0.22));
    };

    window.updateJourney = function(lat, lon, trail, isOverdue) {
      currentMarker.setLatLng([lat, lon]);
      if (Array.isArray(trail) && trail.length >= 2) {
        traveledLine.setLatLngs(trail);
      } else {
        traveledLine.setLatLngs([origin, [lat, lon]]);
      }
      const pin = document.getElementById('livePin');
      if (pin) {
        if (isOverdue) pin.classList.add('overdue');
        else pin.classList.remove('overdue');
      }
    };

    window.fitRoute();
  </script>
</body>
</html>
""".trimIndent()
