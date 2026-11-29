package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
    val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())

    val infiniteTransition = rememberInfiniteTransition(label = "timelineFlow")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "flowPhase",
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        events.forEachIndexed { idx, event ->
            val isLast = idx == events.lastIndex
            val isTransitActive = event.type == "transit" || (idx == 2 && !events.any { it.type == "delivered" })
            val isCompleted = when (event.type) {
                "delivered", "override" -> true
                "loaded", "created" -> true
                else -> idx < 2
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(36.dp),
                ) {
                    Box(
                        modifier = Modifier.size(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isTransitActive) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp * pulseScale)
                                    .clip(CircleShape)
                                    .background(Color(0xFF00D2FF).copy(alpha = pulseAlpha)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0284C7)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                )
                            }
                        } else if (isCompleted) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .border(2.dp, Color(0xFF64748B), CircleShape)
                                    .background(Color(0xFF1E293B), CircleShape),
                            )
                        }
                    }

                    if (!isLast) {
                        Canvas(
                            modifier = Modifier
                                .width(6.dp)
                                .height(56.dp)
                                .padding(vertical = 2.dp),
                        ) {
                            val pathHeight = size.height
                            val centerX = size.width / 2f

                            if (isTransitActive || idx == 1) {
                                val dashOn = 14f
                                val dashOff = 8f
                                val totalDash = dashOn + dashOff
                                val phaseOffset = flowPhase * totalDash

                                drawLine(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF10B981),
                                            Color(0xFF00D2FF),
                                            Color(0xFF0284C7),
                                        )
                                    ),
                                    start = Offset(centerX, 0f),
                                    end = Offset(centerX, pathHeight),
                                    strokeWidth = 3.5f.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(
                                        intervals = floatArrayOf(dashOn, dashOff),
                                        phase = phaseOffset,
                                    ),
                                )
                            } else if (isCompleted) {
                                drawLine(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF10B981),
                                            Color(0xFF059669),
                                        )
                                    ),
                                    start = Offset(centerX, 0f),
                                    end = Offset(centerX, pathHeight),
                                    strokeWidth = 3f.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            } else {
                                drawLine(
                                    color = Color(0xFF334155),
                                    start = Offset(centerX, 0f),
                                    end = Offset(centerX, pathHeight),
                                    strokeWidth = 2f.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isTransitActive) Color(0xFF131D2E) else Color(0xFF161920),
                    border = BorderStroke(
                        width = if (isTransitActive) 1.dp else 0.5.dp,
                        color = if (isTransitActive) Color(0xFF00D2FF).copy(alpha = 0.5f) else Color(0xFF232732),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 4.dp else 14.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = event.text.substringBefore(" (").substringBefore(" — "),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isTransitActive) Color(0xFFE2E8F0) else Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isTransitActive) Color(0xFF0C4A6E) else Color(0xFF1E222B),
                            ) {
                                Text(
                                    text = timeFormat.format(Date(event.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (isTransitActive) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        val detailPart = if (event.text.contains(" — ")) {
                            event.text.substringAfter(" — ")
                        } else if (event.text.contains(" (")) {
                            "(" + event.text.substringAfter(" (")
                        } else {
                            null
                        }

                        if (detailPart != null) {
                            Text(
                                text = detailPart,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = Color(0xFF94A3B8),
                            )
                        }

                        if (isTransitActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF00D2FF)),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Live telemetry active · Corridor sync OK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = Color(0xFF38BDF8),
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
