package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.LocalVahanColors

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SmartFleetMapView(
    originCity: String,
    originLat: Double,
    originLng: Double,
    destCity: String,
    destLat: Double,
    destLng: Double,
    currentLat: Double? = null,
    currentLng: Double? = null,
    receiverName: String = "",
    dropAddress: String = "",
    status: String = "transit",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val trackLat = currentLat ?: destLat
    val trackLng = currentLng ?: destLng

    // Self-contained, resilient OpenStreetMap Leaflet HTML with instant SVG fallback
    val htmlContent = remember(originLat, originLng, destLat, destLng, originCity, destCity) {
        val oCity = originCity.replace("'", "\'")
        val dCity = destCity.replace("'", "\'")
        """
<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
  <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.css"/>
  <script src="https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.js"></script>
  <style>
    * { box-sizing: border-box; }
    html, body { height: 100%; width: 100%; margin: 0; padding: 0; background: #161815; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; overflow: hidden; }
    #map { height: 100%; width: 100%; position: absolute; top: 0; left: 0; z-index: 10; background: #161815; }
    .leaflet-container { background: #161815 !important; }
    .route-svg-bg { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 1; pointer-events: none; }
    .city-tag {
      position: absolute; padding: 4px 8px; border-radius: 6px; font-size: 11px; font-weight: bold; color: #FFF;
      box-shadow: 0 2px 8px rgba(0,0,0,0.4); z-index: 20; pointer-events: none;
    }
    .tag-start { background: #059669; border: 1px solid #34D399; }
    .tag-end { background: #DC2626; border: 1px solid #F87171; }
    .leaflet-popup-content-wrapper { background: #1F211E !important; color: #FFF !important; border: 1px solid #10B981 !important; border-radius: 8px !important; font-size: 11px !important; }
    .leaflet-popup-tip { background: #1F211E !important; }
  </style>
</head>
<body>
  <div id="map"></div>
  <svg class="route-svg-bg" width="100%" height="100%" xmlns="http://www.w3.org/2000/svg">
    <defs>
      <pattern id="grid" width="24" height="24" patternUnits="userSpaceOnUse">
        <path d="M 24 0 L 0 0 0 24" fill="none" stroke="#222521" stroke-width="1"/>
      </pattern>
    </defs>
    <rect width="100%" height="100%" fill="url(#grid)" />
    <!-- Route Line -->
    <line x1="22%" y1="72%" x2="78%" y2="28%" stroke="#10B981" stroke-width="4" stroke-dasharray="6,6" stroke-linecap="round"/>
    <!-- Origin Marker -->
    <circle cx="22%" cy="72%" r="8" fill="#10B981" stroke="#FFFFFF" stroke-width="2.5"/>
    <!-- Destination Marker -->
    <circle cx="78%" cy="28%" r="9" fill="#EF4444" stroke="#FFFFFF" stroke-width="2.5"/>
  </svg>

  <script>
    function renderMap() {
      try {
        if (typeof L === 'undefined') {
          return;
        }
        var map = L.map('map', {
          zoomControl: false,
          attributionControl: false
        });
        
        var tiles = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
          maxZoom: 19
        }).addTo(map);

        var startPt = [$originLat, $originLng];
        var endPt = [$destLat, $destLng];

        var routeLine = L.polyline([startPt, endPt], {
          color: '#10B981',
          weight: 4,
          opacity: 0.95,
          dashArray: '6, 8',
          lineCap: 'round'
        }).addTo(map);

        L.circleMarker(startPt, {
          radius: 8,
          fillColor: '#10B981',
          color: '#FFFFFF',
          weight: 2.5,
          fillOpacity: 1
        }).addTo(map).bindPopup('<b>Start:</b> $oCity');

        L.circleMarker(endPt, {
          radius: 9,
          fillColor: '#EF4444',
          color: '#FFFFFF',
          weight: 2.5,
          fillOpacity: 1
        }).addTo(map).bindPopup('<b>End:</b> $dCity');

        var bounds = L.latLngBounds([startPt, endPt]);
        map.fitBounds(bounds, { padding: [35, 35] });

        // Repeated invalidateSize to avoid zero-dimension WebKit blanking
        setTimeout(function() { map.invalidateSize(); }, 150);
        setTimeout(function() { map.invalidateSize(); }, 400);
        setTimeout(function() { map.invalidateSize(); }, 800);
      } catch (e) {
        console.error("OSM Init error:", e);
      }
    }

    if (document.readyState === 'complete' || document.readyState === 'interactive') {
      renderMap();
    } else {
      window.addEventListener('DOMContentLoaded', renderMap);
    }
    window.addEventListener('load', function() {
      setTimeout(renderMap, 200);
    });
  </script>
</body>
</html>
        """.trimIndent()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            // Real OpenStreetMap Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(Color(0xFF161815)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(0xFF161815.toInt())
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = true
                            settings.allowContentAccess = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            webViewClient = WebViewClient()
                            loadDataWithBaseURL("https://openstreetmap.org", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL("https://openstreetmap.org", htmlContent, "text/html", "UTF-8", null)
                    },
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                )
            }

            // Details and Action Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.brandLight,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.brand),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (status.equals("delivered", true)) "Delivered · Complete" else "Live Route · $originCity → $destCity",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brand,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                val displayTitle = if (receiverName.isNotBlank()) receiverName else "$destCity Logistics Hub"
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )

                val displayAddress = if (dropAddress.isNotBlank()) dropAddress else "Main Logistics Corridor, $destCity"
                Text(
                    text = displayAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.height(6.dp))

                // Action 1: Live Track in Google Maps APK
                Button(
                    onClick = {
                        val label = Uri.encode(if (currentLat != null) "Live Driver Location ($status)" else "$destCity Terminal")
                        val mapsUri = Uri.parse("geo:$trackLat,$trackLng?q=$trackLat,$trackLng($label)&z=16")
                        val mapIntent = Intent(Intent.ACTION_VIEW, mapsUri).apply {
                            setPackage("com.google.android.apps.maps")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$trackLat,$trackLng")
                            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brand,
                        contentColor = colors.onBrand,
                    ),
                ) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.liveTrackGoogleMaps,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Action 2: Google Maps Driving Navigation
                OutlinedButton(
                    onClick = {
                        val navUri = if (currentLat != null && currentLng != null) {
                            Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$currentLat,$currentLng&destination=$destLat,$destLng&travelmode=driving")
                        } else {
                            Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
                        }
                        val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                            setPackage("com.google.android.apps.maps")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (navIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(navIntent)
                        } else {
                            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=driving")
                            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            })
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.brand,
                    ),
                    border = BorderStroke(1.dp, colors.brand),
                ) {
                    Icon(
                        Icons.Filled.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.getDirections,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
