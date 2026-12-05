package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.View
import android.view.ViewGroup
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

private fun buildMapHtml(
    leafletCss: String,
    leafletJs: String,
    originLat: Double,
    originLng: Double,
    destLat: Double,
    destLng: Double,
    originCity: String,
    destCity: String,
    liveLat: Double,
    liveLng: Double,
    progressRatio: Float,
    truckPlate: String,
    progressPercent: Int,
    isDark: Boolean,
): String {
    val bgHex = if (isDark) "#111827" else "#F8FAFC"
    val tileUrl = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}"
    val fallbackUrl = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    val labelBg = if (isDark) "#1F2937" else "#FFFFFF"
    val labelText = if (isDark) "#F9FAFB" else "#111827"
    val labelBorder = if (isDark) "#374151" else "#E2E8F0"
    val polyColor = "#10B981" // Emerald freight line
    val polyCasing = if (isDark) "#064E3B" else "#047857"

    val safeOrigin = originCity.replace("'", "")
    val safeDest = destCity.replace("'", "")
    val safePlate = truckPlate.replace("'", "")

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
      background: $bgHex;
    }
    .leaflet-container {
      background: $bgHex !important;
    }
    ${if (isDark) """
    .leaflet-tile {
      filter: invert(100%) hue-rotate(180deg) brightness(92%) contrast(105%) !important;
    }
    """ else ""}
    /* Starting dot: Green (#10B981) */
    .hub-pin-start {
      background: #10B981;
      border: 3px solid #FFFFFF;
      border-radius: 50%;
      width: 18px;
      height: 18px;
      box-shadow: 0 2px 8px rgba(16,185,129,0.6);
    }
    /* Ending dot: Red (#EF4444) */
    .hub-pin-dest {
      background: #EF4444;
      border: 3px solid #FFFFFF;
      border-radius: 50%;
      width: 18px;
      height: 18px;
      box-shadow: 0 2px 8px rgba(239,68,68,0.6);
    }
    .hub-label {
      background: $labelBg !important;
      color: $labelText !important;
      border: 1px solid $labelBorder !important;
      border-radius: 6px !important;
      padding: 3px 8px !important;
      font-size: 11px !important;
      font-weight: 700 !important;
      box-shadow: 0 2px 8px rgba(0,0,0,0.3) !important;
      white-space: nowrap !important;
    }
    /* Live Moving Truck Marker with Pulse Radar */
    .live-truck-wrapper {
      position: relative;
      width: 44px;
      height: 44px;
      display: flex;
      align-items: center;
      justify-content: center;
    }
    .live-truck-pulse {
      position: absolute;
      width: 38px;
      height: 38px;
      border-radius: 50%;
      background: rgba(16, 185, 129, 0.4);
      animation: truck-radar 2s infinite ease-out;
      pointer-events: none;
    }
    @keyframes truck-radar {
      0% { transform: scale(0.6); opacity: 1; }
      100% { transform: scale(1.4); opacity: 0; }
    }
    .live-truck-badge {
      width: 26px;
      height: 26px;
      background: #047857;
      border: 2px solid #FFFFFF;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 3px 10px rgba(0,0,0,0.4);
      z-index: 2;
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
    var progressRatio = $progressRatio;
    var mapInstance = null;
    var truckMarker = null;

    function getPointAlongRoute(coords, ratio) {
      if (!coords || coords.length === 0) return null;
      if (coords.length === 1 || ratio <= 0) return coords[0];
      if (ratio >= 1) return coords[coords.length - 1];

      var totalDist = 0;
      var dists = [0];
      for (var i = 1; i < coords.length; i++) {
        var p1 = coords[i - 1];
        var p2 = coords[i];
        var d = Math.hypot(p2[0] - p1[0], p2[1] - p1[1]);
        totalDist += d;
        dists.push(totalDist);
      }

      var targetDist = totalDist * ratio;
      for (var i = 1; i < dists.length; i++) {
        if (dists[i] >= targetDist) {
          var segStartDist = dists[i - 1];
          var segEndDist = dists[i];
          var segLen = segEndDist - segStartDist;
          var factor = segLen > 0 ? (targetDist - segStartDist) / segLen : 0;
          var lat = coords[i - 1][0] + (coords[i][0] - coords[i - 1][0]) * factor;
          var lng = coords[i - 1][1] + (coords[i][1] - coords[i - 1][1]) * factor;
          return [lat, lng];
        }
      }
      return coords[coords.length - 1];
    }

    function initMap() {
      if (mapInstance) return;
      if (typeof L === 'undefined') {
        console.error('Leaflet is not defined!');
        return;
      }
      var container = document.getElementById('map');
      if (!container) return;

      mapInstance = L.map('map', {
        zoomControl: false,
        attributionControl: false,
        fadeAnimation: true,
        zoomAnimation: true,
        dragging: true,
        touchZoom: true,
        scrollWheelZoom: true,
        doubleClickZoom: true
      });

      var tiles = L.tileLayer('$tileUrl', {
        maxZoom: 19,
        attribution: ''
      });
      tiles.on('tileerror', function() {
        L.tileLayer('$fallbackUrl', { maxZoom: 19, attribution: '' }).addTo(mapInstance);
      });
      tiles.addTo(mapInstance);

      var startPt = [originLat, originLng];
      var endPt = [destLat, destLng];

      // Starting Green Dot
      var startIcon = L.divIcon({
        className: 'hub-pin-start',
        iconSize: [18, 18],
        iconAnchor: [9, 9]
      });
      var startMarker = L.marker(startPt, { icon: startIcon }).addTo(mapInstance);
      startMarker.bindTooltip(originCity, {
        permanent: true,
        direction: 'top',
        className: 'hub-label',
        offset: [0, -10]
      });

      // Ending Red Dot
      var destIcon = L.divIcon({
        className: 'hub-pin-dest',
        iconSize: [18, 18],
        iconAnchor: [9, 9]
      });
      var destMarker = L.marker(endPt, { icon: destIcon }).addTo(mapInstance);
      destMarker.bindTooltip(destCity, {
        permanent: true,
        direction: 'bottom',
        className: 'hub-label',
        offset: [0, 10]
      });

      // Smooth highway baseline points (curved corridor)
      var midLat = (originLat + destLat) / 2.0;
      var midLng = (originLng + destLng) / 2.0;
      var dLat = destLat - originLat;
      var dLng = destLng - originLng;
      var curveOffsetLat = -dLng * 0.12;
      var curveOffsetLng = dLat * 0.12;
      var wayPt1 = [originLat + dLat * 0.3 + curveOffsetLat * 0.7, originLng + dLng * 0.3 + curveOffsetLng * 0.7];
      var wayPt2 = [midLat + curveOffsetLat, midLng + curveOffsetLng];
      var wayPt3 = [originLat + dLat * 0.7 + curveOffsetLat * 0.7, originLng + dLng * 0.7 + curveOffsetLng * 0.7];

      var baselinePoints = [startPt, wayPt1, wayPt2, wayPt3, endPt];

      var highwayCasing = L.polyline(baselinePoints, {
        color: '$polyCasing',
        weight: 6,
        opacity: 0.5,
        lineCap: 'round',
        lineJoin: 'round'
      }).addTo(mapInstance);

      var highwayLine = L.polyline(baselinePoints, {
        color: '$polyColor',
        weight: 4,
        opacity: 0.95,
        lineCap: 'round',
        lineJoin: 'round'
      }).addTo(mapInstance);

      // Initial truck position from exact live GPS coordinates
      var initialTruckPos = [$liveLat, $liveLng];

      var truckIcon = L.divIcon({
        className: 'live-truck-wrapper',
        html: '<div class=\"live-truck-pulse\"></div><div class=\"live-truck-badge\"><svg width=\"15\" height=\"15\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"white\" stroke-width=\"2.3\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"1\" y=\"3\" width=\"15\" height=\"13\"></rect><polygon points=\"16 8 20 8 23 11 23 16 16 16 16 8\"></polygon><circle cx=\"5.5\" cy=\"18.5\" r=\"2.5\"></circle><circle cx=\"18.5\" cy=\"18.5\" r=\"2.5\"></circle></svg></div>',
        iconSize: [44, 44],
        iconAnchor: [22, 22]
      });

      truckMarker = L.marker(initialTruckPos, { icon: truckIcon, zIndexOffset: 1000 }).addTo(mapInstance);
      truckMarker.bindTooltip('$safePlate (Live · $progressPercent% en route)', {
        permanent: true,
        direction: 'top',
        className: 'hub-label',
        offset: [0, -14]
      });

      window.updateTruckPosition = function(lat, lng, pct) {
        if (truckMarker && mapInstance) {
          truckMarker.setLatLng([lat, lng]);
          truckMarker.setTooltipContent('$safePlate (Live · ' + pct + '% en route)');
        }
      };

      mapInstance.fitBounds(L.latLngBounds([startPt, endPt]), { padding: [36, 36], maxZoom: 13 });

      // Query real OSRM turn-by-turn road geometry
      var osrmUrl = 'https://router.project-osrm.org/route/v1/driving/' + originLng + ',' + originLat + ';' + destLng + ',' + destLat + '?overview=full&geometries=geojson';
      fetch(osrmUrl)
        .then(function(r) { return r.json(); })
        .then(function(data) {
          if (data && data.routes && data.routes.length > 0 && mapInstance) {
            var coords = data.routes[0].geometry.coordinates.map(function(c) { return [c[1], c[0]]; });
            mapInstance.removeLayer(highwayCasing);
            mapInstance.removeLayer(highwayLine);

            L.polyline(coords, {
              color: '$polyCasing',
              weight: 6,
              opacity: 0.5,
              lineCap: 'round',
              lineJoin: 'round'
            }).addTo(mapInstance);

            var routePoly = L.polyline(coords, {
              color: '$polyColor',
              weight: 4,
              opacity: 0.95,
              lineCap: 'round',
              lineJoin: 'round'
            }).addTo(mapInstance);

            // Snap the truck marker EXACTLY onto the real highway path
            var exactRoadPoint = getPointAlongRoute(coords, progressRatio);
            if (exactRoadPoint && truckMarker) {
              truckMarker.setLatLng(exactRoadPoint);
            }

            mapInstance.fitBounds(routePoly.getBounds(), { padding: [36, 36], maxZoom: 13 });
          }
        })
        .catch(function(e) {});

      setTimeout(function() { if (mapInstance) mapInstance.invalidateSize(); }, 150);
      setTimeout(function() { if (mapInstance) mapInstance.invalidateSize(); }, 500);
      setTimeout(function() { if (mapInstance) mapInstance.invalidateSize(); }, 1200);
    }

    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', initMap);
    } else {
      initMap();
    }
    setTimeout(initMap, 200);
    setTimeout(initMap, 600);
  </script>
</body>
</html>"""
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
    currentLat: Double?,
    currentLng: Double?,
    truckPlate: String = "KL-07-CD-5678",
    progress: Float = 0.52f,
    receiverName: String,
    dropAddress: String,
    status: String,
    cargoTitle: String = "Container Electronics",
    weightTons: Double = 18.0,
    allowanceAmount: Int = 1600,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val progressPct = (progress * 100).toInt().coerceIn(0, 100)

    val liveTruckLat = currentLat ?: (originLat + (destLat - originLat) * progress)
    val liveTruckLng = currentLng ?: (originLng + (destLng - originLng) * progress)
    val trackLat = liveTruckLat
    val trackLng = liveTruckLng

    val mapHtml = remember(originLat, originLng, destLat, destLng, originCity, destCity, progress, truckPlate, progressPct, colors.isDark) {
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
            liveLat = liveTruckLat,
            liveLng = liveTruckLng,
            progressRatio = progress,
            truckPlate = truckPlate,
            progressPercent = progressPct,
            isDark = colors.isDark,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Street Map Container (Starting Green Dot, Ending Red Dot, Live Truck Marker)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.divider),
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (colors.isDark) Color(0xFF111827) else Color(0xFFF8FAFC)),
            ) {
                val tagKey = "$originCity-$destCity-$originLat-$destLat-$progressPct-${colors.isDark}"

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            setBackgroundColor(android.graphics.Color.parseColor(if (colors.isDark) "#111827" else "#F8FAFC"))
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = true
                                allowContentAccess = true
                                allowFileAccessFromFileURLs = true
                                allowUniversalAccessFromFileURLs = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                setSupportZoom(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                cacheMode = WebSettings.LOAD_DEFAULT
                                userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36 SmartFleet/1.0"
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                    Log.d("SmartFleetMap", "${consoleMessage?.message()} [line: ${consoleMessage?.lineNumber()}]")
                                    return true
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript("if (typeof initMap === 'function') { initMap(); } if (typeof mapInstance !== 'undefined' && mapInstance) { mapInstance.invalidateSize(); }", null)
                                }
                            }
                            tag = tagKey
                            loadDataWithBaseURL("https://server.arcgisonline.com/", mapHtml, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        val currentTag = webView.tag as? String
                        if (currentTag != tagKey) {
                            webView.tag = tagKey
                            webView.loadDataWithBaseURL("https://server.arcgisonline.com/", mapHtml, "text/html", "UTF-8", null)
                        } else {
                            webView.evaluateJavascript(
                                "if (typeof window.updateTruckPosition === 'function') { window.updateTruckPosition($liveTruckLat, $liveTruckLng, $progressPct); }",
                                null,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 2. Action Buttons
        Button(
            onClick = {
                val label = Uri.encode("Live Driver Location · $truckPlate ($status)")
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
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.brand,
                contentColor = colors.onBrand,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(
                Icons.Filled.Navigation,
                contentDescription = null,
                tint = colors.onBrand,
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
                val navUri = Uri.parse("https://www.google.com/maps/dir/?api=1&origin=$liveTruckLat,$liveTruckLng&destination=$destLat,$destLng&travelmode=driving")
                val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                    setPackage("com.google.android.apps.maps")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (navIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(navIntent)
                } else {
                    val fallbackUri = Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
                    context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            },
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.brand,
            ),
            border = BorderStroke(1.2.dp, colors.brand),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = colors.brand,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.getDirections,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
