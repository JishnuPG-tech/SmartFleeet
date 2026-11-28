package com.example.ui.components

import com.example.i18n.LocalAppStrings

import android.annotation.SuppressLint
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    receiverName: String = "",
    dropAddress: String = "",
    status: String = "transit",
    speedKmh: Double = 0.0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current

    val centerLat = currentLat ?: ((originLat + destLat) / 2.0)
    val centerLng = currentLng ?: ((originLng + destLng) / 2.0)

    val truckJs = if (currentLat != null && currentLng != null) {
        """
        var truckIcon = L.divIcon({
            html: '<div style="background:#2A6049;width:24px;height:24px;border-radius:50%;border:3px solid #FFF;box-shadow:0 2px 6px rgba(0,0,0,0.3);display:flex;align-items:center;justify-content:center;color:#FFF;font-size:12px;">🚚</div>',
            className: '',
            iconSize: [24, 24],
            iconAnchor: [12, 12]
        });
        L.marker([$currentLat, $currentLng], { icon: truckIcon }).addTo(map).bindPopup('Driver Location');
        """.trimIndent()
    } else {
        ""
    }

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                body, html, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #E8ECE9; overflow: hidden; }
                .leaflet-control-attribution { display: none; }
                .google-btn {
                    position: absolute;
                    top: 10px;
                    left: 10px;
                    z-index: 1000;
                    background: #FFFFFF;
                    color: #1A73E8;
                    padding: 5px 10px;
                    border-radius: 6px;
                    font-family: sans-serif;
                    font-size: 12px;
                    font-weight: bold;
                    box-shadow: 0 1px 4px rgba(0,0,0,0.3);
                    text-decoration: none;
                }
            </style>
        </head>
        <body>
            <a class="google-btn" href="https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng" target="_blank">Maps ↗</a>
            <div id="map"></div>
            <script>
                var map = L.map('map', { zoomControl: false, attributionControl: false }).setView([$centerLat, $centerLng], 8);
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 18
                }).addTo(map);

                var startIcon = L.divIcon({
                    html: '<div style="background:#4A6B5D;width:16px;height:16px;border-radius:50%;border:2px solid #FFF;"></div>',
                    className: '',
                    iconSize: [16, 16],
                    iconAnchor: [8, 8]
                });

                var endIcon = L.divIcon({
                    html: '<div style="background:#D93829;width:18px;height:18px;border-radius:50%;border:2px solid #FFF;"></div>',
                    className: '',
                    iconSize: [18, 18],
                    iconAnchor: [9, 9]
                });

                L.marker([$originLat, $originLng], { icon: startIcon }).addTo(map);
                L.marker([$destLat, $destLng], { icon: endIcon }).addTo(map);

                var route = L.polyline([[$originLat, $originLng], [$destLat, $destLng]], {
                    color: '#386657',
                    weight: 5,
                    dashArray: '8, 6'
                }).addTo(map);

                $truckJs

                map.fitBounds(route.getBounds(), { padding: [30, 30] });
            </script>
        </body>
        </html>
    """.trimIndent()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            // 1. Google Map View Container at Top (Matching Image 2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(Color(0xFFE8ECE9)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        try {
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                setBackgroundColor(0xFFE8ECE9.toInt())
                                webViewClient = object : WebViewClient() {}
                                loadDataWithBaseURL("https://openstreetmap.org", html, "text/html", "UTF-8", null)
                            }
                        } catch (e: Throwable) {
                            android.view.View(ctx)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
            }

            // 2. Details and Action Section below Map (Matching Image 2)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Status Pill
                val statusText = when (status.lowercase()) {
                    "transit" -> "Live · ${speedKmh.toInt().coerceAtLeast(40)} km/h"
                    "delivered" -> "Delivered · Complete"
                    "loading" -> "Loading at Hub"
                    "arriving" -> "Arriving at Destination"
                    else -> "Dispatched"
                }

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
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brand,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Destination / Consignee Title
                val displayTitle = if (receiverName.isNotBlank()) receiverName else "$destCity Logistics Hub"
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )

                // Address Subtitle
                val displayAddress = if (dropAddress.isNotBlank()) {
                    dropAddress
                } else {
                    "Main Terminal Road, $destCity, Kerala"
                }
                Text(
                    text = displayAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.height(4.dp))

                // Primary Action: Get Directions in Google Maps
                Button(
                    onClick = {
                        val navUri = if (currentLat != null && currentLng != null) {
                            Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$currentLat,$currentLng&destination=$destLat,$destLng&travelmode=driving")
                        } else {
                            Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
                        }
                        val mapIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                            setPackage("com.google.android.apps.maps")
                        }
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=driving")
                            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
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
                    val strings = LocalAppStrings.current
                    Text(
                        text = strings.getDirections,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
