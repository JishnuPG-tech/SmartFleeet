package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.ShipmentEntity
import com.example.data.local.ShipmentEventEntity
import com.example.data.local.UserEntity
import com.example.hardware.GpsReading
import com.example.i18n.LocalAppStrings
import com.example.ui.components.KeralaRouteCorridor
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanGroupedCard
import com.example.ui.components.VahanMetricTile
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
    onTriggerSos: (ShipmentEntity?) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val myShipments = remember(shipments, driver.id) {
        shipments.filter { it.driverId == driver.id }
    }
    val newJobs = remember(myShipments) { myShipments.filter { it.status == "assigned" } }
    val activeTrips = remember(myShipments) {
        myShipments.filter { it.status in listOf("accepted", "loading", "transit", "arriving") }
    }
    val completedTrips = remember(myShipments) {
        myShipments.filter { it.status in listOf("delivered", "declined", "cancelled") }
    }

    var selectedSegment by remember {
        mutableIntStateOf(if (activeTrips.isNotEmpty()) 1 else if (newJobs.isNotEmpty()) 0 else 1)
    }
    var declineTargetId by remember { mutableStateOf<String?>(null) }
    var startTripConfirmId by remember { mutableStateOf<String?>(null) }
    var sosConfirmOpen by remember { mutableStateOf(false) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Driver Header Banner + SOS
            item {
                VahanGroupedCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = driver.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.text,
                            )
                            Text(
                                text = driver.vehiclePlate.ifBlank { "KL Fleet Unit" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.brand,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Surface(
                            onClick = { sosConfirmOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.destructiveSoft,
                            modifier = Modifier.testTag("driver_sos_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.Warning,
                                    contentDescription = strings.btnSosAlert,
                                    tint = colors.sos,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.btnSosAlert,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.sos,
                                )
                            }
                        }
                    }
                }
            }

            // Live GPS Banner when trip is in transit
            if (activeTransitTrip != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isTrackingGps) colors.brandLight else colors.statusWaitingSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    if (isTrackingGps) Icons.Filled.GpsFixed else Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = if (isTrackingGps) colors.brand else colors.statusWaiting,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isTrackingGps) strings.gpsActiveBanner else strings.gpsPermissionNeeded,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.text,
                                    )
                                    val gpsText = if (liveGps != null) {
                                        "%.4f, %.4f • %.0f km/h".format(
                                            liveGps.latitude,
                                            liveGps.longitude,
                                            liveGps.speedKmh,
                                        )
                                    } else if (activeTransitTrip.lastLat != null && activeTransitTrip.lastLng != null) {
                                        "%.4f, %.4f".format(activeTransitTrip.lastLat, activeTransitTrip.lastLng)
                                    } else {
                                        "Acquiring GPS fix..."
                                    }
                                    Text(
                                        text = gpsText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            if (!hasLocationPermission) {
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
                                    Text(strings.btnEnableGps)
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "${strings.driverNewJobs} (${newJobs.size})",
                        "${strings.driverActiveTrip} (${activeTrips.size})",
                        "${strings.driverHistory} (${completedTrips.size})",
                    ).forEachIndexed { idx, title ->
                        FilterChip(
                            selected = selectedSegment == idx,
                            onClick = { selectedSegment = idx },
                            label = { Text(title, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("driver_segment_$idx"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.brand,
                                selectedLabelColor = colors.onBrand,
                                containerColor = colors.surfaceElevated,
                                labelColor = colors.text,
                            ),
                        )
                    }
                }
            }

            val visibleList = when (selectedSegment) {
                0 -> newJobs
                1 -> activeTrips
                else -> completedTrips
            }

            if (visibleList.isEmpty()) {
                item {
                    VahanGroupedCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Filled.LocalShipping,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = when (selectedSegment) {
                                    0 -> strings.noNewJobs
                                    1 -> strings.noActiveTrip
                                    else -> strings.noHistory
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when (selectedSegment) {
                                    0 -> strings.noNewJobsSub
                                    1 -> strings.noActiveTripSub
                                    else -> ""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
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

    // Decline Reason Dialog
    if (declineTargetId != null) {
        val target = declineTargetId!!
        AlertDialog(
            onDismissRequest = { declineTargetId = null },
            title = { Text(strings.declineModalTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

    // Start Trip Confirmation Dialog
    if (startTripConfirmId != null) {
        val target = startTripConfirmId!!
        AlertDialog(
            onDismissRequest = { startTripConfirmId = null },
            title = { Text(strings.confirmStartTitle) },
            text = { Text(strings.confirmStartDesc) },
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
                    Text(strings.btnConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { startTripConfirmId = null }) { Text(strings.btnCancel) }
            },
        )
    }

    // SOS Confirmation Dialog
    if (sosConfirmOpen) {
        AlertDialog(
            onDismissRequest = { sosConfirmOpen = false },
            title = { Text(strings.btnSosAlert) },
            text = { Text("Broadcast an emergency SOS alert with your live location to Kochi Dispatch Hub?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTriggerSos(activeTrips.firstOrNull())
                        sosConfirmOpen = false
                    },
                    modifier = Modifier.testTag("confirm_sos_button"),
                ) {
                    Text(strings.btnConfirm, color = colors.sos)
                }
            },
            dismissButton = {
                TextButton(onClick = { sosConfirmOpen = false }) { Text(strings.btnCancel) }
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

    VahanGroupedCard(
        title = "${shipment.code} • ₹${shipment.allowanceAmount}",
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VahanMetricTile(
                label = strings.cargoTitle,
                value = "${shipment.weightTons} T",
                modifier = Modifier.weight(1f),
            )
            VahanMetricTile(
                label = strings.receiverName,
                value = shipment.receiverName,
                modifier = Modifier.weight(1.4f),
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = shipment.cargoTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
        )
        if (shipment.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = shipment.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        Spacer(Modifier.height(14.dp))

        when (shipment.status) {
            "assigned" -> {
                VahanButton(
                    text = strings.btnAccept,
                    icon = Icons.Filled.Check,
                    onClick = onAccept,
                    tag = "accept_trip_${shipment.id}",
                )
                Spacer(Modifier.height(10.dp))
                VahanButton(
                    text = strings.btnDecline,
                    style = VahanButtonStyle.OUTLINE,
                    icon = Icons.Filled.Close,
                    onClick = onDeclineClick,
                    tag = "decline_trip_${shipment.id}",
                )
            }
            "accepted" -> {
                VahanButton(
                    text = strings.btnLoading,
                    icon = Icons.Filled.Inventory2,
                    onClick = onMarkLoading,
                    tag = "mark_loading_${shipment.id}",
                )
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
                VahanButton(
                    text = strings.btnReached,
                    icon = Icons.Filled.LocalShipping,
                    onClick = onMarkArriving,
                    tag = "mark_arriving_${shipment.id}",
                )
                Spacer(Modifier.height(10.dp))
                VahanButton(
                    text = strings.btnEnterOtp,
                    style = VahanButtonStyle.SECONDARY,
                    icon = Icons.Filled.Pin,
                    onClick = onOpenPod,
                    tag = "open_pod_${shipment.id}",
                )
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
            Spacer(Modifier.height(10.dp))
            VahanButton(
                text = "${strings.btnCallReceiver} (${shipment.receiverPhone})",
                style = VahanButtonStyle.OUTLINE,
                icon = Icons.Filled.Call,
                onClick = onCallReceiver,
                tag = "call_receiver_${shipment.id}",
            )
        }

        if (events.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = colors.divider)
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.timelineHeader,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            VahanTimeline(events = events.takeLast(4))
        }
    }
}

@Composable
fun DriverEarningsScreen(
    driver: UserEntity,
    shipments: List<ShipmentEntity>,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val driverTrips = remember(shipments, driver.id) {
        shipments.filter { it.driverId == driver.id && it.status != "cancelled" && it.status != "declined" }
    }
    val totalBata = driverTrips.sumOf { it.allowanceAmount } + 28_500
    val pendingBata = driverTrips.filter { !it.isPaid }.sumOf { it.allowanceAmount }
    val totalKm = driverTrips.sumOf { it.totalDistanceKm } + 3_420

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                VahanGroupedCard {
                    Text(
                        text = strings.totalMonthlyBata,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "₹ %,d".format(totalBata),
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.brand,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VahanMetricTile(
                            label = strings.metricTrips,
                            value = "${driver.totalTripsCompleted}",
                            modifier = Modifier.weight(1f),
                        )
                        VahanMetricTile(
                            label = strings.metricHighwayKm,
                            value = "%,d".format(totalKm),
                            modifier = Modifier.weight(1f),
                        )
                        VahanMetricTile(
                            label = strings.metricPending,
                            value = "₹%,d".format(pendingBata),
                            accentColor = colors.statusWaiting,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                VahanGroupedCard(title = strings.tripAllowanceHistory) {
                    if (driverTrips.isEmpty()) {
                        Text(strings.noHistory, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    } else {
                        driverTrips.forEachIndexed { idx, trip ->
                            if (idx > 0) HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trip.code, style = MaterialTheme.typography.titleMedium, color = colors.text)
                                    Text(
                                        "${trip.originCode} → ${trip.destCode} • ${trip.totalDistanceKm} km",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹ ${trip.allowanceAmount}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.text,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    VahanStatusChip(
                                        status = if (trip.isPaid) "paid" else "waiting",
                                        label = if (trip.isPaid) strings.statusPaid else strings.statusPendingPayout,
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            VahanGroupedCard(
                title = strings.driverProfileTitle,
                trailing = { VahanStatusChip(status = driver.status) },
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.fullNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("driver_profile_name"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = vehiclePlate,
                    onValueChange = { vehiclePlate = it.uppercase() },
                    label = { Text(strings.vehiclePlateLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("driver_profile_plate"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = license,
                    onValueChange = { license = it.uppercase() },
                    label = { Text(strings.licenseLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("driver_profile_license"),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${strings.phoneLabel}: +91 ${driver.phone}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(16.dp))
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
