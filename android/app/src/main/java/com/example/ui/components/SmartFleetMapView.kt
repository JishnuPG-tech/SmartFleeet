package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.LocalVahanColors

private fun buildMapHtml(
    leafletCss: String,
    leafletJs: String,
    originLat: Double,
    originLng: Double,
    destLat: Double,
    destLng: Double,
    originCity: String,
    destCity: String,
    isDark: Boolean,
): String {
    val bgHex = if (isDark) "#111827" else "#F3F4F6"
    val tileUrl = if (isDark) {
        "https://{s}.basemaps.cartocdn.com/rastertiles/dark_all/{z}/{x}/{y}{r}.png"
    } else {
        "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    }
    val fallbackUrl = if (isDark) {
        "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    } else {
        "https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png"
    }
    val labelBg = if (isDark) "#1F2937" else "#FFFFFF"
    val labelText = if (isDark) "#F9FAFB" else "#111827"
    val labelBorder = if (isDark) "#374151" else "#E5E7EB"
    val polyColor = if (isDark) "#38BDF8" else "#0284C7"
    val polyCasing = if (isDark) "#0369A1" else "#0A4A6E"

    val safeOrigin = originCity.replace("'", "")
    val safeDest = destCity.replace("'", "")

    return """<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
  <style>
    $leafletCss
  </style>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    html, body {
      width: 100%;
      height: 100%;
      background: $bgHex;
      overflow: hidden;
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
    }
    #map {
      width: 100%;
      height: 100%;
      position: absolute;
      top: 0;
      left: 0;
      z-index: 1;
    }
    .hub-pin-start {
      background: #10B981;
      border: 2.5px solid #FFFFFF;
      border-radius: 50%;
      width: 18px;
      height: 18px;
      box-shadow: 0 2px 8px rgba(0,0,0,0.4);
    }
    .hub-pin-dest {
      background: #EF4444;
      border: 2.5px solid #FFFFFF;
      border-radius: 50%;
      width: 18px;
      height: 18px;
      box-shadow: 0 2px 8px rgba(0,0,0,0.4);
    }
    .hub-label {
      background: $labelBg !important;
      color: $labelText !important;
      border: 1px solid $labelBorder !important;
      border-radius: 6px !important;
      padding: 3px 8px !important;
      font-size: 11px !important;
      font-weight: 600 !important;
      box-shadow: 0 2px 8px rgba(0,0,0,0.2) !important;
      white-space: nowrap !important;
    }
  </style>
  <script>
    $leafletJs
  </script>
</head>
<body>
  <div id="map"></div>
  <script>
    var originLat = $originLat;
    var originLng = $originLng;
    var destLat = $destLat;
    var destLng = $destLng;
    var originCity = '$safeOrigin';
    var destCity = '$safeDest';

    function initMap() {
      if (typeof L === 'undefined') return;

      var map = L.map('map', {
        zoomControl: true,
        attributionControl: false,
        fadeAnimation: true,
        zoomAnimation: true
      });

      var tiles = L.tileLayer('$tileUrl', {
        maxZoom: 19,
        subdomains: 'abcd'
      });
      tiles.on('tileerror', function() {
        L.tileLayer('$fallbackUrl', { maxZoom: 19, subdomains: 'abcd' }).addTo(map);
      });
      tiles.addTo(map);

      var startPt = [originLat, originLng];
      var endPt = [destLat, destLng];

      var startIcon = L.divIcon({
        className: 'hub-pin-start',
        iconSize: [18, 18],
        iconAnchor: [9, 9]
      });
      var startMarker = L.marker(startPt, { icon: startIcon }).addTo(map);
      startMarker.bindTooltip(originCity + ' Hub', {
        permanent: true,
        direction: 'top',
        className: 'hub-label',
        offset: [0, -10]
      });

      var destIcon = L.divIcon({
        className: 'hub-pin-dest',
        iconSize: [18, 18],
        iconAnchor: [9, 9]
      });
      var destMarker = L.marker(endPt, { icon: destIcon }).addTo(map);
      destMarker.bindTooltip(destCity + ' Terminal', {
        permanent: true,
        direction: 'bottom',
        className: 'hub-label',
        offset: [0, 10]
      });

      var highwayLine = L.polyline([startPt, endPt], {
        color: '$polyColor',
        weight: 4,
        opacity: 0.9,
        lineCap: 'round'
      }).addTo(map);

      map.fitBounds(L.latLngBounds([startPt, endPt]), { padding: [36, 36], maxZoom: 14 });

      var osrmUrl = 'https://router.project-osrm.org/route/v1/driving/' + originLng + ',' + originLat + ';' + destLng + ',' + destLat + '?overview=full&geometries=geojson';
      fetch(osrmUrl)
        .then(function(r) { return r.json(); })
        .then(function(data) {
          if (data && data.routes && data.routes.length > 0) {
            var coords = data.routes[0].geometry.coordinates.map(function(c) { return [c[1], c[0]]; });
            map.removeLayer(highwayLine);

            L.polyline(coords, {
              color: '$polyCasing',
              weight: 6,
              opacity: 0.6
            }).addTo(map);

            var routePoly = L.polyline(coords, {
              color: '$polyColor',
              weight: 4,
              opacity: 1
            }).addTo(map);

            map.fitBounds(routePoly.getBounds(), { padding: [36, 36], maxZoom: 14 });
          }
        })
        .catch(function(e) {
          console.log('OSRM routing query skipped');
        });

      setTimeout(function() { map.invalidateSize(); }, 200);
      setTimeout(function() { map.invalidateSize(); }, 600);
      setTimeout(function() { map.invalidateSize(); }, 1200);
    }

    if (document.readyState === 'complete' || document.readyState === 'interactive') {
      initMap();
    } else {
      window.addEventListener('DOMContentLoaded', initMap);
    }
  </script>
</body>
</html>"""
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SmartFleetMapView(
    shipmentId: String = "SHP-2026-001",
    originCity: String = "Kochi",
    destCity: String = "Kozhikode",
    originLat: Double = 9.9312,
    originLng: Double = 76.2673,
    destLat: Double = 11.2588,
    destLng: Double = 75.7804,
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

    val mapHtml = remember(originLat, originLng, destLat, destLng, originCity, destCity, colors.isDark) {
        val leafletCss = try {
            context.assets.open("leaflet/leaflet.css").bufferedReader().use { it.readText() }
        } catch (e: Exception) { "" }

        val leafletJs = try {
            context.assets.open("leaflet/leaflet.js").bufferedReader().use { it.readText() }
        } catch (e: Exception) { "" }

        buildMapHtml(
            leafletCss = leafletCss,
            leafletJs = leafletJs,
            originLat = originLat,
            originLng = originLng,
            destLat = destLat,
            destLng = destLng,
            originCity = originCity,
            destCity = destCity,
            isDark = colors.isDark,
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.divider),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceHighlight)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.statusSuccess)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = originCity,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.text,
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.destructive)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = destCity,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.text,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.brandLight,
                ) {
                    Text(
                        text = if (originCity.contains("Kozhikode") || destCity.contains("Palakkad")) "3 hr 29 min" else "4 hr 15 min",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.brand,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                allowFileAccess = true
                                allowContentAccess = true
                                setSupportZoom(true)
                                builtInZoomControls = false
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                cacheMode = WebSettings.LOAD_DEFAULT
                                userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36 SmartFleet/1.0"
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript("if (typeof map !== 'undefined') { map.invalidateSize(); }", null)
                                }
                            }
                            tag = originCity + "-" + destCity + "-" + originLat + "-" + destLat + "-" + colors.isDark
                            loadDataWithBaseURL("https://smartfleet.app/", mapHtml, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        val currentTag = webView.tag as? String
                        val newTag = originCity + "-" + destCity + "-" + originLat + "-" + destLat + "-" + colors.isDark
                        if (currentTag != newTag) {
                            webView.tag = newTag
                            webView.loadDataWithBaseURL("https://smartfleet.app/", mapHtml, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.brandLight,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.brand),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (status.equals("delivered", true)) "Freight Delivered · Corridor Closed" else "National Freight Corridor · $originCity → $destCity",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.brand,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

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
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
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
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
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
