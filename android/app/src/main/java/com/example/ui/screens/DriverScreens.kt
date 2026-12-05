package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.KeralaHubs
import com.example.data.local.ShipmentEntity
import com.example.data.local.ShipmentEventEntity
import com.example.data.local.UserEntity
import com.example.hardware.GpsReading
import com.example.i18n.LocalAppStrings
import com.example.ui.components.KeralaRouteCorridor
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanEmptyStateView
import com.example.ui.components.VahanGroupedCard
import com.example.ui.components.VahanStatusChip
import com.example.ui.components.VahanTimeline
import com.example.ui.theme.LocalVahanColors

@Composable
fun DriverTripsScreen(
    driver: UserEntity,
    shipments: List<ShipmentEntity>,
    eventsByShipment: Map<String, List<ShipmentEventEntity>>,
    liveGps: GpsReading?,
    isTrackingGps: Boolean,
    onAccept: (String) -> Unit,
    onDecline: (String, String) -> Unit,
    onMarkLoading: (String) -> Unit,
    onStartTrip: (String) -> Unit,
    onMarkArriving: (String) -> Unit,
    onStartGps: (String) -> Unit,
    onOpenPod: (String) -> Unit,
    onTriggerSos: (ShipmentEntity?) -> Unit = {},
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val myShipments = remember(shipments, driver.id) {
        shipments.filter { it.driverId == driver.id }
    }
    val newJobs = remember(myShipments) { myShipments.filter { it.status == "assigned" } }
    val activeTrips = remember(myShipments) {
        myShipments.filter {
            it.status in listOf(
                "accepted",
                "reached_pickup",
                "loading",
                "loaded",
                "transit",
                "in_transit",
                "arriving",
                "reached_drop",
            )
        }
    }
    val completedTrips = remember(myShipments) {
        myShipments.filter { it.status in listOf("delivered", "declined", "cancelled") }
    }

    var selectedSegment by remember {
        mutableIntStateOf(if (newJobs.isNotEmpty()) 0 else if (activeTrips.isNotEmpty()) 1 else 0)
    }

    LaunchedEffect(newJobs.size) {
        if (newJobs.isNotEmpty()) {
            selectedSegment = 0
        }
    }
    var declineTargetId by remember { mutableStateOf<String?>(null) }
    var startTripConfirmId by remember { mutableStateOf<String?>(null) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val activeTransitTrip = activeTrips.firstOrNull { it.status in listOf("transit", "arriving") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted && activeTransitTrip != null) {
            onStartGps(activeTransitTrip.id)
        }
    }

    LaunchedEffect(activeTransitTrip?.id, hasLocationPermission) {
        if (activeTransitTrip != null && hasLocationPermission) {
            onStartGps(activeTransitTrip.id)
        }
    }

    val locationManager = remember(context) { context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager }
    val isGpsHardwareEnabled = remember(locationManager) { locationManager?.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) == true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Show GPS Disabled Banner if hardware GPS toggle is OFF during active trip
            if (activeTransitTrip != null && !isGpsHardwareEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.brand.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, colors.brand.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = null,
                                tint = colors.brand,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Location Services Disabled",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.text,
                                )
                                Text(
                                    text = "Turn on GPS in phone settings for 100% accurate live trip tracking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            VahanButton(
                                text = "Enable",
                                style = VahanButtonStyle.PRIMARY,
                                onClick = {
                                    runCatching {
                                        val intent = Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Show Location Permission Prompt only if missing
            if (activeTransitTrip != null && !hasLocationPermission) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.statusWaitingSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GpsFixed,
                                    contentDescription = null,
                                    tint = colors.statusWaiting,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Enable GPS for navigation tracking",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            TextButton(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                        ),
                                    )
                                },
                                modifier = Modifier.testTag("enable_gps_button"),
                            ) {
                                Text(strings.btnEnableGps, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // High-priority Alert Banner for newly assigned tasks
            if (newJobs.isNotEmpty() && selectedSegment != 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.statusWaitingSoft,
                        border = BorderStroke(1.dp, colors.statusWaiting),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedSegment = 0 },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(colors.statusWaiting),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${newJobs.size} New Task Assigned",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.statusWaiting,
                                    )
                                    val topJob = newJobs.first()
                                    Text(
                                        text = "${topJob.code} · ${topJob.originCity} → ${topJob.destCity} (${topJob.cargoTitle})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.text,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.statusWaiting,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }

            // Segmented Filter Tabs: New | Active | Done (Clean, balanced 1/3, never truncates!)
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(2.dp),
                    ) {
                        val newJobsLabel = if (newJobs.isNotEmpty()) "${strings.driverNewJobs} (${newJobs.size})" else strings.driverNewJobs
                        val activeTripsLabel = if (activeTrips.isNotEmpty()) "${strings.driverActiveTrip} (${activeTrips.size})" else strings.driverActiveTrip
                        val historyLabel = if (completedTrips.isNotEmpty()) "${strings.driverHistory} (${completedTrips.size})" else strings.driverHistory
                        val tabs = listOf(
                            newJobsLabel to newJobs.size,
                            activeTripsLabel to activeTrips.size,
                            historyLabel to completedTrips.size,
                        )
                        tabs.forEachIndexed { idx, (label, count) ->
                            val isSelected = selectedSegment == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) colors.brand else colors.surfaceElevated)
                                    .clickable { selectedSegment = idx }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) colors.onBrand else colors.text,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // List of trips for selected tab
            val visibleList = when (selectedSegment) {
                0 -> newJobs
                1 -> activeTrips
                else -> completedTrips
            }

            if (visibleList.isEmpty()) {
                item {
                    VahanEmptyStateView(
                        icon = when (selectedSegment) {
                            0 -> Icons.Filled.Inventory2
                            1 -> Icons.Filled.LocalShipping
                            else -> Icons.Filled.Check
                        },
                        title = when (selectedSegment) {
                            0 -> "No New Tasks Assigned"
                            1 -> "No Active Trips"
                            else -> "No Completed Deliveries Yet"
                        },
                        description = when (selectedSegment) {
                            0 -> "When dispatch assigns a new shipment to your vehicle, it will appear here instantly."
                            1 -> "Accept an assigned task from the 'New Loads' tab to start live transit."
                            else -> "Your completed delivery records and POD proofs will be saved here."
                        },
                    )
                }
            } else {
                items(visibleList, key = { it.id }) { shipment ->
                    DriverShipmentCard(
                        shipment = shipment,
                        events = eventsByShipment[shipment.id].orEmpty(),
                        onAccept = {
                            onAccept(shipment.id)
                            selectedSegment = 1
                        },
                        onDeclineClick = { declineTargetId = shipment.id },
                        onMarkLoading = { onMarkLoading(shipment.id) },
                        onStartTripClick = { startTripConfirmId = shipment.id },
                        onMarkArriving = { onMarkArriving(shipment.id) },
                        onOpenPod = { onOpenPod(shipment.id) },
                        onCallReceiver = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${shipment.receiverPhone}"))
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
            }
        }
    }

    // Decline Dialog
    if (declineTargetId != null) {
        val target = declineTargetId!!
        AlertDialog(
            onDismissRequest = { declineTargetId = null },
            title = { Text(strings.declineModalTitle, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(strings.reasonVehicle, strings.reasonUnwell, strings.reasonOther).forEach { reason ->
                        VahanButton(
                            text = reason,
                            style = VahanButtonStyle.OUTLINE,
                            onClick = {
                                onDecline(target, reason)
                                declineTargetId = null
                            },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { declineTargetId = null }) { Text(strings.btnCancel) }
            },
        )
    }

    // Start Trip Confirm Dialog
    if (startTripConfirmId != null) {
        val target = startTripConfirmId!!
        AlertDialog(
            onDismissRequest = { startTripConfirmId = null },
            title = { Text(strings.confirmStartTitle, style = MaterialTheme.typography.titleMedium) },
            text = { Text(strings.confirmStartDesc, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onStartTrip(target)
                        startTripConfirmId = null
                        if (!hasLocationPermission) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        } else {
                            onStartGps(target)
                        }
                    },
                    modifier = Modifier.testTag("confirm_start_trip_button"),
                ) {
                    Text(strings.btnConfirm, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { startTripConfirmId = null }) { Text(strings.btnCancel) }
            },
        )
    }
}

@Composable
private fun DriverShipmentCard(
    shipment: ShipmentEntity,
    events: List<ShipmentEventEntity>,
    onAccept: () -> Unit,
    onDeclineClick: () -> Unit,
    onMarkLoading: () -> Unit,
    onStartTripClick: () -> Unit,
    onMarkArriving: () -> Unit,
    onOpenPod: () -> Unit,
    onCallReceiver: () -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val effectiveStatus = if (shipment.status in listOf("arriving", "arrived") && shipment.progress < 0.90f) {
        "transit"
    } else {
        shipment.status
    }
    val isArriving = effectiveStatus == "arriving"
    val displayTitle = shipment.driverName?.takeIf { it.isNotBlank() } ?: strings.driverActiveTrip
    VahanGroupedCard(
        title = displayTitle,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    shipment.code,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                VahanStatusChip(status = effectiveStatus)
            }
        },
        modifier = Modifier.animateContentSize(),
    ) {
        if (isArriving) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.brandLight,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Arrived at destination hub",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.brand,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        val (resolvedOrigin, resolvedDest) = KeralaHubs.resolveCorridor(
            shipment.originCity.ifBlank { shipment.originCode },
            shipment.destCity.ifBlank { shipment.destCode }
        )
        KeralaRouteCorridor(
            originCode = resolvedOrigin.code,
            originCity = resolvedOrigin.name,
            destCode = resolvedDest.code,
            destCity = resolvedDest.name,
            progress = shipment.progress,
            distanceKm = shipment.totalDistanceKm,
        )

        Spacer(Modifier.height(8.dp))

        val localizedCargo = if (strings.isMalayalam) {
            when (shipment.cargoTitle) {
                "Container Electronics & Components" -> "കണ്ടെയ്നർ ഇലക്ട്രോണിക്സ്"
                "Automotive Machinery Parts" -> "ഓട്ടോമോട്ടീവ് പാർട്സ്"
                "FMCG Packaged Goods" -> "നിത്യോപയോഗ സാധനങ്ങൾ"
                else -> shipment.cargoTitle
            }
        } else shipment.cargoTitle

        // Structured Cargo, Weight & Consignee Details
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceHighlight,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Row 1: Cargo details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Cargo details",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = localizedCargo,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                    )
                }

                HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)

                // Row 2: Consignee phone
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Consignee phone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (shipment.receiverPhone.startsWith("+")) shipment.receiverPhone else "+91 ${shipment.receiverPhone}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.brand,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onCallReceiver() },
                    )
                }

                HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)

                // Row 3: Weight
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Weight",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.brandLight,
                    ) {
                        Text(
                            text = "${shipment.weightTons} T",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.brand,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (shipment.status) {
            "assigned" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1.5f)) {
                        VahanButton(
                            text = strings.btnAccept,
                            icon = Icons.Filled.Check,
                            onClick = onAccept,
                            tag = "accept_trip_${shipment.id}",
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        VahanButton(
                            text = strings.btnDecline,
                            style = VahanButtonStyle.OUTLINE,
                            icon = Icons.Filled.Close,
                            onClick = onDeclineClick,
                            tag = "decline_trip_${shipment.id}",
                        )
                    }
                }
            }
            "accepted" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        VahanButton(
                            text = strings.btnLoading,
                            icon = Icons.Filled.Inventory2,
                            onClick = onMarkLoading,
                            tag = "mark_loading_${shipment.id}",
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        VahanButton(
                            text = strings.btnStartTrip,
                            style = VahanButtonStyle.SECONDARY,
                            icon = Icons.Filled.Navigation,
                            onClick = onStartTripClick,
                            tag = "start_trip_${shipment.id}",
                        )
                    }
                }
            }
            "loading" -> {
                VahanButton(
                    text = strings.btnStartTrip,
                    icon = Icons.Filled.Navigation,
                    onClick = onStartTripClick,
                    tag = "start_trip_${shipment.id}",
                )
            }
            "transit" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        VahanButton(
                            text = strings.btnReached,
                            icon = Icons.Filled.LocalShipping,
                            onClick = onMarkArriving,
                            tag = "mark_arriving_${shipment.id}",
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        VahanButton(
                            text = strings.btnEnterOtp,
                            style = VahanButtonStyle.SECONDARY,
                            icon = Icons.Filled.Pin,
                            onClick = onOpenPod,
                            tag = "open_pod_${shipment.id}",
                        )
                    }
                }
            }
            "arriving" -> {
                VahanButton(
                    text = strings.btnEnterOtp,
                    icon = Icons.Filled.Pin,
                    onClick = onOpenPod,
                    tag = "open_pod_${shipment.id}",
                )
            }
        }

        if (shipment.status in listOf("accepted", "loading", "transit", "arriving")) {
            Spacer(Modifier.height(6.dp))
            VahanButton(
                text = "${strings.btnCallReceiver} (${shipment.receiverPhone})",
                style = VahanButtonStyle.OUTLINE,
                icon = Icons.Filled.Call,
                onClick = onCallReceiver,
                tag = "call_receiver_${shipment.id}",
            )
        }

        // Always display Shipment Journey Timeline (Matching Image 5)
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.divider)
        Spacer(Modifier.height(10.dp))
        val shipmentEvents = remember(events, shipment.id, effectiveStatus) {
            val baseList = if (events.isNotEmpty()) {
                events.filter { event ->
                    when (effectiveStatus) {
                        "assigned" -> event.type in listOf("assigned", "created")
                        "accepted" -> event.type in listOf("assigned", "created", "accepted")
                        "loading" -> event.type in listOf("assigned", "created", "accepted", "loading", "loaded", "picked_up")
                        "transit" -> event.type in listOf("assigned", "created", "accepted", "loading", "loaded", "picked_up", "transit")
                        "arriving" -> event.type in listOf("assigned", "created", "accepted", "loading", "loaded", "picked_up", "transit", "arriving", "arrived")
                        "delivered" -> true
                        else -> true
                    }
                }
            } else {
                val list = mutableListOf<ShipmentEventEntity>()
                list.add(
                    ShipmentEventEntity(
                        shipmentId = shipment.id,
                        type = "assigned",
                        text = "${shipment.originCity} Logistics Terminal — Order booked",
                        timestampMs = shipment.updatedAt - 14400000,
                    )
                )
                if (effectiveStatus in listOf("accepted", "loading", "transit", "arriving", "delivered")) {
                    list.add(
                        ShipmentEventEntity(
                            shipmentId = shipment.id,
                            type = "loading",
                            text = "${shipment.originCity} Hub — Cargo loaded (${shipment.cargoTitle})",
                            timestampMs = shipment.updatedAt - 7200000,
                        )
                    )
                }
                if (effectiveStatus in listOf("transit", "arriving", "delivered")) {
                    list.add(
                        ShipmentEventEntity(
                            shipmentId = shipment.id,
                            type = "transit",
                            text = "National Freight Corridor — En route to ${shipment.destCity}",
                            timestampMs = shipment.updatedAt - 3600000,
                        )
                    )
                }
                if (effectiveStatus in listOf("arriving", "delivered")) {
                    list.add(
                        ShipmentEventEntity(
                            shipmentId = shipment.id,
                            type = "arriving",
                            text = "${shipment.destCity} Terminal — Arrived at hub gate",
                            timestampMs = shipment.updatedAt - 1800000,
                        )
                    )
                }
                if (effectiveStatus == "delivered") {
                    list.add(
                        ShipmentEventEntity(
                            shipmentId = shipment.id,
                            type = "delivered",
                            text = "${shipment.destCity} Terminal — Freight delivered to ${shipment.receiverName}",
                            timestampMs = shipment.updatedAt,
                        )
                    )
                }
                list
            }
            baseList
        }
    }
}

@Composable
fun DriverProfileScreen(
    driver: UserEntity,
    onSave: (name: String, vehiclePlate: String, license: String) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var name by remember(driver.id) { mutableStateOf(driver.name) }
    var vehiclePlate by remember(driver.id) { mutableStateOf(driver.vehiclePlate) }
    var license by remember(driver.id) { mutableStateOf(driver.licenseNumber) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VahanGroupedCard(
                title = strings.driverProfileTitle,
                trailing = { VahanStatusChip(status = driver.status) },
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.fullNameLabel, style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = true,
                    ),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("driver_profile_name"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = vehiclePlate,
                    onValueChange = { vehiclePlate = it.uppercase() },
                    label = { Text(strings.vehiclePlateLabel, style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                    ),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("driver_profile_plate"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it.uppercase() },
                    label = { Text(strings.licenseLabel, style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                    ),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("driver_profile_license"),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${strings.phoneLabel}: +91 ${driver.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                VahanButton(
                    text = strings.btnSaveProfile,
                    icon = Icons.Filled.Save,
                    tag = "driver_profile_save_button",
                    onClick = {
                        if (name.isNotBlank() && vehiclePlate.isNotBlank()) {
                            onSave(name, vehiclePlate, license)
                        }
                    },
                )
            }
        }
    }
}
