package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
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
import androidx.compose.foundation.shape.CircleShape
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
import java.io.InputStreamReader

object MapAssetsManager {
    @Volatile
    private var leafletJs: String? = null
    @Volatile
    private var leafletCss: String? = null

    fun getLeafletJs(context: Context): String {
        return leafletJs ?: synchronized(this) {
            leafletJs ?: runCatching {
                context.assets.open("leaflet/leaflet.js").use { inputStream ->
                    InputStreamReader(inputStream).readText()
                }
            }.getOrDefault("").also { leafletJs = it }
        }
    }

    fun getLeafletCss(context: Context): String {
        return leafletCss ?: synchronized(this) {
            leafletCss ?: runCatching {
                context.assets.open("leaflet/leaflet.css").use { inputStream ->
                    InputStreamReader(inputStream).readText()
                }
            }.getOrDefault("").also { leafletCss = it }
        }
    }
}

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
    originAddress: String = "",
    status: String = "transit",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val trackLat = currentLat ?: destLat
    val trackLng = currentLng ?: destLng

    val resolvedOriginAddress = if (originAddress.isNotBlank()) originAddress else "$originCity Freight Terminal, Logistics Hub"
    val resolvedDropAddress = if (dropAddress.isNotBlank()) dropAddress else "$destCity Logistics Center, Main Corridor"

    // Load bundled local assets with fallback
    val localJs = remember { MapAssetsManager.getLeafletJs(context) }
    val localCss = remember { MapAssetsManager.getLeafletCss(context) }

    val htmlContent = remember(originLat, originLng, destLat, destLng, originCity, destCity, resolvedOriginAddress, resolvedDropAddress) {
        val oCityEsc = originCity.replace("'", "\\'")
        val dCityEsc = destCity.replace("'", "\\'")
        val oAddrEsc = resolvedOriginAddress.replace("'", "\\'")
        val dAddrEsc = resolvedDropAddress.replace("'", "\\'")

        val cssBlock = if (localCss.isNotBlank()) {
            "<style>\n$localCss\n</style>"
        } else {
            "<link rel=\"stylesheet\" href=\"https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css\"/>"
        }

        val jsBlock = if (localJs.isNotBlank()) {
            "<script>\n$localJs\n</script>"
        } else {
            "<script src=\"https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js\"></script>"
        }

        """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
  $cssBlock
  $jsBlock
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html, body {
      width: 100%; height: 100%;
      background-color: #1A1D1A;
      overflow: hidden;
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
    }
    #map {
      width: 100%; height: 100%;
      position: absolute; top: 0; left: 0;
      background-color: #1A1D1A;
      z-index: 2;
    }
    .leaflet-container {
      background: #1A1D1A !important;
    }
    .hub-label {
      background: rgba(22, 24, 21, 0.9) !important;
      border: 1px solid #10B981 !important;
      color: #FFFFFF !important;
      border-radius: 6px !important;
      padding: 3px 7px !important;
      font-size: 11px !important;
      font-weight: bold !important;
      box-shadow: 0 2px 6px rgba(0,0,0,0.5) !important;
    }
    .hub-label-dest {
      background: rgba(22, 24, 21, 0.9) !important;
      border: 1px solid #EF4444 !important;
      color: #FFFFFF !important;
      border-radius: 6px !important;
      padding: 3px 7px !important;
      font-size: 11px !important;
      font-weight: bold !important;
      box-shadow: 0 2px 6px rgba(0,0,0,0.5) !important;
    }
    .leaflet-popup-content-wrapper {
      background: #222521 !important;
      color: #F3F4F6 !important;
      border: 1px solid #10B981 !important;
      border-radius: 8px !important;
      font-size: 11px !important;
      box-shadow: 0 4px 12px rgba(0,0,0,0.4) !important;
    }
    .leaflet-popup-tip { background: #222521 !important; }
  </style>
</head>
<body>
  <div id="map"></div>
  <script>
    function initializeMap() {
      try {
        if (typeof L === 'undefined') {
          console.error("Leaflet library not loaded");
          return;
        }

        var map = L.map('map', {
          zoomControl: false,
          attributionControl: false,
          fadeAnimation: true,
          zoomAnimation: true
        });

        // 1. High-Performance Tile Layer (CartoDB Voyager) with OSM Fallback
        var tileLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
          subdomains: 'abcd',
          maxZoom: 19
        });
        tileLayer.on('tileerror', function() {
          // Automatic failover to standard OSM tiles if CartoDB experiences packet loss
          L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);
        });
        tileLayer.addTo(map);

        var startPt = [$originLat, $originLng];
        var endPt = [$destLat, $destLng];

        // 2. Focused Circular Starting Place (Radar/Coverage Zone + Inner Pin)
        L.circle(startPt, {
          radius: 1800,
          color: '#10B981',
          weight: 1.5,
          fillColor: '#10B981',
          fillOpacity: 0.18
        }).addTo(map);

        var startMarker = L.circleMarker(startPt, {
          radius: 8,
          fillColor: '#10B981',
          color: '#FFFFFF',
          weight: 2.5,
          fillOpacity: 1
        }).addTo(map);
        startMarker.bindTooltip('$oCityEsc (Start)', {
          permanent: true,
          direction: 'top',
          className: 'hub-label',
          offset: [0, -10]
        });

        // 3. Focused Circular Ending Place (Arrival Zone + Inner Pin)
        L.circle(endPt, {
          radius: 1800,
          color: '#EF4444',
          weight: 1.5,
          fillColor: '#EF4444',
          fillOpacity: 0.18
        }).addTo(map);

        var endMarker = L.circleMarker(endPt, {
          radius: 9,
          fillColor: '#EF4444',
          color: '#FFFFFF',
          weight: 2.5,
          fillOpacity: 1
        }).addTo(map);
        endMarker.bindTooltip('$dCityEsc (Dest)', {
          permanent: true,
          direction: 'bottom',
          className: 'hub-label-dest',
          offset: [0, 10]
        });

        // 4. Baseline corridor line (instant rendering)
        var baselineLine = L.polyline([startPt, endPt], {
          color: '#10B981',
          weight: 3.5,
          opacity: 0.5,
          dashArray: '6, 8',
          lineCap: 'round'
        }).addTo(map);

        // Auto-fit strictly to starting and ending place circles
        var bounds = L.latLngBounds([startPt, endPt]);
        map.fitBounds(bounds, { padding: [38, 38], maxZoom: 13 });

        // 5. Query Real Truck Highway Driving Route (OSRM)
        var osrmUrl = 'https://router.project-osrm.org/route/v1/driving/' + $originLng + ',' + $originLat + ';' + $destLng + ',' + $destLat + '?overview=full&geometries=geojson';
        fetch(osrmUrl)
          .then(function(res) { return res.json(); })
          .then(function(data) {
            if (data && data.routes && data.routes.length > 0) {
              var coordinates = data.routes[0].geometry.coordinates;
              var roadCoords = coordinates.map(function(c) { return [c[1], c[0]]; });
              map.removeLayer(baselineLine);

              // Multi-layered Highway Polyline (Casing + Core)
              L.polyline(roadCoords, {
                color: '#064E3B',
                weight: 6,
                opacity: 0.85
              }).addTo(map);

              var highwayLine = L.polyline(roadCoords, {
                color: '#10B981',
                weight: 4,
                opacity: 0.95
              }).addTo(map);

              map.fitBounds(highwayLine.getBounds(), { padding: [38, 38], maxZoom: 13 });
            }
          })
          .catch(function(err) {
            console.log("OSRM query skipped, keeping corridor highway polyline:", err);
          });

        // Staggered size invalidation for Compose nested scrolling
        setTimeout(function() { map.invalidateSize(); }, 150);
        setTimeout(function() { map.invalidateSize(); }, 450);
        setTimeout(function() { map.invalidateSize(); }, 900);
      } catch (err) {
        console.error("Map initialization exception:", err);
      }
    }

    if (document.readyState === 'complete' || document.readyState === 'interactive') {
      initializeMap();
    } else {
      window.addEventListener('DOMContentLoaded', initializeMap);
    }
    window.addEventListener('load', function() {
      setTimeout(initializeMap, 150);
    });
  </script>
</body>
</html>
        """.trimIndent()
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.brand.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            // Focused Circle-based Map Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(Color(0xFF1A1D1A)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(0xFF1A1D1A.toInt())
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                allowFileAccess = true
                                allowContentAccess = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                cacheMode = WebSettings.LOAD_DEFAULT
                                userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36 SmartFleet/1.0"
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript("if (typeof map !== 'undefined') { map.invalidateSize(); }", null)
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    Log.d("SmartFleetMap", "${consoleMessage?.message()} -- line ${consoleMessage?.lineNumber()}")
                                    return true
                                }
                            }
                            tag = "$originCity-$destCity-$originLat-$destLat"
                            loadDataWithBaseURL("https://openstreetmap.org", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        val currentTag = webView.tag as? String
                        val newTag = "$originCity-$destCity-$originLat-$destLat"
                        if (currentTag != newTag) {
                            webView.tag = newTag
                            webView.loadDataWithBaseURL("https://openstreetmap.org", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                )
            }

            // Freight Corridor & Hub Details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Corridor Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.brandLight,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.brand),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (status.equals("delivered", true)) "Freight Delivered · Corridor Closed" else "National Freight Corridor · $originCity → $destCity",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brand,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Origin & Destination Hub Locations
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Starting Hub
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Start: $originCity Logistics Hub",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = colors.text,
                            )
                            Text(
                                text = resolvedOriginAddress,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }

                    // Destination Hub
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Destination: $destCity Terminal Hub",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = colors.text,
                            )
                            Text(
                                text = resolvedDropAddress,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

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
