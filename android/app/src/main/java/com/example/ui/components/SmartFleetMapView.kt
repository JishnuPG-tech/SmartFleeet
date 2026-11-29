package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
    originAddress: String = "",
    status: String = "transit",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val trackLat = currentLat ?: destLat
    val trackLng = currentLng ?: destLng

    // Leaflet HTML with inlined coordinate parameters and relative asset paths
    val htmlContent = remember(originLat, originLng, destLat, destLng, originCity, destCity) {
        val oCityEsc = originCity.replace("'", "\\'")
        val dCityEsc = destCity.replace("'", "\\'")
        """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
  <link rel="stylesheet" href="leaflet.css"/>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html, body {
      width: 100%; height: 100%;
      background-color: transparent;
      overflow: hidden;
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
    }
    #map {
      width: 100%; height: 100%;
      position: absolute; top: 0; left: 0;
      background-color: transparent;
    }
    .leaflet-container {
      background: transparent !important;
    }
    .hub-badge-start {
      background: #064E3B !important;
      border: 1.5px solid #10B981 !important;
      color: #ECFDF5 !important;
      border-radius: 8px !important;
      padding: 3px 8px !important;
      font-size: 11px !important;
      font-weight: 700 !important;
      box-shadow: 0 4px 10px rgba(0, 0, 0, 0.6) !important;
      white-space: nowrap !important;
    }
    .hub-badge-dest {
      background: #7F1D1D !important;
      border: 1.5px solid #EF4444 !important;
      color: #FEF2F2 !important;
      border-radius: 8px !important;
      padding: 3px 8px !important;
      font-size: 11px !important;
      font-weight: 700 !important;
      box-shadow: 0 4px 10px rgba(0, 0, 0, 0.6) !important;
      white-space: nowrap !important;
    }
    .leaflet-tooltip-top:before { border-top-color: #10B981 !important; }
    .leaflet-tooltip-bottom:before { border-bottom-color: #EF4444 !important; }
  </style>
  <script src="leaflet.js"></script>
</head>
<body>
  <div id="map"></div>
  <script>
    function init() {
      if (typeof L === 'undefined') {
        return;
      }
      var map = L.map('map', {
        zoomControl: false,
        attributionControl: false,
        fadeAnimation: true,
        zoomAnimation: true
      });

      var tiles = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
        subdomains: 'abcd',
        maxZoom: 19
      });
      tiles.on('tileerror', function() {
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);
      });
      tiles.addTo(map);

      var startPt = [$originLat, $originLng];
      var endPt = [$destLat, $destLng];

      // 1. Origin Radar Circle & Marker
      L.circle(startPt, {
        radius: 2200,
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
      startMarker.bindTooltip('$oCityEsc', {
        permanent: true,
        direction: 'top',
        className: 'hub-badge-start',
        offset: [0, -10]
      });

      // 2. Destination Arrival Zone Circle & Marker
      L.circle(endPt, {
        radius: 2200,
        color: '#EF4444',
        weight: 1.5,
        fillColor: '#EF4444',
        fillOpacity: 0.18
      }).addTo(map);

      var endMarker = L.circleMarker(endPt, {
        radius: 8,
        fillColor: '#EF4444',
        color: '#FFFFFF',
        weight: 2.5,
        fillOpacity: 1
      }).addTo(map);
      endMarker.bindTooltip('$dCityEsc', {
        permanent: true,
        direction: 'bottom',
        className: 'hub-badge-dest',
        offset: [0, 10]
      });

      // 3. Baseline Highway Corridor Line
      var baselineLine = L.polyline([startPt, endPt], {
        color: '#10B981',
        weight: 3.5,
        opacity: 0.6,
        dashArray: '6, 8',
        lineCap: 'round'
      }).addTo(map);

      map.fitBounds(L.latLngBounds([startPt, endPt]), { padding: [36, 36], maxZoom: 13 });

      // 4. Real Truck Highway Route via OSRM
      var osrmUrl = 'https://router.project-osrm.org/route/v1/driving/' + $originLng + ',' + $originLat + ';' + $destLng + ',' + $destLat + '?overview=full&geometries=geojson';
      fetch(osrmUrl)
        .then(function(r) { return r.json(); })
        .then(function(data) {
          if (data && data.routes && data.routes.length > 0) {
            var coords = data.routes[0].geometry.coordinates.map(function(c) { return [c[1], c[0]]; });
            map.removeLayer(baselineLine);

            L.polyline(coords, {
              color: '#064E3B',
              weight: 6,
              opacity: 0.85
            }).addTo(map);

            var highwayLine = L.polyline(coords, {
              color: '#10B981',
              weight: 4,
              opacity: 0.95
            }).addTo(map);

            map.fitBounds(highwayLine.getBounds(), { padding: [36, 36], maxZoom: 13 });
          }
        })
        .catch(function(e) {
          console.log('OSRM route query skipped:', e);
        });

      setTimeout(function() { map.invalidateSize(); }, 150);
      setTimeout(function() { map.invalidateSize(); }, 500);
      setTimeout(function() { map.invalidateSize(); }, 1000);
    }

    if (document.readyState === 'complete' || document.readyState === 'interactive') {
      init();
    } else {
      window.addEventListener('DOMContentLoaded', init);
    }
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
            // High-Tech Dual Layer Map (Native Vector Canvas + OpenStreetMap WebView Overlay)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(Color(0xFF0F172A)),
            ) {
                // Layer 1: Instant Native Vector Logistics Map (Zero Latency, NEVER Black)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Grid lines for high-tech logistics look
                    val gridSpacing = 40.dp.toPx()
                    var x = 0f
                    while (x < w) {
                        drawLine(
                            color = Color(0xFF1E293B).copy(alpha = 0.6f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1f,
                        )
                        x += gridSpacing
                    }
                    var y = 0f
                    while (y < h) {
                        drawLine(
                            color = Color(0xFF1E293B).copy(alpha = 0.6f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f,
                        )
                        y += gridSpacing
                    }

                    // Positions: Start bottom-left area, Dest top-right area (Kerala corridor orientation)
                    val startCenter = Offset(w * 0.28f, h * 0.72f)
                    val destCenter = Offset(w * 0.72f, h * 0.28f)

                    // Real highway corridor curve (NH-66 gentle freight curve)
                    val control1 = Offset(w * 0.38f, h * 0.48f)
                    val control2 = Offset(w * 0.58f, h * 0.36f)

                    val routePath = Path().apply {
                        moveTo(startCenter.x, startCenter.y)
                        cubicTo(control1.x, control1.y, control2.x, control2.y, destCenter.x, destCenter.y)
                    }

                    // Road Casing (Heavy Asphalt)
                    drawPath(
                        path = routePath,
                        color = Color(0xFF064E3B),
                        style = Stroke(width = 7.dp.toPx()),
                    )

                    // Highway Core (Emerald Corridor)
                    drawPath(
                        path = routePath,
                        color = Color(0xFF10B981),
                        style = Stroke(
                            width = 3.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 12f), 0f),
                        ),
                    )

                    // 1. Origin Radar Coverage Circle (Emerald)
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.18f),
                        radius = 28.dp.toPx(),
                        center = startCenter,
                    )
                    drawCircle(
                        color = Color(0xFF10B981),
                        radius = 28.dp.toPx(),
                        center = startCenter,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0xFF10B981),
                        radius = 7.dp.toPx(),
                        center = startCenter,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5.dp.toPx(),
                        center = startCenter,
                    )

                    // 2. Destination Arrival Zone Circle (Crimson)
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = 0.18f),
                        radius = 28.dp.toPx(),
                        center = destCenter,
                    )
                    drawCircle(
                        color = Color(0xFFEF4444),
                        radius = 28.dp.toPx(),
                        center = destCenter,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0xFFEF4444),
                        radius = 7.dp.toPx(),
                        center = destCenter,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5.dp.toPx(),
                        center = destCenter,
                    )
                }

                // Origin & Destination Labels in Native Canvas
                Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    // Start Hub Label
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF064E3B).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color(0xFF10B981)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 4.dp),
                    ) {
                        Text(
                            text = originCity,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFECFDF5),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }

                    // Destination Hub Label
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF7F1D1D).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 16.dp, top = 4.dp),
                    ) {
                        Text(
                            text = destCity,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFEF2F2),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }

                    // Centered Highway Shield Badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Text(
                            text = "NH-66 FREIGHT CORRIDOR",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // Layer 2: OpenStreetMap WebView with Transparent Background (Augments seamlessly)
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = true
                                allowContentAccess = true
                                allowFileAccessFromFileURLs = true
                                allowUniversalAccessFromFileURLs = true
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
                            tag = "$originCity-$destCity-$originLat-$destLat"
                            loadDataWithBaseURL("file:///android_asset/leaflet/", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        val currentTag = webView.tag as? String
                        val newTag = "$originCity-$destCity-$originLat-$destLat"
                        if (currentTag != newTag) {
                            webView.tag = newTag
                            webView.loadDataWithBaseURL("file:///android_asset/leaflet/", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                )
            }

            // Clean Actions & Highway Corridor Badge (NO green/red dots, NO hub texts)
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
