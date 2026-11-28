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

    val htmlContent = remember(originLat, originLng, destLat, destLng) {
        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html><head>")
        sb.append("<meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'/>")
        sb.append("<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>")
        sb.append("<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>")
        sb.append("<style>")
        sb.append("html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background-color: #161815; }")
        sb.append(".leaflet-container { background-color: #161815; }")
        sb.append(".leaflet-popup-content-wrapper { background: #1F211E; color: #FFF; border: 1px solid #34D399; font-size: 11px; }")
        sb.append(".leaflet-popup-tip { background: #1F211E; }")
        sb.append("</style></head><body><div id='map'></div><script>")
        sb.append("var map = L.map('map', { zoomControl: false, attributionControl: false });")
        sb.append("L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', { maxZoom: 19 }).addTo(map);")
        sb.append("var startPt = [").append(originLat).append(", ").append(originLng).append("];")
        sb.append("var endPt = [").append(destLat).append(", ").append(destLng).append("];")
        sb.append("var path = L.polyline([startPt, endPt], { color: '#10B981', weight: 4, opacity: 0.9, dashArray: '6, 8' }).addTo(map);")
        sb.append("L.circleMarker(startPt, { radius: 7, fillColor: '#34D399', color: '#FFF', weight: 2, fillOpacity: 1 }).addTo(map).bindPopup('<b>Start:</b> ").append(originCity).append("');")
        sb.append("L.circleMarker(endPt, { radius: 8, fillColor: '#EF4444', color: '#FFF', weight: 2, fillOpacity: 1 }).addTo(map).bindPopup('<b>End:</b> ").append(destCity).append("');")
        sb.append("map.fitBounds(L.latLngBounds([startPt, endPt]), { padding: [35, 35] });")
        sb.append("</script></body></html>")
        sb.toString()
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
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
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
