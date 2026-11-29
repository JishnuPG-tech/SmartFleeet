package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.LocalVahanColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lng: Double)
data class CityNode(val name: String, val lat: Double, val lng: Double, val isMajor: Boolean = false)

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
    val density = LocalDensity.current

    val trackLat = currentLat ?: destLat
    val trackLng = currentLng ?: destLng

    // Real-time Highway Transit animation
    val infiniteTransition = rememberInfiniteTransition(label = "routeAnimation")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseProgress",
    )
    val beaconPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beaconPulse",
    )

    // Key Kerala logistics cities as shown in Google Maps reference
    val keralaCities = remember {
        listOf(
            CityNode("Kozhikode", 11.2588, 75.7804, true),
            CityNode("Koyilandy", 11.4346, 75.6980),
            CityNode("Ramanattukara", 11.1718, 75.8647),
            CityNode("Malappuram", 11.0510, 76.0711, true),
            CityNode("Tirur", 10.9142, 75.9229),
            CityNode("Nilambur", 11.2785, 76.2255),
            CityNode("Thrissur", 10.5276, 76.2144, true),
            CityNode("Palakkad", 10.7867, 76.6548, true),
            CityNode("Aluva", 10.1076, 76.3516),
            CityNode("Kochi", 9.9312, 76.2673, true),
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F1826),
        border = BorderStroke(1.dp, Color(0xFF1E2D42)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Google Maps dark mode navigation header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF16202E))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = originCity,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = destCity,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF0284C7),
                ) {
                    Text(
                        text = if (originCity.contains("Kozhikode") || destCity.contains("Palakkad")) "3 hr 29 min" else "4 hr 15 min",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            // Authentic Kerala Navigation Map Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Geographic bounds focused on Kerala Freight Corridor
                    val minLat = 9.40
                    val maxLat = 11.65
                    val minLng = 75.30
                    val maxLng = 76.95

                    fun project(lat: Double, lng: Double): Offset {
                        val normX = ((lng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0f, 1f)
                        val normY = (1f - ((lat - minLat) / (maxLat - minLat)).toFloat()).coerceIn(0f, 1f)
                        return Offset(normX * w, normY * h)
                    }

                    // 1. Base Layer: Arabian Sea (West)
                    drawRect(color = Color(0xFF070E1A))

                    // 2. Kerala Landmass & Coastline Path
                    val coastPoints = listOf(
                        GeoPoint(11.65, 75.40),
                        GeoPoint(11.45, 75.68),
                        GeoPoint(11.2588, 75.7804), // Kozhikode
                        GeoPoint(11.16, 75.81),     // Beypore
                        GeoPoint(10.97, 75.87),     // Tanur
                        GeoPoint(10.77, 75.92),     // Ponnani
                        GeoPoint(10.55, 76.01),     // Chavakkad
                        GeoPoint(10.22, 76.20),     // Kodungallur
                        GeoPoint(9.9312, 76.2673),  // Kochi
                        GeoPoint(9.40, 76.32),
                    )

                    val landPath = Path().apply {
                        val start = project(coastPoints[0].lat, coastPoints[0].lng)
                        moveTo(start.x, start.y)
                        for (i in 1 until coastPoints.size) {
                            val pt = project(coastPoints[i].lat, coastPoints[i].lng)
                            lineTo(pt.x, pt.y)
                        }
                        // Close around east side to fill land
                        lineTo(w, h)
                        lineTo(w, 0f)
                        close()
                    }

                    // Draw Landmass
                    drawPath(
                        path = landPath,
                        color = Color(0xFF0E1726),
                    )

                    // Draw Coastline border
                    val coastLine = Path().apply {
                        val start = project(coastPoints[0].lat, coastPoints[0].lng)
                        moveTo(start.x, start.y)
                        for (i in 1 until coastPoints.size) {
                            val pt = project(coastPoints[i].lat, coastPoints[i].lng)
                            lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = coastLine,
                        color = Color(0xFF162A42),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // 3. Western Ghats Mountain Contours (East)
                    val ghatsPath = Path().apply {
                        val p1 = project(11.60, 76.45)
                        val p2 = project(11.20, 76.40)
                        val p3 = project(10.95, 76.50) // Gap entrance
                        val p4 = project(10.75, 76.75) // Palakkad Gap
                        val p5 = project(10.45, 76.55) // Anamalai hills
                        val p6 = project(9.60, 76.70)
                        moveTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                        lineTo(p4.x, p4.y)
                        lineTo(p5.x, p5.y)
                        lineTo(p6.x, p6.y)
                    }
                    drawPath(
                        path = ghatsPath,
                        color = Color(0xFF142030),
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // 4. State & District Road Network (Subtle slate lines)
                    val secondaryRoads = listOf(
                        // NH-66 Coastal Corridor
                        listOf(GeoPoint(11.60, 75.60), GeoPoint(11.26, 75.78), GeoPoint(11.17, 75.86), GeoPoint(10.91, 75.92), GeoPoint(10.53, 76.21), GeoPoint(10.11, 76.35), GeoPoint(9.93, 76.27)),
                        // NH-544 Kochi - Thrissur - Palakkad
                        listOf(GeoPoint(9.93, 76.27), GeoPoint(10.11, 76.35), GeoPoint(10.53, 76.21), GeoPoint(10.78, 76.65)),
                        // SH Tirur - Malappuram
                        listOf(GeoPoint(10.91, 75.92), GeoPoint(11.05, 76.07), GeoPoint(11.28, 76.23)),
                    )

                    secondaryRoads.forEach { road ->
                        val rPath = Path().apply {
                            val st = project(road[0].lat, road[0].lng)
                            moveTo(st.x, st.y)
                            for (i in 1 until road.size) {
                                val pt = project(road[i].lat, road[i].lng)
                                lineTo(pt.x, pt.y)
                            }
                        }
                        drawPath(
                            path = rPath,
                            color = Color(0xFF18283E),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // 5. Authentic Multi-Waypoint Road Highway Route
                    // Determine route coordinates based on origin/destination
                    val isKozhikodeToPalakkad = (originCity.contains("Kozhikode", true) || destCity.contains("Palakkad", true) || originCity.contains("Palakkad", true) || destCity.contains("Kozhikode", true))

                    val primaryWaypoints = if (isKozhikodeToPalakkad) {
                        listOf(
                            GeoPoint(11.2588, 75.7804), // Kozhikode
                            GeoPoint(11.1912, 75.8310), // Feroke
                            GeoPoint(11.1718, 75.8647), // Ramanattukara
                            GeoPoint(11.1480, 75.9450), // Calicut University
                            GeoPoint(11.1550, 75.9680), // Kondotty
                            GeoPoint(11.0510, 76.0711), // Malappuram
                            GeoPoint(10.9820, 76.2180), // Angadipuram
                            GeoPoint(10.9760, 76.2250), // Perinthalmanna
                            GeoPoint(10.9910, 76.4520), // Mannarkkad bypass
                            GeoPoint(10.8250, 76.6210), // Olavakkode
                            GeoPoint(10.7867, 76.6548), // Palakkad
                        )
                    } else {
                        listOf(
                            GeoPoint(9.9312, 76.2673),  // Kochi
                            GeoPoint(10.1076, 76.3516), // Aluva
                            GeoPoint(10.1980, 76.3850), // Angamaly
                            GeoPoint(10.3020, 76.3380), // Chalakudy
                            GeoPoint(10.5276, 76.2144), // Thrissur
                            GeoPoint(10.6550, 76.0780), // Kunnamkulam
                            GeoPoint(10.7620, 75.9860), // Edappal
                            GeoPoint(10.9980, 75.9920), // Kottakkal
                            GeoPoint(11.1718, 75.8647), // Ramanattukara
                            GeoPoint(11.2588, 75.7804), // Kozhikode
                        )
                    }

                    // Secondary Alternative Route (as shown in image 4 via Tirur)
                    if (isKozhikodeToPalakkad) {
                        val altWaypoints = listOf(
                            GeoPoint(11.2588, 75.7804),
                            GeoPoint(11.1718, 75.8647),
                            GeoPoint(10.9142, 75.9229), // Tirur
                            GeoPoint(10.7620, 75.9860), // Edappal
                            GeoPoint(10.7867, 76.6548), // Palakkad
                        )
                        val altPath = Path().apply {
                            val st = project(altWaypoints[0].lat, altWaypoints[0].lng)
                            moveTo(st.x, st.y)
                            for (i in 1 until altWaypoints.size) {
                                val pt = project(altWaypoints[i].lat, altWaypoints[i].lng)
                                lineTo(pt.x, pt.y)
                            }
                        }
                        drawPath(
                            path = altPath,
                            color = Color(0xFF153857),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Build Primary Highway Path
                    val mainHighwayPath = Path().apply {
                        val st = project(primaryWaypoints[0].lat, primaryWaypoints[0].lng)
                        moveTo(st.x, st.y)
                        for (i in 1 until primaryWaypoints.size) {
                            val pt = project(primaryWaypoints[i].lat, primaryWaypoints[i].lng)
                            lineTo(pt.x, pt.y)
                        }
                    }

                    // 1. Dark outer casing (Image 4 Google Maps highway casing)
                    drawPath(
                        path = mainHighwayPath,
                        color = Color(0xFF063A5E),
                        style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // 2. High-visibility Electric Cyan Navigation Core Line
                    drawPath(
                        path = mainHighwayPath,
                        color = Color(0xFF00C2FF),
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // 3. Animated Live Transit Beacon traveling along the highway
                    val totalSegments = primaryWaypoints.size - 1
                    val exactSeg = pulseProgress * totalSegments
                    val segIndex = exactSeg.toInt().coerceIn(0, totalSegments - 1)
                    val segFrac = exactSeg - segIndex

                    val pA = project(primaryWaypoints[segIndex].lat, primaryWaypoints[segIndex].lng)
                    val pB = project(primaryWaypoints[segIndex + 1].lat, primaryWaypoints[segIndex + 1].lng)
                    val beaconX = pA.x + (pB.x - pA.x) * segFrac
                    val beaconY = pA.y + (pB.y - pA.y) * segFrac

                    // Glowing pulse halo
                    drawCircle(
                        color = Color(0xFF00D2FF).copy(alpha = 0.45f),
                        radius = 12.dp.toPx() * beaconPulse,
                        center = Offset(beaconX, beaconY),
                    )
                    // Solid white transit beacon
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(beaconX, beaconY),
                    )

                    // 6. Draw City Nodes & Bilingual Labels (Matching Image 4)
                    val textPaint = Paint().apply {
                        color = android.graphics.Color.parseColor("#94A3B8")
                        textSize = 24f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }
                    val majorTextPaint = Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 28f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }

                    keralaCities.forEach { city ->
                        val pos = project(city.lat, city.lng)

                        // City node dot
                        drawCircle(
                            color = if (city.isMajor) Color(0xFF64748B) else Color(0xFF334155),
                            radius = if (city.isMajor) 3.5.dp.toPx() else 2.5.dp.toPx(),
                            center = pos,
                        )

                        // City name label offset
                        drawContext.canvas.nativeCanvas.drawText(
                            city.name,
                            pos.x + 12f,
                            pos.y + 8f,
                            if (city.isMajor) majorTextPaint else textPaint,
                        )
                    }

                    // 7. Route Origin Marker (Google Maps start waypoint disc)
                    val originPt = project(primaryWaypoints.first().lat, primaryWaypoints.first().lng)
                    drawCircle(
                        color = Color(0xFF64748B),
                        radius = 9.dp.toPx(),
                        center = originPt,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.5.dp.toPx(),
                        center = originPt,
                    )
                    drawCircle(
                        color = Color(0xFF0F172A),
                        radius = 2.5.dp.toPx(),
                        center = originPt,
                    )

                    // 8. Route Destination Marker (Google Maps red map pin)
                    val destPt = project(primaryWaypoints.last().lat, primaryWaypoints.last().lng)
                    // Pin shadow
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.5f),
                        radius = 6.dp.toPx(),
                        center = Offset(destPt.x, destPt.y + 3.dp.toPx()),
                    )
                    // Red Pin Body
                    drawCircle(
                        color = Color(0xFFEF4444),
                        radius = 8.5.dp.toPx(),
                        center = destPt,
                    )
                    // White Center Hole
                    drawCircle(
                        color = Color.White,
                        radius = 3.5.dp.toPx(),
                        center = destPt,
                    )
                }

                // Floating Route Duration Badge on the map (Image 4 style)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0284C7),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 20.dp, end = 30.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.size(18.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "R",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (originCity.contains("Kozhikode") || destCity.contains("Palakkad")) "3 hr 29 min" else "4 hr 15 min",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                    }
                }
            }

            // Bottom Actions & Navigation Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // National Freight Corridor Status Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0F2338),
                    border = BorderStroke(0.5.dp, Color(0xFF1E3A5F)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00C2FF)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (status.equals("delivered", true)) "Freight Delivered · Corridor Closed" else "National Freight Corridor · $originCity → $destCity",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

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
