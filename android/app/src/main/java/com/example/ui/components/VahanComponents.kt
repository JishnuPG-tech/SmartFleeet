package com.example.ui.components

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
import com.example.data.local.ShipmentEventEntity
import com.example.ui.theme.LocalVahanColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        "waiting", "pending" -> Triple(colors.statusWaitingSoft, colors.statusWaiting, label ?: strings.waitingStrip)
        "assigned" -> Triple(colors.statusWaitingSoft, colors.statusWaiting, label ?: strings.filterAssigned)
        "accepted", "loading" -> Triple(colors.brandLight, colors.brand, label ?: if (strings.appName == "സ്മാർട്ട്ഫ്ലീറ്റ്") "കയറ്റുന്നു" else "Loading")
        "transit", "running", "on_trip" -> Triple(colors.statusRunningSoft, colors.statusRunning, label ?: strings.statusOnTrip)
        "arriving" -> Triple(colors.statusRunningSoft, colors.statusRunning, label ?: if (strings.appName == "സ്മാർട്ട്ഫ്ലീറ്റ്") "എത്തുന്നു" else "Arriving")
        "delivered", "paid", "done" -> Triple(colors.statusSuccessSoft, colors.statusSuccess, label ?: strings.deliveredStrip)
        "available", "active" -> Triple(colors.statusSuccessSoft, colors.statusSuccess, label ?: strings.statusAvailable)
        "declined", "cancelled" -> Triple(colors.destructiveSoft, colors.destructive, label ?: if (strings.appName == "സ്മാർട്ട്ഫ്ലീറ്റ്") "റദ്ദാക്കി" else "Cancelled")
        "blocked", "critical", "problem" -> Triple(colors.destructiveSoft, colors.destructive, label ?: strings.statusBlocked)
        else -> Triple(colors.surfaceHighlight, colors.textSecondary, label ?: status)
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                val isMl = label.any { it.code > 127 }
                Text(
                    text = if (isMl) label else label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isMl) 10.sp else 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isMl) 0.sp else 0.2.sp,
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
    Column(modifier = modifier.fillMaxWidth()) {
        events.forEachIndexed { idx, event ->
            val isLast = idx == events.lastIndex
            val dotColor = when (event.type) {
                "delivered", "override" -> colors.statusSuccess
                "declined", "cancelled", "sos", "otp_locked" -> colors.destructive
                "transit", "arriving" -> colors.statusRunning
                else -> colors.brand
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(34.dp)
                                .background(colors.divider),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 0.dp else 12.dp),
                ) {
                    Text(
                        text = event.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text,
                    )
                    Text(
                        text = timeFormat.format(Date(event.timestampMs)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            }
        }
    }
}
