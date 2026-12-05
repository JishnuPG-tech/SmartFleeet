package com.example.ui.screens
import com.example.BuildConfig
import androidx.compose.ui.graphics.Color

import com.example.ota.OtaUpdateManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.material.icons.filled.SystemUpdate


import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.SystemUpdate

import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.UserEntity
import com.example.data.remote.SyncBackendMode
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.VahanButton
import com.example.ui.components.VahanButtonStyle
import com.example.ui.theme.LocalVahanColors
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    user: UserEntity? = null,
    preferences: AppPreferences,
    backendMode: SyncBackendMode,
    isSyncing: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLargeTextChange: (Boolean) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    onUpdateDriverProfile: ((name: String, plate: String, license: String) -> Unit)? = null,
    onUpdateAdminProfile: ((name: String, company: String, hub: String, phone: String) -> Unit)? = null,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var showUpToDatePill by remember { mutableStateOf(false) }

    // Dialog States
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showVehicleCompanyDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }

    // Form states for profile/vehicle edits
    var editName by remember(user?.name) { mutableStateOf(user?.name ?: "") }
    var editVehiclePlate by remember(user?.vehiclePlate) { mutableStateOf(user?.vehiclePlate ?: "") }
    var editCompany by remember(user?.company) { mutableStateOf(user?.company ?: "") }
    var editPhone by remember(user?.phone) { mutableStateOf(user?.phone ?: "") }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.bg,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("settings_back_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = colors.text,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = strings.tabSettings,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        ),
                        color = colors.text,
                    )
                }
            }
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
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Section: ACCOUNT
                SettingsSection(title = strings.sectionAccount) {
                    SettingsRow(
                        icon = Icons.Filled.Person,
                        label = strings.rowProfile,
                        trailingText = user?.name ?: "User",
                        showChevron = true,
                        onClick = {
                            editName = user?.name ?: ""
                            showProfileDialog = true
                        },
                    )
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    if (user?.role == "driver") {
                        SettingsRow(
                            icon = Icons.Filled.LocalShipping,
                            label = strings.rowVehicle,
                            trailingText = user.vehiclePlate.ifBlank { "KL 07 AB 1234" },
                            showChevron = true,
                            onClick = {
                                editVehiclePlate = user.vehiclePlate.ifBlank { "KL 07 AB 1234" }
                                showVehicleCompanyDialog = true
                            },
                        )
                    } else {
                        SettingsRow(
                            icon = Icons.Filled.Business,
                            label = strings.rowCompany,
                            trailingText = user?.company?.ifBlank { "SmartFleet Global" } ?: "SmartFleet Global",
                            showChevron = true,
                            onClick = {
                                editCompany = user?.company?.ifBlank { "SmartFleet Global" } ?: "SmartFleet Global"
                                showVehicleCompanyDialog = true
                            },
                        )
                    }
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    SettingsRow(
                        icon = Icons.Filled.Phone,
                        label = strings.rowPhone,
                        trailingText = user?.phone?.let { "+91 $it" } ?: "+91 9446000001",
                        showChevron = true,
                        onClick = {
                            editPhone = user?.phone ?: "9847012345"
                            showPhoneDialog = true
                        },
                    )
                }

                // Section: PREFERENCES
                SettingsSection(title = strings.sectionPreferences) {
                    SettingsRow(
                        icon = Icons.Filled.Language,
                        label = strings.langToggle,
                        trailingText = when (preferences.language) {
                            AppLanguage.EN -> "English"
                            AppLanguage.ML -> "മലയാളം"
                        },
                        showChevron = true,
                        onClick = { showLanguageDialog = true },
                    )
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    SettingsRow(
                        icon = Icons.Filled.DarkMode,
                        label = strings.appearance,
                        trailingText = when (preferences.themeMode) {
                            ThemeMode.LIGHT -> strings.themeLight
                            ThemeMode.DARK -> strings.themeDark
                            ThemeMode.SYSTEM -> strings.themeSystem
                        },
                        showChevron = true,
                        onClick = { showAppearanceDialog = true },
                    )

                }

                // Section: SUPPORT
                SettingsSection(title = strings.sectionSupport) {
                    SettingsRow(
                        icon = Icons.Filled.SystemUpdate,
                        label = strings.checkForUpdates,
                        trailingText = if (isCheckingUpdates) strings.checkingForUpdates else "",
                        showChevron = true,
                        onClick = {
                            if (!isCheckingUpdates) {
                                isCheckingUpdates = true
                                scope.launch {
                                    val update = OtaUpdateManager.checkForUpdates(context, isManual = true)
                                    isCheckingUpdates = false
                                    if (update == null) {
                                        showUpToDatePill = true
                                        scope.launch {
                                            kotlinx.coroutines.delay(2600)
                                            showUpToDatePill = false
                                        }
                                    }
                                }
                            }
                        },
                    )
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    SettingsRow(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        label = strings.rowHelpCenter,
                        showChevron = true,
                        onClick = { showHelpDialog = true },
                    )
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    SettingsRow(
                        icon = Icons.Filled.Security,
                        label = strings.rowPrivacyPolicy,
                        showChevron = true,
                        onClick = { showPrivacyDialog = true },
                    )
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    SettingsRow(
                        icon = Icons.Filled.Info,
                        label = strings.versionLabel,
                        trailingText = "v${BuildConfig.VERSION_NAME}",
                        showChevron = true,
                        onClick = { showVersionDialog = true },
                    )
                }

                // Section: LOG OUT
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSignOutDialog = true }
                        .testTag("settings_sign_out_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.destructiveSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = colors.destructive,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = strings.btnSignOut,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                ),
                                color = colors.destructive,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // 1. Language Dialog (THEME-MATCHED)
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    strings.langToggle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        AppLanguage.EN to "English",
                        AppLanguage.ML to "മലയാളം",
                    ).forEach { (lang, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onLanguageChange(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (preferences.language == lang) FontWeight.Bold else FontWeight.Normal,
                                color = if (preferences.language == lang) colors.brand else colors.text,
                            )
                            RadioButton(
                                selected = preferences.language == lang,
                                onClick = {
                                    onLanguageChange(lang)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.brand,
                                    unselectedColor = colors.textSecondary,
                                ),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(strings.btnCancel, fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
        )
    }

    // 2. Appearance Dialog (THEME-MATCHED)
    if (showAppearanceDialog) {
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    strings.appearance,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        ThemeMode.LIGHT to strings.themeLight,
                        ThemeMode.DARK to strings.themeDark,
                        ThemeMode.SYSTEM to strings.themeSystem,
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onThemeChange(mode)
                                    showAppearanceDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (preferences.themeMode == mode) FontWeight.Bold else FontWeight.Normal,
                                color = if (preferences.themeMode == mode) colors.brand else colors.text,
                            )
                            RadioButton(
                                selected = preferences.themeMode == mode,
                                onClick = {
                                    onThemeChange(mode)
                                    showAppearanceDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.brand,
                                    unselectedColor = colors.textSecondary,
                                ),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAppearanceDialog = false }) {
                    Text(strings.btnCancel, fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
        )
    }

    // 3. Edit Profile Dialog (THEME-MATCHED & FUNCTIONAL)
    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    "Profile Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Full Name", style = MaterialTheme.typography.bodySmall) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            autoCorrectEnabled = true,
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Role: ${user?.role?.uppercase() ?: "DRIVER"} · ID: ${user?.id?.take(8) ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showProfileDialog = false
                        if (user?.role == "driver") {
                            onUpdateDriverProfile?.invoke(editName, user.vehiclePlate, user.licenseNumber)
                        } else if (user != null) {
                            onUpdateAdminProfile?.invoke(editName, user.company, user.hub, user.phone)
                        }
                    },
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(strings.btnCancel, color = colors.textSecondary)
                }
            },
        )
    }

    // 4. Vehicle / Company Dialog (THEME-MATCHED & FUNCTIONAL)
    if (showVehicleCompanyDialog) {
        val isDriver = user?.role == "driver"
        AlertDialog(
            onDismissRequest = { showVehicleCompanyDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    if (isDriver) "Vehicle Info" else "Company Info",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isDriver) {
                        OutlinedTextField(
                            value = editVehiclePlate,
                            onValueChange = { editVehiclePlate = it.uppercase() },
                            label = { Text("Vehicle Plate", style = MaterialTheme.typography.bodySmall) },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                autoCorrectEnabled = false,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(
                            value = editCompany,
                            onValueChange = { editCompany = it },
                            label = { Text("Company Name", style = MaterialTheme.typography.bodySmall) },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                autoCorrectEnabled = true,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showVehicleCompanyDialog = false
                        if (isDriver && user != null) {
                            onUpdateDriverProfile?.invoke(user.name, editVehiclePlate, user.licenseNumber)
                        } else if (user != null) {
                            onUpdateAdminProfile?.invoke(user.name, editCompany, user.hub, user.phone)
                        }
                    },
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVehicleCompanyDialog = false }) {
                    Text(strings.btnCancel, color = colors.textSecondary)
                }
            },
        )
    }

    // 5. Phone Edit Dialog (THEME-MATCHED & FUNCTIONAL)
    if (showPhoneDialog) {
        AlertDialog(
            onDismissRequest = { showPhoneDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    "Contact Phone",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it.filter(Char::isDigit).take(10) },
                        label = { Text("Phone Number", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhoneDialog = false
                        if (user?.role == "driver" && user != null) {
                            onUpdateDriverProfile?.invoke(user.name, user.vehiclePlate, user.licenseNumber)
                        } else if (user != null) {
                            onUpdateAdminProfile?.invoke(user.name, user.company, user.hub, editPhone)
                        }
                    },
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhoneDialog = false }) {
                    Text(strings.btnCancel, color = colors.textSecondary)
                }
            },
        )
    }

    // 6. Help Center Dialog (THEME-MATCHED & FUNCTIONAL)
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    "Fleet Help Center",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "24/7 Kochi Hub Dispatch Line:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        "+91 484 2668000",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.brand,
                    )
                    HorizontalDivider(color = colors.divider)
                    Text(
                        "NH-66 Highway Police & Ambulance:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        "1033 (Toll Free)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.brand,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:04842668000"))
                        runCatching { context.startActivity(intent) }
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.brand)
                        Spacer(Modifier.width(4.dp))
                        Text("Call Dispatch", fontWeight = FontWeight.Bold, color = colors.brand)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            },
        )
    }

    // 7. Privacy Policy Dialog (THEME-MATCHED)
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    "Privacy & Data Policy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• GPS Telemetry: Location is captured only during active highway corridor trips to verify arrival.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                    )
                    Text(
                        "• Proof of Delivery: Photos and signatures are encrypted and retained for 90 days for audit records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                    )
                    Text(
                        "• Security: All communications use SSL encryption with zero commercial ad trackers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Understood", fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
        )
    }

    // 8. Version Dialog (ENTERPRISE PROJECT SPECS)
    if (showVersionDialog) {
        AlertDialog(
            onDismissRequest = { showVersionDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    "SmartFleet Enterprise Fleet Manager",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.brand)
                    Text("Architecture: 64-bit ARM (ARM64-v8a)", style = MaterialTheme.typography.bodySmall, color = colors.text)
                    Text("Network: Kerala Freight Corridor & National Hubs", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Target OS: Android 8.0 - 15 (API 26-35)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Security: Authenticated & End-to-End Encrypted", style = MaterialTheme.typography.bodySmall, color = colors.brand)
                }
            },
            confirmButton = {
                TextButton(onClick = { showVersionDialog = false }) {
                    Text("OK", fontWeight = FontWeight.Bold, color = colors.brand)
                }
            },
        )
    }


    // Up To Date Pill (No icons, clean emerald theme)
    androidx.compose.animation.AnimatedVisibility(
        visible = showUpToDatePill,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically(initialOffsetY = { it / 2 }),
        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically(targetOffsetY = { it / 2 }),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = 36.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.brand.copy(alpha = 0.45f)),
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            ) {
                Text(
                    text = strings.appUpToDate,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    ),
                    color = colors.text,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                )
            }
        }
    }

    // 9. Sign Out Dialog (THEME-MATCHED)
    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    strings.btnSignOut,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Text(
                    strings.confirmSignOutDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) {
                    Text(
                        strings.btnSignOut,
                        color = colors.destructive,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(
                        strings.btnCancel,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalVahanColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
            ),
            color = colors.textTertiary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalVahanColors.current
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = true),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.brandLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = colors.brand,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                ),
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            
            horizontalArrangement = Arrangement.End,
        ) {
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showChevron) Spacer(Modifier.width(4.dp))
            }
            if (showChevron) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    val colors = LocalVahanColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.brandLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = colors.brand,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                ),
                color = colors.text,
                maxLines = 1,
                softWrap = false,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surface,
                checkedTrackColor = colors.brand,
                uncheckedThumbColor = colors.surface,
                uncheckedTrackColor = colors.divider,
            ),
        )
    }
}