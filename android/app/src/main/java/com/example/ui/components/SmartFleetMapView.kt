package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current

    val centerLat = currentLat ?: ((originLat + destLat) / 2.0)
    val centerLng = currentLng ?: ((originLng + destLng) / 2.0)

    val truckMarkerJs = if (currentLat != null && currentLng != null) {
        "var truck = L.circleMarker([$currentLat, $currentLng], { radius: 8, color: '#FFFFFF', fillColor: '#386657', fillOpacity: 1 }).addTo(map).bindPopup('Current Location');"
    } else {
        ""
    }

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                body, html, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #262422; }
                .leaflet-control-attribution { display: none; }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script>
                var map = L.map('map', { zoomControl: false, attributionControl: false }).setView([$centerLat, $centerLng], 8);
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 18
                }).addTo(map);

                var start = L.marker([$originLat, $originLng]).addTo(map).bindPopup('$originCity');
                var end = L.marker([$destLat, $destLng]).addTo(map).bindPopup('$destCity');
                var line = L.polyline([[$originLat, $originLng], [$destLat, $destLng]], {
                    color: '#386657',
                    weight: 5,
                    dashArray: '10, 8'
                }).addTo(map);

                $truckMarkerJs

                map.fitBounds(line.getBounds(), { padding: [24, 24] });
            </script>
        </body>
        </html>
    """.trimIndent()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.brandLight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Navigation,
                            contentDescription = null,
                            tint = colors.brand,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Highway Corridor Route",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                }
                Text(
                    text = "$originCity → $destCity",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        try {
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                loadDataWithBaseURL("https://openstreetmap.org", html, "text/html", "UTF-8", null)
                            }
                        } catch (e: Throwable) {
                            android.view.View(ctx)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                )
            }

            Spacer(Modifier.height(10.dp))

            VahanButton(
                text = "Open Turn-by-Turn in Google Maps",
                icon = Icons.Filled.Navigation,
                style = VahanButtonStyle.PRIMARY,
                onClick = {
                    val gmmIntentUri = Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                        setPackage("com.google.android.apps.maps")
                    }
                    if (mapIntent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(mapIntent)
                    } else {
                        val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=driving")
                        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                    }
                },
                tag = "open_google_maps_btn",
            )
        }
    }
}
