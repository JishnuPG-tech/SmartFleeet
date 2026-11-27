package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_cargo_input"),
                )

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(strings.cargoWeight) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("dispatch_weight_input"),
                    )
                    OutlinedTextField(
                        value = allowance,
                        onValueChange = { allowance = it.filter(Char::isDigit).take(5) },
                        label = { Text(strings.allowanceLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("dispatch_allowance_input"),
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = receiverName,
                    onValueChange = { receiverName = it; errorMsg = null },
                    label = { Text(strings.receiverName) },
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
                        val parsedAllowance = allowance.toIntOrNull() ?: 1500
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
    onToggleBlock: (String, Boolean) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    val roster = remember(drivers) { drivers.filter { it.role == "driver" } }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "${strings.driversRosterTitle} (${roster.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.text,
                )
            }
            items(roster, key = { it.id }) { driver ->
                val statusLabel = when (driver.status) {
                    "available" -> strings.statusAvailable
                    "on_trip" -> strings.statusOnTrip
                    "pending" -> strings.statusPending
                    "blocked" -> strings.statusBlocked
                    else -> strings.statusOffline
                }
                VahanGroupedCard(
                    title = driver.name,
                    trailing = { VahanStatusChip(status = driver.status, label = statusLabel) },
                ) {
                    Text(
                        text = "${driver.vehiclePlate} • +91 ${driver.phone}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "License: ${driver.licenseNumber.ifBlank { "Pending verification" }} • ${driver.totalTripsCompleted} trips",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (driver.status == "pending") {
                            VahanButton(
                                text = strings.btnApproveDriver,
                                icon = Icons.Filled.CheckCircle,
                                onClick = { onApprove(driver.id) },
                                modifier = Modifier.weight(1f),
                                tag = "approve_driver_${driver.id}",
                            )
                        } else if (driver.status == "blocked") {
                            VahanButton(
                                text = strings.btnUnblockDriver,
                                style = VahanButtonStyle.SECONDARY,
                                onClick = { onToggleBlock(driver.id, false) },
                                modifier = Modifier.weight(1f),
                                tag = "unblock_driver_${driver.id}",
                            )
                        } else {
                            VahanButton(
                                text = strings.btnBlockDriver,
                                style = VahanButtonStyle.OUTLINE,
                                icon = Icons.Filled.Block,
                                onClick = { onToggleBlock(driver.id, true) },
                                modifier = Modifier.weight(1f),
                                tag = "block_driver_${driver.id}",
                            )
                        }
                    }
                }
            }
        }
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
