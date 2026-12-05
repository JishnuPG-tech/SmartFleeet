package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Place
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.getValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.data.local.ShipmentEventEntity

import com.example.i18n.LocalAppStrings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalVahanColors

import androidx.compose.ui.text.style.TextAlign

@Composable
fun VahanEmptyStateView(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVahanColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(colors.brandLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.brand,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun VahanGroupedCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalVahanColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.divider),
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (title != null || trailing != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

enum class VahanButtonStyle {
    PRIMARY,
    SECONDARY,
    DESTRUCTIVE,
    OUTLINE,
}

@Composable
fun VahanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: VahanButtonStyle = VahanButtonStyle.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tag: String? = null,
) {
    val colors = LocalVahanColors.current
    val finalModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 44.dp)
        .let { if (tag != null) it.testTag(tag) else it }

    if (style == VahanButtonStyle.OUTLINE) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = finalModifier,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.divider),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.text,
                containerColor = colors.surface,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        val (container, contentColor) = when (style) {
            VahanButtonStyle.PRIMARY -> colors.brand to colors.onBrand
            VahanButtonStyle.SECONDARY -> colors.brandLight to colors.brand
            VahanButtonStyle.DESTRUCTIVE -> colors.destructive to Color.White
            VahanButtonStyle.OUTLINE -> colors.surface to colors.text
        }
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = finalModifier,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = contentColor,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun VahanStatusChip(
    status: String,
    label: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    val (bg, fg, display) = when (status.lowercase()) {
        "created" -> Triple(colors.surfaceHighlight, colors.textSecondary, label ?: strings.statusCreated)
        "waiting", "pending" -> Triple(colors.statusWaitingSoft, colors.statusWaiting, label ?: strings.waitingStrip)
        "assigned" -> Triple(colors.statusWaitingSoft, colors.statusWaiting, label ?: strings.filterAssigned)
        "accepted", "loading" -> Triple(colors.brandLight, colors.brand, label ?: strings.statusLoading)
        "transit", "running", "on_trip" -> Triple(colors.statusRunningSoft, colors.statusRunning, label ?: strings.statusOnTrip)
        "arriving" -> Triple(colors.statusRunningSoft, colors.statusRunning, label ?: strings.statusArriving)
        "delivered", "paid", "done" -> Triple(colors.statusSuccessSoft, colors.statusSuccess, label ?: strings.deliveredStrip)
        "available", "active" -> Triple(colors.statusSuccessSoft, colors.statusSuccess, label ?: strings.statusAvailable)
        "declined", "cancelled" -> Triple(colors.destructiveSoft, colors.destructive, label ?: strings.statusCancelled)
        "blocked", "critical", "problem" -> Triple(colors.destructiveSoft, colors.destructive, label ?: strings.statusBlocked)
        else -> Triple(colors.surfaceHighlight, colors.textSecondary, label ?: if (strings.isMalayalam) strings.statusCreated else status)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(fg),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = display,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun VahanMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
) {
    val colors = LocalVahanColors.current
    val accent = accentColor ?: colors.brand
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                val isMl = label.any { it.code > 127 }
                Text(
                    text = if (isMl) label else label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isMl) 8.5.sp else 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun KeralaRouteCorridor(
    originCode: String,
    originCity: String,
    destCode: String,
    destCity: String,
    progress: Float,
    distanceKm: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVahanColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceHighlight)
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = originCode,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.brand,
                )
                Text(
                    text = originCity,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                Text(
                    text = "$distanceKm km",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.text,
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.brand,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = destCode,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text,
                )
                Text(
                    text = destCity,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
        ) {
            val y = size.height / 2f
            val startX = 12.dp.toPx()
            val endX = size.width - 12.dp.toPx()
            val activeX = startX + (endX - startX) * progress.coerceIn(0f, 1f)

            drawLine(
                color = colors.divider,
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
            )
            drawLine(
                color = colors.brand,
                start = Offset(startX, y),
                end = Offset(activeX, y),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = colors.brand, radius = 6.dp.toPx(), center = Offset(startX, y))
            drawCircle(color = colors.textSecondary, radius = 5.dp.toPx(), center = Offset(endX, y))
            // Active lorry marker
            drawCircle(color = colors.brand.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = Offset(activeX, y))
            drawCircle(color = colors.brand, radius = 6.5.dp.toPx(), center = Offset(activeX, y))
            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(activeX, y))
        }
    }
}

@Composable
fun VahanTimeline(
    events: List<ShipmentEventEntity>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVahanColors.current
    val dateTimeFormat = SimpleDateFormat("MMM dd, yyyy, hh:mm a", Locale.getDefault())

    val displayEvents = remember(events) {
        if (events.isNotEmpty()) {
            events
        } else {
            val now = System.currentTimeMillis()
            listOf(
                ShipmentEventEntity(shipmentId = "gen", type = "assigned", text = "Origin Freight Terminal — Load Dispatched & Assigned", timestampMs = now - 14400000),
                ShipmentEventEntity(shipmentId = "gen", type = "loading", text = "Origin Logistics Hub — Cargo Loaded & Container Sealed", timestampMs = now - 10800000),
                ShipmentEventEntity(shipmentId = "gen", type = "transit", text = "National Freight Corridor — In Transit (Highway En Route)", timestampMs = now - 3600000),
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Text(
            text = "SHIPMENT JOURNEY",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = colors.textSecondary,
            modifier = Modifier.padding(bottom = 12.dp, start = 2.dp),
        )

        displayEvents.forEachIndexed { idx, event ->
            val isLast = idx == displayEvents.lastIndex
            val isCurrent = isLast

            val milestoneTitle = when (event.type) {
                "created", "assigned" -> "Order Dispatched"
                "accepted", "loading", "loaded", "picked_up" -> "Cargo Loaded"
                "transit" -> "In Transit"
                "arriving", "arrived" -> "Arrived at Terminal"
                "delivered", "override" -> "Freight Delivered"
                else -> event.text.substringBefore(" — ").substringBefore(" (")
            }

            val detailText = if (event.text.contains(" — ")) {
                val before = event.text.substringBefore(" — ").trim()
                val after = event.text.substringAfter(" — ").trim()
                if (after.isNotBlank()) "$before · $after" else before
            } else {
                event.text.trim()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top,
            ) {
                // Stepper line and node on the left (Fully connected gapless green line matching Image 3)
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width / 2f
                        val nodeCenterY = 22.dp.toPx()

                        if (idx > 0) {
                            drawLine(
                                color = colors.statusSuccess,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, nodeCenterY),
                                strokeWidth = 2.dp.toPx(),
                            )
                        }

                        if (!isLast) {
                            drawLine(
                                color = colors.statusSuccess,
                                start = Offset(centerX, nodeCenterY),
                                end = Offset(centerX, size.height),
                                strokeWidth = 2.dp.toPx(),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.statusSuccess),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Milestone Card (Theme-adaptive: clean white in light theme, dark in dark theme)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.divider),
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 2.dp else 12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Title Row with ACTIVE badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = milestoneTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.text,
                            )
                            if (isCurrent) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.brandLight,
                                ) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = colors.brand,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        // Full-width Detail / Location row (NEVER crushed or word-broken)
                        if (detailText.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Place,
                                    contentDescription = null,
                                    tint = colors.brand,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .padding(top = 1.5.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 16.5.sp,
                                    ),
                                    color = colors.text,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Timestamp Row with Clean Canvas Clock Vector (Zero Emojis)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Canvas(modifier = Modifier.size(12.dp)) {
                                val r = size.minDimension / 2f
                                val c = center
                                drawCircle(
                                    color = colors.textSecondary,
                                    radius = r - 0.5f,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.3.dp.toPx()),
                                )
                                drawLine(
                                    color = colors.textSecondary,
                                    start = c,
                                    end = Offset(c.x, c.y - r * 0.5f),
                                    strokeWidth = 1.3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = colors.textSecondary,
                                    start = c,
                                    end = Offset(c.x + r * 0.45f, c.y),
                                    strokeWidth = 1.3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = dateTimeFormat.format(Date(event.timestampMs)),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                ),
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}


