package com.example.ui

import com.example.ota.OtaUpdateManager
import com.example.ota.OtaUpdateDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.ui.screens.AdminDispatchScreen
import com.example.ui.screens.AdminDriversScreen
import com.example.ui.screens.AdminProfileScreen
import com.example.ui.screens.AdminShipmentDetailScreen
import com.example.ui.screens.AdminShipmentsScreen
import com.example.ui.screens.DriverProfileScreen
import com.example.ui.screens.DriverTripsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PodWizardScreen
import com.example.ui.screens.RegisterDriverScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WaitingApprovalScreen
import com.example.ui.theme.LocalVahanColors
import com.example.ui.theme.SmartFleetTheme
import kotlinx.coroutines.delay

private data class NavTabItem(
    val label: String,
    val icon: ImageVector,
    val tag: String,
)

@Composable
fun SmartFleetApp(
    viewModel: SmartFleetViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    SmartFleetTheme(
        themeMode = state.preferences.themeMode,
        largeText = state.preferences.largeText,
        language = state.preferences.language,
    ) {
        val colors = LocalVahanColors.current
        val strings = LocalAppStrings.current

        var showSplash by remember { mutableStateOf(true) }
        var showRegister by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }
        var activePodShipmentId by remember { mutableStateOf<String?>(null) }
        var selectedAdminShipmentId by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) {
            delay(1200L)
            showSplash = false
        }

        if (showSplash || !state.isInitialized) {
            SplashScreen(onFinished = { showSplash = false })
            return@SmartFleetTheme
        }

        
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        val otaUpdate by OtaUpdateManager.updateInfo.collectAsStateWithLifecycle()
        val otaProgress by OtaUpdateManager.downloadProgress.collectAsStateWithLifecycle()
        val otaFile by OtaUpdateManager.downloadedFile.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            delay(2000L)
            OtaUpdateManager.checkForUpdates(context)
        }

        val currentUser = state.currentUser
        val activeUserName = when {
            currentUser != null && currentUser.name.isNotBlank() -> currentUser.name.trim()
            state.preferences.loggedInUserId != null -> {
                state.users.firstOrNull { it.id == state.preferences.loggedInUserId }?.name?.trim() ?: ""
            }
            else -> ""
        }

        otaUpdate?.let { update ->
            OtaUpdateDialog(
                updateInfo = update,
                downloadProgress = otaProgress,
                downloadedFile = otaFile,
                userName = activeUserName,
                onDownloadAndInstall = {
                    coroutineScope.launch {
                        OtaUpdateManager.downloadUpdate(
                            context = context,
                            info = update,
                            onSuccess = { file -> OtaUpdateManager.promptInstall(context, file) },
                            onError = { err -> viewModel.emitMessage(err) },
                        )
                    }
                },
                onInstallNow = { file -> OtaUpdateManager.promptInstall(context, file) },
                onDismiss = { OtaUpdateManager.dismissUpdate() },
            )
        }

        LaunchedEffect(currentUser?.id, currentUser?.role, currentUser?.status) {
            if (currentUser != null && (currentUser.role == "admin" || currentUser.status == "pending")) {
                while (true) {
                    if (currentUser.status == "pending") {
                        viewModel.checkApprovalStatus { status ->
                            if (status == "available" || status == "active") {
                                viewModel.emitMessage("Account Approved! Welcome to SmartFleet.")
                            }
                        }
                    } else if (currentUser.role == "admin") {
                        viewModel.syncRemoteDrivers()
                    }
                    kotlinx.coroutines.delay(3000)
                }
            }
        }

        when {
            !state.preferences.hasCompletedOnboarding && currentUser == null -> {
                OnboardingScreen(
                    language = state.preferences.language,
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onGetStarted = { viewModel.completeOnboarding() },
                )
            }

            currentUser == null && showRegister -> {
                RegisterDriverScreen(
                    onRegister = { name, phone, plate, license, password, onError ->
                        viewModel.registerDriver(
                            name = name,
                            phone = phone,
                            vehiclePlate = plate,
                            licenseNumber = license,
                            password = password,
                            onError = onError,
                        ) {
                            showRegister = false
                        }
                    },
                    onCheckAvailability = { phone, plate, license ->
                        viewModel.checkFieldAvailability(phone, plate, license)
                    },
                    onBackToLogin = { showRegister = false },
                )
            }

            currentUser == null -> {
                LoginScreen(
                    language = state.preferences.language,
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onLogin = { identifier, password, onError ->
                        viewModel.login(identifier, password) { user ->
                            if (user == null) {
                                onError(strings.loginFailedError)
                            }
                        }
                    },
                    onGoToRegister = { showRegister = true },
                )
            }

            currentUser.status == "pending" -> {
                WaitingApprovalScreen(
                    user = currentUser,
                    onCheckStatus = {
                        viewModel.checkApprovalStatus { status ->
                            if (status == "available" || status == "active" || status == "approved") {
                                viewModel.emitMessage("Account Approved! Welcome to SmartFleet.")
                            } else {
                                viewModel.emitMessage("Still awaiting approval from Fleet Manager.")
                            }
                        }
                    },
                    onSignOut = { viewModel.logout() },
                )
            }

            showSettings -> {
                SettingsScreen(
                    user = currentUser,
                    preferences = state.preferences,
                    backendMode = state.backendMode,
                    isSyncing = state.isSyncing,
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onThemeChange = { viewModel.setThemeMode(it) },
                    onLargeTextChange = { viewModel.setLargeText(it) },
                    onOfflineModeChange = { viewModel.setOfflineMode(it) },
                    onSyncNow = { viewModel.syncNow() },
                    onSignOut = {
                        showSettings = false
                        activePodShipmentId = null
                        selectedAdminShipmentId = null
                        viewModel.logout()
                    },
                    onBack = { showSettings = false },
                    onUpdateDriverProfile = { n, p, l -> viewModel.updateDriverProfile(n, p, l) },
                    onUpdateAdminProfile = { n, c, h, p -> viewModel.updateAdminProfile(n, c, h, p) },
                )
            }

            activePodShipmentId != null -> {
                val shipment = state.shipments.firstOrNull { it.id == activePodShipmentId }
                if (shipment == null) {
                    activePodShipmentId = null
                } else {
                    PodWizardScreen(
                        shipment = shipment,
                        onRequestOtp = { id, cb -> viewModel.requestPodOtp(id, cb) },
                        onSubmitPod = { id, otp, photoPath, svg, result ->
                            viewModel.submitPod(id, otp, photoPath, svg) { success, message ->
                                if (success) viewModel.emitMessage(strings.deliverySuccess)
                                result(success, message)
                            }
                        },
                        onBack = { activePodShipmentId = null },
                    )
                }
            }

            selectedAdminShipmentId != null && currentUser.role == "admin" -> {
                val shipment = state.shipments.firstOrNull { it.id == selectedAdminShipmentId }
                if (shipment == null) {
                    selectedAdminShipmentId = null
                } else {
                    AdminShipmentDetailScreen(
                        shipment = shipment,
                        events = state.eventsByShipment[shipment.id].orEmpty(),
                        podRecord = state.podByShipment[shipment.id],
                        availableDrivers = state.users.filter { it.role == "driver" && it.status != "pending" && it.status != "blocked" },
                        onReassign = { id, drvId -> viewModel.reassignShipment(id, drvId) },
                        onOverrideOtp = { id, reason -> viewModel.adminOverrideOtp(id, reason) },
                        onCancelShipment = { id, reason -> viewModel.cancelShipment(id, reason) },
                        onBack = { selectedAdminShipmentId = null },
                    )
                }
            }

            currentUser.role == "admin" -> {
                AdminShell(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    onOpenSettings = { showSettings = true },
                    onSelectShipment = { selectedAdminShipmentId = it },
                    onResolveAlert = { viewModel.resolveAlert(it) },
                    onDispatch = { origin, dest, cargo, weight, rName, rPhone, drvId, notes, allowance ->
                        viewModel.dispatchNewLoad(
                            origin, dest, cargo, weight, rName, rPhone, drvId, notes, allowance,
                        ) { created ->
                            viewModel.emitMessage("${strings.dispatchSuccess} (${created.code})")
                        }
                    },
                    onApproveDriver = { viewModel.approveDriver(it) },
                    onRejectDriver = { viewModel.rejectDriver(it) },
                    onToggleBlockDriver = { id, blocked -> viewModel.setDriverBlocked(id, blocked) },
                    onSaveAdminProfile = { n, c, h, p -> viewModel.updateAdminProfile(n, c, h, p) },
                )
            }

            else -> {
                DriverShell(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    onOpenSettings = { showSettings = true },
                    onAccept = { viewModel.acceptShipment(it) },
                    onDecline = { id, reason -> viewModel.declineShipment(id, reason) },
                    onMarkLoading = { viewModel.markLoading(it) },
                    onStartTrip = { viewModel.startTrip(it) },
                    onMarkArriving = { viewModel.markArriving(it) },
                    onStartGps = { viewModel.startGpsTracking(it) },
                    onOpenPod = { activePodShipmentId = it },
                    onTriggerSos = { viewModel.triggerSos(it) },
                    onSaveProfile = { n, plate, lic -> viewModel.updateDriverProfile(n, plate, lic) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DriverShell(
    state: SmartFleetUiState,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String, String) -> Unit,
    onMarkLoading: (String) -> Unit,
    onStartTrip: (String) -> Unit,
    onMarkArriving: (String) -> Unit,
    onStartGps: (String) -> Unit,
    onOpenPod: (String) -> Unit,
    onTriggerSos: (com.example.data.local.ShipmentEntity?) -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
        val driver = state.currentUser ?: return
    var selectedTab by remember { mutableIntStateOf(0) }

    // Auto-activate GPS tracking for active assignments
    LaunchedEffect(state.currentUser?.id, state.shipments) {
        val active = state.shipments.firstOrNull {
            it.driverId == driver.id && it.status in listOf("assigned", "accepted", "loading", "transit", "arriving")
        }
        if (active != null) {
            onStartGps(active.id)
        }
    }

    val pendingDriverCount = state.users.count { it.role == "driver" && it.status == "pending" }
    var driversTabSeenCount by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(selectedTab, pendingDriverCount) {
        if (selectedTab == 2) {
            driversTabSeenCount = pendingDriverCount
        } else if (pendingDriverCount < driversTabSeenCount) {
            driversTabSeenCount = pendingDriverCount
        }
    }
    val showDriversBadge = pendingDriverCount > driversTabSeenCount && selectedTab != 2

    val tabs = listOf(
        NavTabItem(strings.tabTrip, Icons.Filled.LocalShipping, "nav_driver_trip"),
        NavTabItem(strings.tabProfile, Icons.Filled.Person, "nav_driver_profile"),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = colors.bg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                            ),
                            color = colors.text,
                        )
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(36.dp).testTag("open_settings_button"),
                        ) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = colors.text,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = colors.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 2 && showDriversBadge) {
                                        androidx.compose.material3.BadgedBox(
                                            badge = { androidx.compose.material3.Badge(containerColor = colors.destructive) }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag(tab.tag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.brand,
                                    selectedTextColor = colors.brand,
                                    indicatorColor = colors.brandLight,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = colors.surface) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 2 && showDriversBadge) {
                                        androidx.compose.material3.BadgedBox(
                                            badge = { androidx.compose.material3.Badge(containerColor = colors.destructive) }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> DriverTripsScreen(
                            driver = driver,
                            shipments = state.shipments,
                            eventsByShipment = state.eventsByShipment,
                            liveGps = state.liveGps,
                            isTrackingGps = state.isTrackingGps,
                            onAccept = onAccept,
                            onDecline = onDecline,
                            onMarkLoading = onMarkLoading,
                            onStartTrip = onStartTrip,
                            onMarkArriving = onMarkArriving,
                            onStartGps = onStartGps,
                            onOpenPod = onOpenPod,
                            onTriggerSos = onTriggerSos,
                        )
                        else -> DriverProfileScreen(driver = driver, onSave = onSaveProfile)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminShell(
    state: SmartFleetUiState,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit,
    onSelectShipment: (String) -> Unit,
    onResolveAlert: (String) -> Unit,
    onDispatch: (
        com.example.data.local.KeralaHub,
        com.example.data.local.KeralaHub,
        String,
        Double,
        String,
        String,
        String,
        String,
        Int,
    ) -> Unit,
    onApproveDriver: (String) -> Unit,
    onRejectDriver: (String) -> Unit,
    onToggleBlockDriver: (String, Boolean) -> Unit,
    onSaveAdminProfile: (String, String, String, String) -> Unit,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    val admin = state.currentUser ?: return
    var selectedTab by remember { mutableIntStateOf(0) }

    val pendingDriverCount = state.users.count { it.role == "driver" && it.status == "pending" }
    var driversTabSeenCount by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(selectedTab, pendingDriverCount) {
        if (selectedTab == 2) {
            driversTabSeenCount = pendingDriverCount
        } else if (pendingDriverCount < driversTabSeenCount) {
            driversTabSeenCount = pendingDriverCount
        }
    }
    val showDriversBadge = pendingDriverCount > driversTabSeenCount && selectedTab != 2

    val tabs = listOf(
        NavTabItem(strings.tabShipments, Icons.Filled.Layers, "nav_admin_shipments"),
        NavTabItem(strings.tabDispatch, Icons.Filled.AddCircle, "nav_admin_dispatch"),
        NavTabItem(strings.tabDrivers, Icons.Filled.Group, "nav_admin_drivers"),
        NavTabItem(strings.tabProfile, Icons.Filled.LocalShipping, "nav_admin_profile"),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = colors.bg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                            ),
                            color = colors.text,
                        )
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(36.dp).testTag("open_settings_button"),
                        ) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = colors.text,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = colors.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 2 && showDriversBadge) {
                                        androidx.compose.material3.BadgedBox(
                                            badge = { androidx.compose.material3.Badge(containerColor = colors.destructive) }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag(tab.tag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.brand,
                                    selectedTextColor = colors.brand,
                                    indicatorColor = colors.brandLight,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = colors.surface) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 2 && showDriversBadge) {
                                        androidx.compose.material3.BadgedBox(
                                            badge = { androidx.compose.material3.Badge(containerColor = colors.destructive) }
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> AdminShipmentsScreen(
                            shipments = state.shipments,
                            alerts = state.alerts,
                            onSelectShipment = onSelectShipment,
                            onResolveAlert = onResolveAlert,
                        )
                        1 -> AdminDispatchScreen(
                            drivers = state.users,
                            onDispatch = { o, d, cargo, wt, rName, rPhone, drvId, notes, allow ->
                                onDispatch(o, d, cargo, wt, rName, rPhone, drvId, notes, allow)
                                selectedTab = 0
                            },
                        )
                        2 -> AdminDriversScreen(
                            drivers = state.users,
                            onApprove = onApproveDriver,
                            onReject = onRejectDriver,
                            onToggleBlock = onToggleBlockDriver,
                        )
                        else -> AdminProfileScreen(
                            admin = admin,
                            onSave = onSaveAdminProfile,
                        )
                    }
                }
            }
        }
    }
}
