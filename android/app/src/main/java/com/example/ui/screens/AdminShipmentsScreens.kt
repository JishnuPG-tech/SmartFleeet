package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AlertEntity
import com.example.data.local.PodRecordEntity
import com.example.data.local.ShipmentEntity
import com.example.data.local.ShipmentEventEntity
import com.example.data.local.UserEntity
import com.example.i18n.LocalAppStrings
import com.example.ui.components.KeralaRouteCorridor
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanGroupedCard
import com.example.ui.components.VahanMetricTile
import com.example.ui.components.VahanStatusChip
import com.example.ui.components.VahanTimeline
import com.example.ui.theme.LocalVahanColors
import java.io.File

@Composable
fun AdminShipmentsScreen(
    shipments: List<ShipmentEntity>,
    alerts: List<AlertEntity>,
    onSelectShipment: (String) -> Unit,
    onResolveAlert: (String) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }

    val activeCount = shipments.count { it.status in listOf("accepted", "loading", "transit", "arriving") }
    val waitingCount = shipments.count { it.status == "assigned" }
    val issuesCount = shipments.count { it.status in listOf("declined", "cancelled") || it.otpLocked }
    val deliveredCount = shipments.count { it.status == "delivered" }
    val unresolvedAlerts = remember(alerts) { alerts.filter { !it.isResolved } }

    val filteredShipments = remember(shipments, searchQuery, selectedFilter) {
        shipments.filter { s ->
            val matchesFilter = when (selectedFilter) {
                "assigned" -> s.status == "assigned"
                "transit" -> s.status in listOf("accepted", "loading", "transit", "arriving")
                "delivered" -> s.status == "delivered"
                "delayed" -> s.status in listOf("declined", "cancelled") || s.otpLocked
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                s.code.lowercase().contains(q) ||
                s.originCity.lowercase().contains(q) ||
                s.destCity.lowercase().contains(q) ||
                (s.driverName?.lowercase()?.contains(q) == true) ||
                s.cargoTitle.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // KPI Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VahanMetricTile(strings.activeStrip, "$activeCount", Modifier.weight(1f), colors.statusRunning)
                    VahanMetricTile(strings.waitingStrip, "$waitingCount", Modifier.weight(1f), colors.statusWaiting)
                    VahanMetricTile(strings.delayedStrip, "$issuesCount", Modifier.weight(1f), colors.destructive)
                    VahanMetricTile(strings.deliveredStrip, "$deliveredCount", Modifier.weight(1f), colors.statusSuccess)
                }
            }

            // Operational Alerts
            if (unresolvedAlerts.isNotEmpty()) {
                item {
                    VahanGroupedCard(title = "${strings.alertsHeader} (${unresolvedAlerts.size})") {
                        unresolvedAlerts.forEachIndexed { idx, alert ->
                            if (idx > 0) Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (alert.severity == "critical") colors.destructiveSoft else colors.statusWaitingSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = if (alert.severity == "critical") colors.destructive else colors.statusWaiting,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "${alert.title} • ${alert.truckPlate}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.text,
                                            )
                                            Text(
                                                text = alert.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { onResolveAlert(alert.id) },
                                        modifier = Modifier.testTag("resolve_alert_${alert.id}"),
                                    ) {
                                        Text(strings.btnResolveAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search & Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_search_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            "all" to strings.filterAll,
                            "assigned" to strings.filterAssigned,
                            "transit" to strings.filterTransit,
                            "delivered" to strings.filterDelivered,
                            "delayed" to strings.filterDelayed,
                        )
                        items(filters) { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_filter_$key"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.brand,
                                    selectedLabelColor = colors.onBrand,
                                    containerColor = colors.surfaceElevated,
                                ),
                            )
                        }
                    }
                }
            }

            if (filteredShipments.isEmpty()) {
                item {
                    VahanGroupedCard {
                        Text(
                            text = strings.emptyShipments,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary,
                        )
                    }
                }
            } else {
                items(filteredShipments, key = { it.id }) { shipment ->
                    VahanGroupedCard(
                        title = "${shipment.code} • ${shipment.driverName ?: "Unassigned"}",
                        trailing = { VahanStatusChip(status = shipment.status) },
                        modifier = Modifier
                            .clickable { onSelectShipment(shipment.id) }
                            .testTag("admin_shipment_card_${shipment.id}"),
                    ) {
                        KeralaRouteCorridor(
                            originCode = shipment.originCode,
                            originCity = shipment.originCity,
                            destCode = shipment.destCode,
                            destCity = shipment.destCity,
                            progress = shipment.progress,
                            distanceKm = shipment.totalDistanceKm,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${shipment.cargoTitle} (${shipment.weightTons} T)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = shipment.truckPlate ?: "",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.brand,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShipmentDetailScreen(
    shipment: ShipmentEntity,
    events: List<ShipmentEventEntity>,
    podRecord: PodRecordEntity?,
    availableDrivers: List<UserEntity>,
    onReassign: (shipmentId: String, newDriverId: String) -> Unit,
    onOverrideOtp: (shipmentId: String, reason: String) -> Unit,
    onCancelShipment: (shipmentId: String, reason: String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var showReassignDialog by remember { mutableStateOf(false) }
    var showOverrideDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var reasonInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text("${strings.shipmentDetailTitle} • ${shipment.code}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.text,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                VahanGroupedCard(
                    title = "${shipment.code} (${shipment.id})",
                    trailing = { VahanStatusChip(status = shipment.status) },
                ) {
                    KeralaRouteCorridor(
                        originCode = shipment.originCode,
                        originCity = shipment.originCity,
                        destCode = shipment.destCode,
                        destCity = shipment.destCity,
                        progress = shipment.progress,
                        distanceKm = shipment.totalDistanceKm,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(shipment.cargoTitle, style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Text(
                        "${shipment.weightTons} T • Driver: ${shipment.driverName ?: "None"} (${shipment.truckPlate ?: "N/A"}) • Bata ₹${shipment.allowanceAmount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }

                VahanGroupedCard(title = strings.receiverInfoHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(shipment.receiverName, style = MaterialTheme.typography.titleMedium, color = colors.text)
                            Text("+91 ${shipment.receiverPhone}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (shipment.otpLocked) colors.destructiveSoft else colors.brandLight,
                        ) {
                            Text(
                                text = if (shipment.otpLocked) "OTP LOCKED" else "OTP: ${shipment.otp}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (shipment.otpLocked) colors.destructive else colors.brand,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                if (shipment.lastLat != null && shipment.lastLng != null) {
                    VahanGroupedCard(title = strings.liveTelemetryHeader) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = colors.brand)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Lat %.5f, Lng %.5f".format(shipment.lastLat, shipment.lastLng),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.text,
                                )
                                Text(
                                    text = "Speed: %.1f km/h • Progress: ${(shipment.progress * 100).toInt()}%".format(shipment.lastSpeedKmh),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                if (podRecord != null) {
                    VahanGroupedCard(title = strings.podRecordHeader) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.statusSuccess)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Verified OTP ${podRecord.otpCode} • Signed by ${podRecord.recipientName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.statusSuccess,
                            )
                        }
                        if (podRecord.photoPath.isNotBlank() && File(podRecord.photoPath).exists()) {
                            Spacer(Modifier.height(10.dp))
                            AsyncImage(
                                model = Uri.fromFile(File(podRecord.photoPath)),
                                contentDescription = "POD photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                    }
                }

                if (shipment.status !in listOf("delivered", "cancelled")) {
                    VahanGroupedCard {
                        VahanButton(
                            text = strings.btnReassign,
                            style = VahanButtonStyle.SECONDARY,
                            icon = Icons.Filled.SwapHoriz,
                            tag = "admin_reassign_button",
                            onClick = { showReassignDialog = true },
                        )
                        Spacer(Modifier.height(10.dp))
                        VahanButton(
                            text = strings.btnOverrideOtp,
                            style = VahanButtonStyle.PRIMARY,
                            icon = Icons.Filled.Key,
                            tag = "admin_override_otp_button",
                            onClick = {
                                reasonInput = ""
                                showOverrideDialog = true
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        VahanButton(
                            text = strings.btnCancelShipment,
                            style = VahanButtonStyle.DESTRUCTIVE,
                            icon = Icons.Filled.Cancel,
                            tag = "admin_cancel_shipment_button",
                            onClick = {
                                reasonInput = ""
                                showCancelDialog = true
                            },
                        )
                    }
                }

                VahanGroupedCard(title = strings.timelineHeader) {
                    VahanTimeline(events = events)
                }
            }
        }
    }

    if (showReassignDialog) {
        AlertDialog(
            onDismissRequest = { showReassignDialog = false },
            title = { Text(strings.btnReassign) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (availableDrivers.isEmpty()) {
                        Text("No active drivers found.")
                    } else {
                        availableDrivers.forEach { drv ->
                            VahanButton(
                                text = "${drv.name} (${drv.vehiclePlate})",
                                style = VahanButtonStyle.OUTLINE,
                                onClick = {
                                    onReassign(shipment.id, drv.id)
                                    showReassignDialog = false
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showReassignDialog = false }) { Text(strings.btnCancel) }
            },
        )
    }

    if (showOverrideDialog) {
        AlertDialog(
            onDismissRequest = { showOverrideDialog = false },
            title = { Text(strings.btnOverrideOtp) },
            text = {
                Column {
                    Text(strings.overrideReasonPrompt, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        placeholder = { Text("e.g. Consignee verified via phone") },
                        modifier = Modifier.fillMaxWidth().testTag("override_reason_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (reasonInput.isNotBlank()) {
                            onOverrideOtp(shipment.id, reasonInput)
                            showOverrideDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_override_button"),
                ) {
                    Text(strings.btnConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverrideDialog = false }) { Text(strings.btnCancel) }
            },
        )
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(strings.btnCancelShipment) },
            text = {
                Column {
                    Text(strings.confirmCancelShipment, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        placeholder = { Text("Cancellation reason") },
                        modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelShipment(shipment.id, reasonInput.ifBlank { "Dispatch cancelled" })
                        showCancelDialog = false
                    },
                    modifier = Modifier.testTag("confirm_cancel_shipment_button"),
                ) {
                    Text(strings.btnConfirm, color = colors.destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text(strings.btnCancel) }
            },
        )
    }
}
