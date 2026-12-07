package com.example.ui

import com.example.notifications.SmartFleetNotificationManager

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlertEntity
import com.example.data.local.AppPreferences
import com.example.data.local.KeralaHub
import com.example.data.local.PodRecordEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.ShipmentEntity
import com.example.data.local.ShipmentEventEntity
import com.example.data.local.SmartFleetDatabase
import com.example.data.local.UserEntity
import com.example.data.remote.SyncBackendMode
import com.example.data.repository.SmartFleetRepository
import com.example.hardware.GpsReading
import com.example.hardware.GpsTrackingForegroundService
import com.example.hardware.LocationTracker
import com.example.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

data class SmartFleetUiState(
    val isInitialized: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val currentUser: UserEntity? = null,
    val users: List<UserEntity> = emptyList(),
    val shipments: List<ShipmentEntity> = emptyList(),
    val eventsByShipment: Map<String, List<ShipmentEventEntity>> = emptyMap(),
    val podByShipment: Map<String, PodRecordEntity> = emptyMap(),
    val alerts: List<AlertEntity> = emptyList(),
    val liveGps: GpsReading? = null,
    val isTrackingGps: Boolean = false,
    val backendMode: SyncBackendMode = SyncBackendMode.OFFLINE_LOCAL,
    val isSyncing: Boolean = false,
)

class SmartFleetViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SmartFleetDatabase.getInstance(application)
    private val prefsRepository = PreferencesRepository(application)
    private val repository = SmartFleetRepository(db.dao(), prefsRepository::getAuthToken)
    private val locationTracker = LocationTracker(application)

    private val _isInitialized = MutableStateFlow(false)
    private val _liveGps = MutableStateFlow<GpsReading?>(null)
    private val _isTrackingGps = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var gpsJob: Job? = null

    private val dataTuple = combine(
        repository.usersFlow,
        repository.shipmentsFlow,
        repository.eventsFlow,
        repository.podRecordsFlow,
        repository.alertsFlow,
    ) { users, shipments, events, pods, alerts ->
        FleetDataSnapshot(
            users = users,
            shipments = shipments,
            eventsByShipment = events.groupBy { it.shipmentId },
            podByShipment = pods.associateBy { it.shipmentId },
            alerts = alerts,
        )
    }

    private val runtimeTuple = combine(
        _isInitialized,
        _liveGps,
        _isTrackingGps,
        _isSyncing,
    ) { initialized, gps, tracking, syncing ->
        RuntimeSnapshot(initialized, gps, tracking, syncing)
    }

    val uiState: StateFlow<SmartFleetUiState> = combine(
        prefsRepository.preferencesFlow,
        dataTuple,
        runtimeTuple,
    ) { prefs, data, runtime ->
        val activeUser = prefs.loggedInUserId?.let { id -> data.users.firstOrNull { it.id == id } }
        SmartFleetUiState(
            isInitialized = runtime.initialized,
            preferences = prefs,
            currentUser = activeUser,
            users = data.users,
            shipments = data.shipments,
            eventsByShipment = data.eventsByShipment,
            podByShipment = data.podByShipment,
            alerts = data.alerts,
            liveGps = runtime.liveGps,
            isTrackingGps = runtime.isTrackingGps,
            backendMode = repository.backendMode,
            isSyncing = runtime.isSyncing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SmartFleetUiState(backendMode = repository.backendMode),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()

        // Real-time Push Notification & Supabase Sync Poller
        viewModelScope.launch {
            while (true) {
                val user = uiState.value.currentUser
                val hasActiveTrip = uiState.value.shipments.any { it.status in listOf("accepted", "loading", "transit", "arriving") }
                val pollInterval = if (hasActiveTrip || user?.role == "admin") 2000L else 5000L
                delay(pollInterval)
                
                if (user == null) continue
                runCatching {
                    repository.pullRemoteUsers(user.role)
                    repository.pullRemoteShipments()
                    val notifs = repository.pollRemoteNotifications(user.id, user.role)
                    for (n in notifs) {
                        SmartFleetNotificationManager.notifyGeneral(
                            context = getApplication(),
                            title = n.title,
                            message = n.message,
                            tag = "notif_${n.id ?: System.currentTimeMillis()}",
                        )
                    }
                }.onFailure { err ->
                    // Gracefully handle background sync errors without wiping user session
                }
            }
        }

            _isInitialized.value = true
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    private suspend fun runShipmentAction(action: suspend () -> Unit) {
        try {
            action()
        } catch (error: IOException) {
            emitMessage("Shipment update failed. Please check your connection and try again.")
        }
    }

    fun completeOnboarding() = viewModelScope.launch {
        prefsRepository.setOnboardingDone()
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        prefsRepository.setLanguage(language)
    }

    fun toggleLanguage() {
        val next = if (uiState.value.preferences.language == AppLanguage.EN) AppLanguage.ML else AppLanguage.EN
        setLanguage(next)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        prefsRepository.setThemeMode(mode)
    }

    fun setLargeText(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setLargeText(enabled)
    }

    fun setOfflineMode(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setOfflineMode(enabled)
    }

    fun login(identifier: String, password: String, onResult: (UserEntity?) -> Unit) = viewModelScope.launch {
        val user = repository.authenticate(identifier, password) { token ->
            prefsRepository.setAuthToken(token)
        }
        if (user != null) {
            prefsRepository.setLoggedInUserId(user.id)
            prefsRepository.getAuthToken()?.let { token ->
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { fcmToken ->
                        if (!fcmToken.isNullOrBlank()) {
                            viewModelScope.launch {
                                val installId = android.os.Build.MODEL + "_" + android.os.Build.ID
                                repository.registerFcmToken(installId, fcmToken)
                            }
                        }
                    }
            }
            repository.pullRemoteUsers(user.role)
        }
        onResult(user)
    }

    suspend fun checkFieldAvailability(
        phone: String? = null,
        plate: String? = null,
        license: String? = null,
    ) = repository.checkAvailability(phone = phone, plate = plate, license = license)

    fun registerDriver(
        name: String,
        phone: String,
        vehiclePlate: String,
        licenseNumber: String,
        password: String,
        onError: (String) -> Unit = {},
        onRegistered: (UserEntity) -> Unit,
    ) = viewModelScope.launch {
        try {
            val created = repository.registerDriver(name, phone, vehiclePlate, licenseNumber, password)
            prefsRepository.setLoggedInUserId(created.id)
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnSuccessListener { fcmToken ->
                    if (!fcmToken.isNullOrBlank()) {
                        viewModelScope.launch {
                            val installId = android.os.Build.MODEL + "_" + android.os.Build.ID
                            repository.registerFcmToken(installId, fcmToken, userId = created.id)
                        }
                    }
                }
            onRegistered(created)
        } catch (e: Exception) {
            onError(e.message ?: "Registration failed. Please check your details.")
        }
    }

    fun logout() = viewModelScope.launch {
        stopGpsTracking()
        prefsRepository.setAuthToken(null)
        prefsRepository.setLoggedInUserId(null)
    }

    fun syncRemoteDrivers() = viewModelScope.launch {
        repository.pullRemoteUsers(uiState.value.currentUser?.role)
    }

    fun checkApprovalStatus(onStatus: (String) -> Unit) = viewModelScope.launch {
        val user = uiState.value.currentUser ?: repository.getUserById(uiState.value.preferences.loggedInUserId.orEmpty())
        val id = user?.id ?: uiState.value.preferences.loggedInUserId ?: return@launch
        val phone = user?.phone

        val freshStatus = repository.fetchDriverApprovalStatus(id, phone)
        if (freshStatus == "active" || freshStatus == "available" || freshStatus == "approved") {
            repository.updateUserLocalStatus(id, "available")
            onStatus("available")
        } else {
            onStatus(freshStatus ?: "pending")
        }
    }

    // Driver trip actions
    fun acceptShipment(shipmentId: String) = viewModelScope.launch {
        runShipmentAction {
            repository.transitionShipmentStatus(
                shipmentId = shipmentId,
                newStatus = "accepted",
                eventText = "Driver accepted job assignment",
                progress = 0.05f,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            SmartFleetNotificationManager.notifyDriverAction(getApplication(), uiState.value.currentUser?.name ?: "Driver", "Trip Accepted · Load confirmed for pickup", shipmentId)
            emitMessage("Trip accepted!")
        }
    }

    fun declineShipment(shipmentId: String, reason: String) = viewModelScope.launch {
        runShipmentAction {
            repository.transitionShipmentStatus(
                shipmentId = shipmentId,
                newStatus = "declined",
                eventText = "Driver declined: $reason",
                progress = 0f,
                declineReason = reason,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            emitMessage("Job declined and reported to dispatch.")
        }
    }

    fun markLoading(shipmentId: String) = viewModelScope.launch {
        runShipmentAction {
            repository.transitionShipmentStatus(
                shipmentId = shipmentId,
                newStatus = "loading",
                eventText = "Goods loading in progress at origin hub",
                progress = 0.10f,
                offlineForced = uiState.value.preferences.offlineMode,
            )
        }
    }

    fun startTrip(shipmentId: String) = viewModelScope.launch {
        runShipmentAction {
            repository.transitionShipmentStatus(
                shipmentId = shipmentId,
                newStatus = "transit",
                eventText = "Trip started on highway. Live GPS sharing active.",
                progress = 0.18f,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            SmartFleetNotificationManager.notifyDriverAction(getApplication(), uiState.value.currentUser?.name ?: "Driver", "Departed on highway · In Transit", shipmentId)
            emitMessage("Trip started. Live GPS telemetry enabled.")
        }
    }

    fun markArriving(shipmentId: String) = viewModelScope.launch {
        runShipmentAction {
            repository.transitionShipmentStatus(
                shipmentId = shipmentId,
                newStatus = "arriving",
                eventText = "Arriving at delivery hub (< 2 km remaining)",
                progress = 0.94f,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            SmartFleetNotificationManager.notifyDriverAction(getApplication(), uiState.value.currentUser?.name ?: "Driver", "Arrived at destination hub", shipmentId)
        }
    }

    fun startGpsTracking(activeShipmentId: String) {
        if (gpsJob?.isActive == true) return
        _isTrackingGps.value = true
        runCatching {
            GpsTrackingForegroundService.startTracking(getApplication(), activeShipmentId)
        }
        gpsJob = viewModelScope.launch {
            locationTracker.trackLiveLocation(intervalMs = 2000L).collect { reading ->
                _liveGps.value = reading
                repository.recordLiveTelemetry(
                    shipmentId = activeShipmentId,
                    lat = reading.latitude,
                    lng = reading.longitude,
                    speedKmh = reading.speedKmh,
                    heading = reading.heading,
                    offlineForced = uiState.value.preferences.offlineMode,
                )
            }
        }
    }

    fun checkAutoGpsForDriver() {
        val user = uiState.value.currentUser ?: return
        if (user.role != "driver") return
        val activeShipment = uiState.value.shipments.firstOrNull {
            it.driverId == user.id && it.status in listOf("assigned", "accepted", "loading", "transit", "arriving")
        }
        if (activeShipment != null && !_isTrackingGps.value) {
            startGpsTracking(activeShipment.id)
        }
    }

    fun stopGpsTracking() {
        runCatching {
            GpsTrackingForegroundService.stopTracking(getApplication())
        }
        gpsJob?.cancel()
        gpsJob = null
        _isTrackingGps.value = false
    }

    fun requestPodOtp(shipmentId: String, onResult: (Boolean, String?) -> Unit) =
        viewModelScope.launch {
            try {
                repository.requestDeliveryOtp(shipmentId)
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Could not send recipient verification code.")
            }
        }

    fun submitPod(
        shipmentId: String,
        otpCode: String,
        photoPath: String,
        signatureSvg: String,
        onResult: (Boolean, String?) -> Unit,
    ) = viewModelScope.launch {
        try {
            repository.submitProofOfDelivery(
                shipmentId = shipmentId,
                otpCode = otpCode,
                photoPath = photoPath,
                signatureSvg = signatureSvg,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            stopGpsTracking()
            SmartFleetNotificationManager.notifyDriverAction(
                getApplication(),
                uiState.value.currentUser?.name ?: "Driver",
                "Delivery confirmed by dispatch API",
                shipmentId,
            )
            onResult(true, null)
        } catch (e: Exception) {
            onResult(false, e.message ?: "Delivery was not confirmed. Please retry.")
        }
    }

    fun triggerSos(activeShipment: ShipmentEntity?) = viewModelScope.launch {
        val driver = uiState.value.currentUser ?: return@launch
        val gps = _liveGps.value
        repository.raiseSosAlert(
            shipment = activeShipment,
            driver = driver,
            lat = gps?.latitude,
            lng = gps?.longitude,
            offlineForced = uiState.value.preferences.offlineMode,
        )
        emitMessage("SOS Alert sent to Kochi Dispatch Hub!")
    }

    // Admin actions
    fun dispatchNewLoad(
        origin: KeralaHub,
        destination: KeralaHub,
        cargoTitle: String,
        weightTons: Double,
        receiverName: String,
        receiverPhone: String,
        driverId: String,
        notes: String,
        allowanceAmount: Int,
        onCreated: (ShipmentEntity) -> Unit,
    ) = viewModelScope.launch {
        try {
            val shipment = repository.dispatchShipment(
                origin = origin,
                destination = destination,
                cargoTitle = cargoTitle,
                weightTons = weightTons,
                receiverName = receiverName,
                receiverPhone = receiverPhone,
                driverId = driverId,
                notes = notes,
                allowanceAmount = allowanceAmount,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            onCreated(shipment)
        } catch (e: Exception) {
            emitMessage(e.message ?: "Failed to dispatch load. Please try again.")
        }
    }

    fun adminOverrideOtp(shipmentId: String, reason: String) = viewModelScope.launch {
        repository.adminOverrideOtp(
            shipmentId = shipmentId,
            reason = reason,
            offlineForced = uiState.value.preferences.offlineMode,
        )
        emitMessage("Delivery completed via Admin OTP Override.")
    }

    fun cancelShipment(shipmentId: String, reason: String) = viewModelScope.launch {
        runShipmentAction {
            repository.transitionShipmentStatus(
                shipmentId = shipmentId,
                newStatus = "cancelled",
                eventText = "Cancelled by Fleet Admin: $reason",
                progress = 0f,
                offlineForced = uiState.value.preferences.offlineMode,
            )
            emitMessage("Shipment cancelled.")
        }
    }

    fun reassignShipment(shipmentId: String, newDriverId: String) = viewModelScope.launch {
        runShipmentAction {
            repository.reassignShipment(shipmentId, newDriverId)
            val shipment = repository.getShipmentById(shipmentId)
            val driver = repository.getUserById(newDriverId)

            if (shipment != null) {
                SmartFleetNotificationManager.notifyJobAssigned(
                    context = getApplication(),
                    shipmentCode = shipment.code,
                    originCity = shipment.originCity,
                    destCity = shipment.destCity,
                )
            }
            emitMessage("Shipment assigned to ${driver?.name ?: "driver"}.")
        }
    }

    fun approveDriver(driverId: String) = viewModelScope.launch {
        try {
            repository.approveDriver(driverId)
            repository.pullRemoteUsers(uiState.value.currentUser?.role)
            emitMessage("Driver approved and activated!")
        } catch (e: Exception) {
            emitMessage(e.message ?: "Approval failed.")
        }
    }

    fun rejectDriver(driverId: String) = viewModelScope.launch {
        try {
            repository.rejectDriver(driverId)
            repository.pullRemoteUsers(uiState.value.currentUser?.role)
            emitMessage("Driver application rejected.")
        } catch (e: Exception) {
            emitMessage(e.message ?: "Rejection failed.")
        }
    }

    fun setDriverBlocked(driverId: String, blocked: Boolean) = viewModelScope.launch {
        repository.setDriverBlocked(driverId, blocked)
        emitMessage(if (blocked) "Driver blocked." else "Driver unblocked.")
    }

    fun resolveAlert(alertId: String) = viewModelScope.launch {
        repository.resolveAlert(alertId)
        emitMessage("Alert marked resolved.")
    }

    fun updateDriverProfile(name: String, vehiclePlate: String, license: String) = viewModelScope.launch {
        val id = uiState.value.currentUser?.id ?: return@launch
        repository.updateDriverProfile(id, name, vehiclePlate, license)
        emitMessage("Driver profile updated.")
    }

    fun updateAdminProfile(name: String, company: String, hub: String, phone: String) = viewModelScope.launch {
        val id = uiState.value.currentUser?.id ?: return@launch
        repository.updateAdminProfile(id, name, company, hub, phone)
        emitMessage("Fleet profile updated.")
    }

    fun syncNow(userInitiated: Boolean = false) = viewModelScope.launch {
        _isSyncing.value = true
        runCatching {
            val summary = repository.syncPendingRecords(uiState.value.preferences.offlineMode)
            if (userInitiated && summary.syncedRecords > 0) {
                emitMessage("Sync complete.")
            }
        }.onFailure {
            if (userInitiated) {
                emitMessage("Sync failed. Please check connection.")
            }
        }
        _isSyncing.value = false
    }

    override fun onCleared() {
        stopGpsTracking()
        super.onCleared()
    }
}

private data class FleetDataSnapshot(
    val users: List<UserEntity>,
    val shipments: List<ShipmentEntity>,
    val eventsByShipment: Map<String, List<ShipmentEventEntity>>,
    val podByShipment: Map<String, PodRecordEntity>,
    val alerts: List<AlertEntity>,
)

private data class RuntimeSnapshot(
    val initialized: Boolean,
    val liveGps: GpsReading?,
    val isTrackingGps: Boolean,
    val isSyncing: Boolean,
)