package com.example.ui.screens

import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.KeralaHub
import com.example.data.local.KeralaHubs
import com.example.data.local.UserEntity
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.components.VahanEmptyStateView
import com.example.ui.components.VahanGroupedCard
import com.example.ui.components.VahanStatusChip
import com.example.ui.theme.LocalVahanColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDispatchScreen(
    drivers: List<UserEntity>,
    onDispatch: (
        origin: KeralaHub,
        dest: KeralaHub,
        cargo: String,
        weight: Double,
        receiverName: String,
        receiverPhone: String,
        driverId: String,
        notes: String,
        allowance: Int,
    ) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    val activeDrivers = remember(drivers) {
        drivers.filter { it.role == "driver" && it.status in listOf("available", "on_trip", "active") }
    }

    var origin by remember { mutableStateOf(KeralaHubs.all[0]) } // Kochi
    var dest by remember { mutableStateOf(KeralaHubs.all[1]) } // Kozhikode
    var originMenuOpen by remember { mutableStateOf(false) }
    var destMenuOpen by remember { mutableStateOf(false) }
    var driverMenuOpen by remember { mutableStateOf(false) }

    var selectedDriver by remember(activeDrivers) { mutableStateOf(activeDrivers.firstOrNull()) }
    var cargo by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("18.0") }
    var receiverName by remember { mutableStateOf("") }
    var receiverPhone by remember { mutableStateOf("") }
    var allowance by remember { mutableStateOf("1600") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val estimatedKm = remember(origin, dest) {
        KeralaHubs.calculateRoadDistanceKm(origin.lat, origin.lng, dest.lat, dest.lng)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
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
            VahanGroupedCard(title = strings.dispatchTitle) {
                Text(strings.dispatchSub, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Spacer(Modifier.height(14.dp))

                // Origin Hub Picker
                ExposedDropdownMenuBox(
                    expanded = originMenuOpen,
                    onExpandedChange = { originMenuOpen = !originMenuOpen },
                ) {
                    OutlinedTextField(
                        value = "${origin.name} (${origin.code})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.originHub) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originMenuOpen) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("dispatch_origin_dropdown"),
                    )
                    ExposedDropdownMenu(
                        expanded = originMenuOpen,
                        onDismissRequest = { originMenuOpen = false },
                    ) {
                        KeralaHubs.all.forEach { hub ->
                            DropdownMenuItem(
                                text = { Text("${hub.name} (${hub.code})") },
                                onClick = {
                                    origin = hub
                                    originMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Destination Hub Picker
                ExposedDropdownMenuBox(
                    expanded = destMenuOpen,
                    onExpandedChange = { destMenuOpen = !destMenuOpen },
                ) {
                    OutlinedTextField(
                        value = "${dest.name} (${dest.code})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.destHub) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = destMenuOpen) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("dispatch_dest_dropdown"),
                    )
                    ExposedDropdownMenu(
                        expanded = destMenuOpen,
                        onDismissRequest = { destMenuOpen = false },
                    ) {
                        KeralaHubs.all.forEach { hub ->
                            DropdownMenuItem(
                                text = { Text("${hub.name} (${hub.code})") },
                                onClick = {
                                    dest = hub
                                    destMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.brandLight,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${origin.code} → ${dest.code} • Estimated Highway Corridor: $estimatedKm km",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.brand,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = cargo,
                    onValueChange = { cargo = it; errorMsg = null },
                    label = { Text(strings.cargoTitle) },
                    placeholder = { Text("e.g. Cement bags & Steel bars") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = true,
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_cargo_input"),
                )

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.cargoWeight, style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_weight_input"),
                )

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = receiverName,
                    onValueChange = { receiverName = it; errorMsg = null },
                    label = { Text(strings.receiverName) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = true,
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_receiver_name_input"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = receiverPhone,
                    onValueChange = { receiverPhone = it.filter(Char::isDigit).take(10); errorMsg = null },
                    label = { Text(strings.receiverPhone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_receiver_phone_input"),
                )

                Spacer(Modifier.height(12.dp))
                ExposedDropdownMenuBox(
                    expanded = driverMenuOpen,
                    onExpandedChange = { driverMenuOpen = !driverMenuOpen },
                ) {
                    OutlinedTextField(
                        value = selectedDriver?.let { "${it.name} • ${it.vehiclePlate}" } ?: "No drivers available",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.assignDriverLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = driverMenuOpen) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("dispatch_driver_dropdown"),
                    )
                    ExposedDropdownMenu(
                        expanded = driverMenuOpen,
                        onDismissRequest = { driverMenuOpen = false },
                    ) {
                        activeDrivers.forEach { drv ->
                            DropdownMenuItem(
                                text = { Text("${drv.name} (${drv.vehiclePlate}) — ${drv.status}") },
                                onClick = {
                                    selectedDriver = drv
                                    driverMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        autoCorrectEnabled = true,
                    ),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_notes_input"),
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorMsg!!, style = MaterialTheme.typography.bodyMedium, color = colors.destructive)
                }

                Spacer(Modifier.height(18.dp))
                VahanButton(
                    text = strings.btnAssignNow,
                    icon = Icons.Filled.LocalShipping,
                    tag = "dispatch_submit_button",
                    onClick = {
                        val driver = selectedDriver
                        val parsedWeight = weight.toDoubleOrNull() ?: 0.0
                        val parsedAllowance = 0
                        if (cargo.isBlank() || receiverName.isBlank() || receiverPhone.length < 10 || driver == null || parsedWeight <= 0) {
                            errorMsg = strings.requiredFieldsError
                        } else {
                            onDispatch(
                                origin,
                                dest,
                                cargo,
                                parsedWeight,
                                receiverName,
                                receiverPhone,
                                driver.id,
                                notes,
                                parsedAllowance,
                            )
                            cargo = ""
                            receiverName = ""
                            receiverPhone = ""
                            notes = ""
                            errorMsg = null
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun AdminDriversScreen(
    drivers: List<UserEntity>,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit = {},
    onToggleBlock: (String, Boolean) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    val roster = remember(drivers) { drivers.filter { it.role == "driver" } }
    val pendingDrivers = remember(roster) { roster.filter { it.status == "pending" } }
    val activeDrivers = remember(roster) { roster.filter { it.status != "pending" } }

    var selectedDriverModal by remember { mutableStateOf<UserEntity?>(null) }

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
            // 1. PENDING DRIVERS SECTION
            if (pendingDrivers.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Pending Applications (${pendingDrivers.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD97706),
                        )
                        VahanStatusChip(status = "pending", label = "Action Required")
                    }
                }

                items(pendingDrivers, key = { "pending_${it.id}" }) { driver ->
                    VahanGroupedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFD97706).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .testTag("admin_pending_driver_item_${driver.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD97706).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = driver.name.firstOrNull()?.uppercase() ?: "D",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color(0xFFD97706),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = driver.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.text,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "+91 ${driver.phone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            VahanStatusChip(status = "pending", label = strings.statusPending)
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.vehicleNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = driver.vehiclePlate.ifBlank { strings.notAssigned },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.drivingLicenseNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = driver.licenseNumber.ifBlank { strings.submittedForVerification },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                VahanButton(
                                    text = "Approve",
                                    icon = Icons.Filled.CheckCircle,
                                    style = VahanButtonStyle.PRIMARY,
                                    onClick = { onApprove(driver.id) },
                                    tag = "approve_driver_btn_${driver.id}",
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                VahanButton(
                                    text = "Reject",
                                    icon = Icons.Filled.Block,
                                    style = VahanButtonStyle.SECONDARY,
                                    onClick = { onReject(driver.id) },
                                    tag = "reject_driver_btn_${driver.id}",
                                )
                            }
                        }
                    }
                }
            }

            // 2. ACTIVE & APPROVED ROSTER SECTION
            item {
                Text(
                    text = strings.driversRosterTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            }

            if (activeDrivers.isEmpty() && pendingDrivers.isEmpty()) {
                item {
                    VahanEmptyStateView(
                        icon = Icons.Filled.Group,
                        title = "No Drivers Registered Yet",
                        description = "When new drivers register on the mobile app, their applications will appear here for admin approval.",
                    )
                }
            } else {
                items(activeDrivers, key = { "active_${it.id}" }) { driver ->
                    val statusLabel = when (driver.status) {
                        "available" -> strings.statusAvailable
                        "on_trip" -> strings.statusOnTrip
                        "pending" -> strings.statusPending
                        "blocked" -> strings.statusBlocked
                        else -> strings.statusOffline
                    }

                    VahanGroupedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedDriverModal = driver }
                            .testTag("admin_driver_item_${driver.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(colors.brandLight),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = driver.name.firstOrNull()?.uppercase() ?: "D",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.brand,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = driver.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.text,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "+91 ${driver.phone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            VahanStatusChip(status = driver.status, label = statusLabel)
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.5f), thickness = 0.5.dp)
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.vehicleNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = driver.vehiclePlate.ifBlank { strings.notAssigned },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.completedTrips,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${driver.totalTripsCompleted} ${strings.tripsCountSuffix}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.brand,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedDriverModal != null) {
        val driver = selectedDriverModal!!
        val statusLabel = when (driver.status) {
            "available" -> strings.statusAvailable
            "on_trip" -> strings.statusOnTrip
            "pending" -> strings.statusPending
            "blocked" -> strings.statusBlocked
            else -> strings.statusOffline
        }
        AlertDialog(
            onDismissRequest = { selectedDriverModal = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        driver.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    VahanStatusChip(status = driver.status, label = statusLabel)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.phoneLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text("+91 ${driver.phone}", style = MaterialTheme.typography.bodySmall, color = colors.text, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = colors.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.vehiclePlateLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text(driver.vehiclePlate.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall, color = colors.text, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = colors.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.licenseLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text(driver.licenseNumber.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall, color = colors.text, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = colors.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Completed Trips", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text("${driver.totalTripsCompleted}", style = MaterialTheme.typography.bodySmall, color = colors.text, fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(10.dp))

                    if (driver.status == "pending") {
                        VahanButton(
                            text = strings.btnApproveDriver,
                            icon = Icons.Filled.CheckCircle,
                            onClick = {
                                onApprove(driver.id)
                                selectedDriverModal = null
                            },
                            tag = "approve_driver_${driver.id}",
                        )
                    } else if (driver.status == "blocked") {
                        VahanButton(
                            text = strings.btnUnblockDriver,
                            style = VahanButtonStyle.SECONDARY,
                            onClick = {
                                onToggleBlock(driver.id, false)
                                selectedDriverModal = null
                            },
                            tag = "unblock_driver_${driver.id}",
                        )
                    } else {
                        VahanButton(
                            text = strings.btnBlockDriver,
                            style = VahanButtonStyle.DESTRUCTIVE,
                            icon = Icons.Filled.Block,
                            onClick = {
                                onToggleBlock(driver.id, true)
                                selectedDriverModal = null
                            },
                            tag = "block_driver_${driver.id}",
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedDriverModal = null }) {
                    Text(strings.btnCancel, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
fun AdminProfileScreen(
    admin: UserEntity,
    onSave: (name: String, company: String, hub: String, phone: String) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var name by remember(admin.id) { mutableStateOf(admin.name) }
    var company by remember(admin.id) { mutableStateOf(admin.company) }
    var hub by remember(admin.id) { mutableStateOf(admin.hub) }
    var phone by remember(admin.id) { mutableStateOf(admin.phone) }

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
            VahanGroupedCard(title = strings.adminProfileTitle) {
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text(strings.companyNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_profile_company"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.adminNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_profile_name"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = hub,
                    onValueChange = { hub = it },
                    label = { Text(strings.hubLocationLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_profile_hub"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(10) },
                    label = { Text(strings.adminPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_profile_phone"),
                )
                Spacer(Modifier.height(16.dp))
                VahanButton(
                    text = strings.btnSaveProfile,
                    icon = Icons.Filled.Save,
                    tag = "admin_profile_save_button",
                    onClick = {
                        if (name.isNotBlank() && company.isNotBlank()) {
                            onSave(name, company, hub, phone)
                        }
                    },
                )
            }
        }
    }
}