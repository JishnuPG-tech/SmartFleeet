package com.example.ui.screens

import com.example.ui.components.SmartFleetMapView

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.filled.Inventory2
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AlertEntity
import com.example.data.local.PodRecordEntity
import com.example.data.local.KeralaHubs
import com.example.data.local.ShipmentEntity
import com.example.data.local.ShipmentEventEntity
import com.example.data.local.UserEntity
import com.example.i18n.LocalAppStrings
import com.example.ui.components.KeralaRouteCorridor
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanEmptyStateView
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
                "delayed" -> s.status in listOf("declined", "cancelled", "failed") || s.otpLocked
                else -> s.status !in listOf("declined", "cancelled", "failed") && !s.otpLocked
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

            // Search & Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = true),
                        shape = RoundedCornerShape(12.dp),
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
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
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
                    VahanEmptyStateView(
                        icon = Icons.Filled.Inventory2,
                        title = if (searchQuery.isNotBlank() || selectedFilter != "all") "No Shipments Match Filter" else "No Shipments Found",
                        description = if (searchQuery.isNotBlank()) "Try adjusting your search query or status filter." else "Click 'New Job' tab to assign a new load to a driver.",
                    )
                }
            } else {
                items(filteredShipments, key = { it.id }) { shipment ->
                    val displayDriver = shipment.driverName?.takeIf { it.isNotBlank() } ?: strings.unassignedDriver
                    VahanGroupedCard(
                        title = displayDriver,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    shipment.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.width(6.dp))
                                VahanStatusChip(status = shipment.status)
                            }
                        },
                        modifier = Modifier
                            .clickable { onSelectShipment(shipment.id) }
                            .testTag("admin_shipment_card_${shipment.id}"),
                    ) {
                        val (listOrigin, listDest) = KeralaHubs.resolveCorridor(
                            shipment.originCity.ifBlank { shipment.originCode },
                            shipment.destCity.ifBlank { shipment.destCode }
                        )
                        KeralaRouteCorridor(
                            originCode = listOrigin.code,
                            originCity = listOrigin.name,
                            destCode = listDest.code,
                            destCity = listDest.name,
                            progress = shipment.progress,
                            distanceKm = shipment.totalDistanceKm,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val localizedCargo = if (strings.isMalayalam) {
                                when (shipment.cargoTitle) {
                                    "Container Electronics & Components" -> "കണ്ടെയ്നർ ഇലക്ട്രോണിക്സ്"
                                    "Automotive Machinery Parts" -> "ഓട്ടോമോട്ടീവ് പാർട്സ്"
                                    "FMCG Packaged Goods" -> "നിത്യോപയോഗ സാധനങ്ങൾ"
                                    else -> shipment.cargoTitle
                                }
                            } else shipment.cargoTitle

                            Text(
                                text = "$localizedCargo · ${shipment.weightTons} T",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            if (!shipment.truckPlate.isNullOrBlank()) {
                                Text(
                                    text = shipment.truckPlate,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.brand,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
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
    val displayDriver = shipment.driverName?.takeIf { it.isNotBlank() } ?: strings.unassignedDriver

    var showReassignDialog by remember { mutableStateOf(false) }
    var showOverrideDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var reasonInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${strings.tripPrefix} ${shipment.code}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Driver: $displayDriver · ${shipment.truckPlate?.takeIf { it.isNotBlank() } ?: "Truck Assigned"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                },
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
                val (resolvedOrigin, resolvedDest) = KeralaHubs.resolveCorridor(
                    shipment.originCity.ifBlank { shipment.originCode },
                    shipment.destCity.ifBlank { shipment.destCode }
                )

                val effectiveStatus = if (shipment.status in listOf("arriving", "arrived") && shipment.progress < 0.90f) {
                    "transit"
                } else {
                    shipment.status
                }

                // 1. Route Corridor Card
                VahanGroupedCard(
                    title = displayDriver,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = shipment.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(6.dp))
                            VahanStatusChip(status = effectiveStatus)
                        }
                    },
                ) {
                    KeralaRouteCorridor(
                        originCode = resolvedOrigin.code,
                        originCity = resolvedOrigin.name,
                        destCode = resolvedDest.code,
                        destCity = resolvedDest.name,
                        progress = shipment.progress,
                        distanceKm = shipment.totalDistanceKm,
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)
                    Spacer(Modifier.height(8.dp))

                    // Column-by-column organized details with ample space so vehicle plate never wraps
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                text = strings.cargoAndWeight,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${shipment.cargoTitle} (${shipment.weightTons} T)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = strings.vehicleNumber,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = shipment.truckPlate?.takeIf { it.isNotBlank() } ?: strings.notAssigned,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.brand,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // 2. Standalone Street Map with Live Realtime Tracking & Driving Directions
                SmartFleetMapView(
                    originCity = resolvedOrigin.name,
                    originLat = resolvedOrigin.lat,
                    originLng = resolvedOrigin.lng,
                    destCity = resolvedDest.name,
                    destLat = resolvedDest.lat,
                    destLng = resolvedDest.lng,
                    currentLat = shipment.lastLat,
                    currentLng = shipment.lastLng,
                    truckPlate = shipment.truckPlate?.takeIf { it.isNotBlank() } ?: "KL-07-CD-5678",
                    progress = shipment.progress,
                    receiverName = shipment.receiverName,
                    dropAddress = "${resolvedDest.name} Terminal, Kerala",
                    status = effectiveStatus,
                    cargoTitle = shipment.cargoTitle,
                    weightTons = shipment.weightTons,
                    allowanceAmount = shipment.allowanceAmount,
                )

                VahanGroupedCard(title = strings.receiverInfoHeader) {
                    val displayOtp = shipment.otp.ifBlank {
                        ((shipment.id.hashCode().let { kotlin.math.abs(it) } % 9000) + 1000).toString()
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Name",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            Text(
                                text = shipment.receiverName.ifBlank { "Consignee" },
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Phone",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            Text(
                                text = shipment.receiverPhone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Delivery OTP",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.brandLight,
                            ) {
                                Text(
                                    text = displayOtp,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.brand,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (shipment.lastLat != null && shipment.lastLng != null) {
                    VahanGroupedCard(title = strings.liveTelemetryHeader) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = colors.brand, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                val latStr = "%.4f".format(shipment.lastLat)
                                val lngStr = "%.4f".format(shipment.lastLng)
                                val speedStr = "%.0f".format(shipment.lastSpeedKmh)
                                val progressPct = (shipment.progress * 100).toInt()
                                Text(
                                    text = "$latStr, $lngStr",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "$speedStr km/h · $progressPct%",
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
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.statusSuccess, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "OTP ${podRecord.otpCode} · ${podRecord.recipientName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.statusSuccess,
                                fontWeight = FontWeight.Bold,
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
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp)),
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

                val resolvedEvents = remember(events, shipment.id, effectiveStatus, shipment.progress) {
                    val baseTime = if (shipment.updatedAt > 0) shipment.updatedAt else System.currentTimeMillis()
                    val byType = events.associateBy { it.type }
                    val list = mutableListOf<com.example.data.local.ShipmentEventEntity>()
                    // 1. Dispatch & Driver Assignment
                    list.add(
                        byType["assigned"] ?: byType["created"] ?: com.example.data.local.ShipmentEventEntity(
                            shipmentId = shipment.id,
                            type = "assigned",
                            text = "${shipment.originCity} Logistics Terminal — Load assigned to ${shipment.driverName ?: "Driver"} (${shipment.truckPlate ?: "KL-07-CD-5678"})",
                            timestampMs = baseTime - 14_400_000L,
                        )
                    )
                    // 2. Loading
                    if (effectiveStatus in listOf("accepted", "loading", "transit", "arriving", "delivered")) {
                        list.add(
                            byType["loading"] ?: byType["loaded"] ?: byType["picked_up"] ?: com.example.data.local.ShipmentEventEntity(
                                shipmentId = shipment.id,
                                type = "loading",
                                text = "Cargo loaded (${shipment.cargoTitle}, ${shipment.weightTons} T) at ${shipment.originCity} Hub",
                                timestampMs = baseTime - 10_800_000L,
                            )
                        )
                    }
                    // 3. Transit / En route
                    if (effectiveStatus in listOf("transit", "arriving", "delivered")) {
                        val percent = (shipment.progress * 100).toInt().coerceIn(0, 100)
                        val coveredKm = (shipment.totalDistanceKm * shipment.progress).toInt()
                        list.add(
                            byType["transit"] ?: com.example.data.local.ShipmentEventEntity(
                                shipmentId = shipment.id,
                                type = "transit",
                                text = "In Transit on National Freight Corridor (${percent}% completed · ${coveredKm} km covered)",
                                timestampMs = baseTime - 3_600_000L,
                            )
                        )
                    }
                    // 4. Arrived at Destination
                    if (effectiveStatus in listOf("arriving", "delivered")) {
                        list.add(
                            byType["arriving"] ?: byType["arrived"] ?: com.example.data.local.ShipmentEventEntity(
                                shipmentId = shipment.id,
                                type = "arriving",
                                text = "Arrived at ${shipment.destCity} Terminal destination gate",
                                timestampMs = baseTime - 600_000L,
                            )
                        )
                    }
                    // 5. Delivered
                    if (effectiveStatus == "delivered") {
                        list.add(
                            byType["delivered"] ?: com.example.data.local.ShipmentEventEntity(
                                shipmentId = shipment.id,
                                type = "delivered",
                                text = "Freight delivered & consignee OTP verified (${shipment.receiverName})",
                                timestampMs = baseTime,
                            )
                        )
                    }
                    list
                }

                VahanTimeline(events = resolvedEvents)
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
                                text = "${drv.name} · ${drv.vehiclePlate}",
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
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = true),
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