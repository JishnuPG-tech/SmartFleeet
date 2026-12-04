package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AlertEntity
import com.example.data.local.KeralaHub
import com.example.data.local.KeralaHubs
import com.example.data.local.PinHasher
import com.example.data.local.PodRecordEntity
import com.example.data.local.ShipmentEntity
import com.example.data.local.ShipmentEventEntity
import com.example.data.local.SmartFleetDao
import com.example.data.local.SmartFleetSeedData
import com.example.data.local.TelemetryLogEntity
import com.example.data.local.UserEntity
import com.example.data.remote.RemoteClientFactory
import com.example.data.remote.RemoteLocationPingPayload
import com.example.data.remote.RemoteNotificationPayload
import com.example.data.remote.RemotePodPayload
import com.example.data.remote.RemoteShipmentDto
import com.example.data.remote.RemoteShipmentStatusPatch
import com.example.data.remote.SyncBackendMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

data class OtpVerificationResult(
    val verified: Boolean,
    val locked: Boolean,
    val remainingAttempts: Int,
)

data class SyncSummary(
    val mode: SyncBackendMode,
    val syncedRecords: Int,
    val message: String,
)

class SmartFleetRepository(
    private val dao: SmartFleetDao,
) {
    private val supabaseApi = RemoteClientFactory.createSupabaseApi()
    val backendMode: SyncBackendMode = RemoteClientFactory.detectBackendMode()

    val usersFlow: Flow<List<UserEntity>> = dao.observeAllUsers()
    val shipmentsFlow: Flow<List<ShipmentEntity>> = dao.observeAllShipments()
    val eventsFlow: Flow<List<ShipmentEventEntity>> = dao.observeAllEvents()
    val podRecordsFlow: Flow<List<PodRecordEntity>> = dao.observeAllPodRecords()
    val alertsFlow: Flow<List<AlertEntity>> = dao.observeAlerts()

    suspend fun ensureSeeded(): Unit = withContext(Dispatchers.IO) {
        dao.deleteLegacyDemoUsers()
        dao.deleteLegacyDemoShipments()
        dao.deleteArrivedEvents("SHP-2026-001")
        val shp = dao.getShipmentById("SHP-2026-001")
        if (shp != null && shp.status in listOf("arriving", "arrived") && shp.progress < 0.90f) {
            dao.updateShipment(shp.copy(status = "transit"))
        }
        SmartFleetSeedData.seedIfEmpty(dao)
        pullRemoteUsers()
        pullRemoteShipments()
    }

    suspend fun authenticate(identifierInput: String, passwordInput: String, onToken: (String) -> Unit = {}): UserEntity? = withContext(Dispatchers.IO) {
        val cleanIdentifier = identifierInput.trim()
        val cleanPassword = passwordInput.trim()
        if (cleanIdentifier.isEmpty() || cleanPassword.isEmpty()) return@withContext null

        val isEmail = cleanIdentifier.contains("@")
        val edgeApi = RemoteClientFactory.createEdgeApi()

        // 1. Try Remote Edge Function API
        if (edgeApi != null) {
            val resp = runCatching {
                if (isEmail) {
                    edgeApi.adminLogin(com.example.data.remote.RemoteLoginRequest(email = cleanIdentifier, password = cleanPassword))
                } else {
                    val cleanPhone = cleanIdentifier.filter(Char::isDigit).takeLast(10)
                    edgeApi.driverLogin(com.example.data.remote.RemoteLoginRequest(phone = cleanPhone, password = cleanPassword))
                }
            }.getOrNull()

            if (resp != null && resp.isSuccessful) {
                resp.body()?.accessToken?.takeIf { it.isNotBlank() }?.let { token ->
                    onToken(token)
                }
                val u = resp.body()?.user
                if (u != null) {
                    val mapped = UserEntity(
                        id = u.id,
                        role = if (u.role == "super_admin" || u.role == "dispatcher") "admin" else u.role,
                        name = u.name,
                        phone = u.phone,
                        email = u.email,
                        pinHash = cleanPassword,
                        company = if (isEmail) "SmartFleet Global" else "",
                        hub = if (isEmail) "Cochin Marine Terminal Hub, Kochi" else "",
                        vehiclePlate = u.plate.orEmpty(),
                        licenseNumber = u.license.orEmpty(),
                        status = "active",
                        online = true,
                    )
                    dao.upsertUser(mapped)
                    return@withContext mapped
                }
            }
        }

        // 2. Local database fallback
        val cleanPhone = cleanIdentifier.filter(Char::isDigit).takeLast(10)
        val user = (if (isEmail) {
            dao.getUserByEmail(cleanIdentifier.lowercase())
        } else if (cleanPhone.isNotEmpty()) {
            dao.getUserByPhone(cleanPhone)
        } else {
            null
        }) ?: return@withContext null

        val expectedHash = PinHasher.hash(user.phone, cleanPassword)
        if ((user.pinHash == expectedHash || user.pinHash == cleanPassword) && user.status != "blocked") {
            user
        } else {
            null
        }
    }

    suspend fun registerFcmToken(authToken: String, installId: String, fcmToken: String) = withContext(Dispatchers.IO) {
        val edgeApi = RemoteClientFactory.createEdgeApi() ?: return@withContext
        runCatching {
            edgeApi.registerDeviceToken(
                "Bearer $authToken",
                com.example.data.remote.RemoteDeviceTokenRequest(
                    installationId = installId,
                    token = fcmToken,
                )
            )
        }
    }

    suspend fun checkAvailability(
        phone: String? = null,
        plate: String? = null,
        license: String? = null,
    ): com.example.data.remote.RemoteAvailabilityResponse = withContext(Dispatchers.IO) {
        val edgeApi = RemoteClientFactory.createEdgeApi()
            ?: return@withContext com.example.data.remote.RemoteAvailabilityResponse()
        runCatching {
            val res = edgeApi.checkAvailability(
                phone = phone?.filter(Char::isDigit)?.takeLast(10)?.takeIf { it.length == 10 },
                plate = plate?.trim()?.uppercase()?.takeIf { it.length >= 4 },
                license = license?.trim()?.uppercase()?.takeIf { it.length >= 4 },
            )
            res.body() ?: com.example.data.remote.RemoteAvailabilityResponse()
        }.getOrDefault(com.example.data.remote.RemoteAvailabilityResponse())
    }

    suspend fun getUserById(userId: String): UserEntity? = withContext(Dispatchers.IO) {
        dao.getUserById(userId)
    }

    suspend fun registerDriver(
        name: String,
        phone: String,
        vehiclePlate: String,
        licenseNumber: String,
        password: String,
    ): UserEntity = withContext(Dispatchers.IO) {
        val cleanPhone = phone.filter(Char::isDigit).takeLast(10)
        val edgeApi = RemoteClientFactory.createEdgeApi()
            ?: throw IllegalStateException("Backend service unavailable. Check your internet connection.")
        val response = edgeApi.registerDriver(
            com.example.data.remote.RemoteRegisterDriverRequest(
                fullName = name.trim(),
                phone = cleanPhone,
                password = password.trim(),
                vehicleReg = vehiclePlate.trim().uppercase(),
                licenceNo = licenseNumber.trim().uppercase(),
            )
        )
        if (!response.isSuccessful) {
            val errBody = response.errorBody()?.string().orEmpty()
            val msg = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errBody)?.groupValues?.get(1)
                ?: "Registration failed (${response.code()})"
            throw IllegalStateException(msg)
        }
        val body = response.body()
        val resolvedUserId = (body?.user?.id ?: body?.userId)?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Server did not return a valid user ID.")

        val newUser = UserEntity(
            id = resolvedUserId,
            role = "driver",
            name = name.trim(),
            phone = cleanPhone,
            pinHash = PinHasher.hash(cleanPhone, password),
            vehiclePlate = vehiclePlate.trim().uppercase(),
            licenseNumber = licenseNumber.trim().uppercase(),
            status = "pending",
            online = false,
        )
        dao.upsertUser(newUser)
        newUser
    }

    suspend fun approveDriver(driverId: String, authToken: String? = null) = withContext(Dispatchers.IO) {
        val driver = dao.getUserById(driverId) ?: return@withContext
        dao.updateUser(driver.copy(status = "available", online = true))

        val edgeApi = RemoteClientFactory.createEdgeApi()
        if (edgeApi != null && !authToken.isNullOrBlank()) {
            runCatching {
                edgeApi.approveDriver("Bearer $authToken", driverId)
            }
        }

        if (backendMode == SyncBackendMode.SUPABASE_DIRECT && supabaseApi != null) {
            runCatching {
                val key = BuildConfig.SUPABASE_ANON_KEY
                supabaseApi.patchUserStatus(
                    apiKey = key,
                    bearer = "Bearer $key",
                    phoneFilter = "eq.${driver.phone}",
                    patch = com.example.data.remote.RemoteUserStatusPatch("active"),
                )
                supabaseApi.patchDriverStatus(
                    apiKey = key,
                    bearer = "Bearer $key",
                    phoneFilter = "eq.${driver.phone}",
                    patch = com.example.data.remote.RemoteDriverStatusPatch("active", "available"),
                )
                supabaseApi.insertNotification(
                    apiKey = key,
                    bearer = "Bearer $key",
                    payload = RemoteNotificationPayload(
                        shipmentId = "system",
                        title = "Account Approved!",
                        message = "Your driver account is active. You can now accept loads.",
                        type = "dispatch",
                    ),
                )
            }
        }
    }

    suspend fun setDriverBlocked(driverId: String, blocked: Boolean) = withContext(Dispatchers.IO) {
        val driver = dao.getUserById(driverId) ?: return@withContext
        dao.updateUser(driver.copy(status = if (blocked) "blocked" else "available", online = !blocked))
    }

    suspend fun updateDriverProfile(
        userId: String,
        name: String,
        vehiclePlate: String,
        licenseNumber: String,
    ) = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext
        dao.updateUser(
            user.copy(
                name = name.trim(),
                vehiclePlate = vehiclePlate.trim().uppercase(),
                licenseNumber = licenseNumber.trim().uppercase(),
            ),
        )
    }

    suspend fun updateAdminProfile(
        userId: String,
        name: String,
        company: String,
        hub: String,
        phone: String,
    ) = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext
        dao.updateUser(
            user.copy(
                name = name.trim(),
                company = company.trim(),
                hub = hub.trim(),
                phone = phone.filter(Char::isDigit).takeLast(10),
            ),
        )
    }

    suspend fun dispatchShipment(
        origin: KeralaHub,
        destination: KeralaHub,
        cargoTitle: String,
        weightTons: Double,
        receiverName: String,
        receiverPhone: String,
        driverId: String,
        notes: String,
        allowanceAmount: Int,
        offlineForced: Boolean,
    ): ShipmentEntity = withContext(Dispatchers.IO) {
        val driver = dao.getUserById(driverId)
        val tripNumber = Random.nextInt(1045, 9999)
        val otp = Random.nextInt(100_000, 999_999).toString()
        val distanceKm = KeralaHubs.calculateRoadDistanceKm(
            origin.lat,
            origin.lng,
            destination.lat,
            destination.lng,
        )
        val shipment = ShipmentEntity(
            id = "TRIP-$tripNumber",
            code = "SH-$tripNumber",
            originCity = origin.name,
            originCode = origin.code,
            originLat = origin.lat,
            originLng = origin.lng,
            destCity = destination.name,
            destCode = destination.code,
            destLat = destination.lat,
            destLng = destination.lng,
            cargoTitle = cargoTitle.trim(),
            weightTons = weightTons,
            receiverName = receiverName.trim(),
            receiverPhone = receiverPhone.filter(Char::isDigit).takeLast(10),
            notes = notes.trim(),
            driverId = driver?.id,
            driverName = driver?.name,
            truckPlate = driver?.vehiclePlate,
            status = "assigned",
            progress = 0f,
            totalDistanceKm = distanceKm,
            allowanceAmount = allowanceAmount,
            isPaid = false,
            otp = otp,
            updatedAt = System.currentTimeMillis(),
            syncPending = true,
        )
        dao.upsertShipment(shipment)
        dao.insertEvent(
            ShipmentEventEntity(
                shipmentId = shipment.id,
                type = "assigned",
                text = "Dispatched",
            ),
        )
        if (driver != null) {
            dao.updateUser(driver.copy(status = "on_trip"))
        }
        if (!offlineForced) {
            pushShipmentToRemote(shipment)
        }
        shipment
    }

    suspend fun transitionShipmentStatus(
        shipmentId: String,
        newStatus: String,
        eventText: String,
        progress: Float,
        declineReason: String? = null,
        offlineForced: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        val current = dao.getShipmentById(shipmentId) ?: return@withContext
        val updated = current.copy(
            status = newStatus,
            progress = progress,
            declineReason = declineReason ?: current.declineReason,
            updatedAt = System.currentTimeMillis(),
            syncPending = true,
        )
        dao.updateShipment(updated)
        dao.insertEvent(
            ShipmentEventEntity(
                shipmentId = shipmentId,
                type = newStatus,
                text = eventText,
            ),
        )
        if (newStatus in listOf("declined", "cancelled", "delivered") && current.driverId != null) {
            dao.getUserById(current.driverId)?.let { drv ->
                val completed = if (newStatus == "delivered") drv.totalTripsCompleted + 1 else drv.totalTripsCompleted
                dao.updateUser(drv.copy(status = "available", totalTripsCompleted = completed))
            }
        }
        if (!offlineForced) {
            patchShipmentStatusRemote(updated)
        }
    }

    suspend fun verifyDeliveryOtp(shipmentId: String, enteredOtp: String): OtpVerificationResult =
        withContext(Dispatchers.IO) {
            val shipment = dao.getShipmentById(shipmentId)
                ?: return@withContext OtpVerificationResult(false, false, 0)
            if (shipment.otpLocked) {
                return@withContext OtpVerificationResult(false, true, 0)
            }
            val cleaned = enteredOtp.filter(Char::isDigit)
            if (cleaned == shipment.otp) {
                OtpVerificationResult(verified = true, locked = false, remainingAttempts = 5 - shipment.otpAttempts)
            } else {
                val attempts = shipment.otpAttempts + 1
                val locked = attempts >= 5
                dao.updateShipment(
                    shipment.copy(
                        otpAttempts = attempts,
                        otpLocked = locked,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                if (locked) {
                    dao.insertEvent(
                        ShipmentEventEntity(
                            shipmentId = shipmentId,
                            type = "otp_locked",
                            text = "OTP locked",
                        ),
                    )
                }
                OtpVerificationResult(
                    verified = false,
                    locked = locked,
                    remainingAttempts = (5 - attempts).coerceAtLeast(0),
                )
            }
        }

    suspend fun submitProofOfDelivery(
        shipmentId: String,
        otpCode: String,
        photoPath: String,
        signatureSvg: String,
        offlineForced: Boolean,
    ) = withContext(Dispatchers.IO) {
        val shipment = dao.getShipmentById(shipmentId) ?: return@withContext
        val pod = PodRecordEntity(
            shipmentId = shipmentId,
            otpCode = otpCode,
            photoPath = photoPath,
            signatureSvg = signatureSvg,
            recipientName = shipment.receiverName,
            syncPending = true,
        )
        dao.upsertPodRecord(pod)
        transitionShipmentStatus(
            shipmentId = shipmentId,
            newStatus = "delivered",
            eventText = "Delivered! OTP verified, dockside photo captured & consignee signed.",
            progress = 1.0f,
            offlineForced = offlineForced,
        )
        if (!offlineForced) {
            pushPodRemote(pod)
        }
    }

    suspend fun adminOverrideOtp(
        shipmentId: String,
        reason: String,
        offlineForced: Boolean,
    ) = withContext(Dispatchers.IO) {
        val shipment = dao.getShipmentById(shipmentId) ?: return@withContext
        val updated = shipment.copy(
            status = "delivered",
            progress = 1.0f,
            otpLocked = false,
            overrideReason = reason.trim(),
            updatedAt = System.currentTimeMillis(),
            syncPending = true,
        )
        dao.updateShipment(updated)
        dao.insertEvent(
            ShipmentEventEntity(
                shipmentId = shipmentId,
                type = "override",
                text = "Override: ${reason.trim()}",
            ),
        )
        shipment.driverId?.let { drvId ->
            dao.getUserById(drvId)?.let { drv ->
                dao.updateUser(drv.copy(status = "available", totalTripsCompleted = drv.totalTripsCompleted + 1))
            }
        }
        if (!offlineForced) {
            patchShipmentStatusRemote(updated)
        }
    }

    suspend fun reassignShipment(shipmentId: String, newDriverId: String) = withContext(Dispatchers.IO) {
        val shipment = dao.getShipmentById(shipmentId) ?: return@withContext
        val newDriver = dao.getUserById(newDriverId) ?: return@withContext

        shipment.driverId?.let { oldId ->
            if (oldId != newDriverId) {
                dao.getUserById(oldId)?.let { old -> dao.updateUser(old.copy(status = "available")) }
            }
        }
        dao.updateUser(newDriver.copy(status = "on_trip"))
        dao.updateShipment(
            shipment.copy(
                driverId = newDriver.id,
                driverName = newDriver.name,
                truckPlate = newDriver.vehiclePlate,
                status = "assigned",
                declineReason = null,
                updatedAt = System.currentTimeMillis(),
                syncPending = true,
            ),
        )
        dao.insertEvent(
            ShipmentEventEntity(
                shipmentId = shipmentId,
                type = "reassigned",
                text = "Reassigned",
            ),
        )
    }

    suspend fun recordLiveTelemetry(
        shipmentId: String,
        lat: Double,
        lng: Double,
        speedKmh: Double,
        heading: Double,
        offlineForced: Boolean,
    ) = withContext(Dispatchers.IO) {
        val shipment = dao.getShipmentById(shipmentId) ?: return@withContext
        val remainingKm = KeralaHubs.calculateRoadDistanceKm(lat, lng, shipment.destLat, shipment.destLng)
        val computedProgress = if (shipment.totalDistanceKm > 0) {
            (1f - remainingKm.toFloat() / shipment.totalDistanceKm.toFloat()).coerceIn(0.08f, 0.96f)
        } else {
            shipment.progress
        }

        dao.updateShipment(
            shipment.copy(
                lastLat = lat,
                lastLng = lng,
                lastSpeedKmh = speedKmh,
                progress = if (shipment.status == "transit") maxOf(shipment.progress, computedProgress) else shipment.progress,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        val plate = shipment.truckPlate ?: "UNKNOWN"
        dao.insertTelemetry(
            TelemetryLogEntity(
                shipmentId = shipmentId,
                truckPlate = plate,
                latitude = lat,
                longitude = lng,
                speedKmh = speedKmh,
                heading = heading,
                syncPending = true,
            ),
        )
        if (!offlineForced) {
            pushTelemetryRemote(
                RemoteLocationPingPayload(
                    shipmentId = shipmentId,
                    lat = lat,
                    lng = lng,
                    speedKmh = speedKmh,
                    bearing = heading,
                ),
            )
        }
    }

    suspend fun raiseSosAlert(
        shipment: ShipmentEntity?,
        driver: UserEntity,
        lat: Double?,
        lng: Double?,
        offlineForced: Boolean,
    ) = withContext(Dispatchers.IO) {
        val coords = if (lat != null && lng != null) {
            " at %.4f, %.4f".format(lat, lng)
        } else {
            ""
        }
        val alert = AlertEntity(
            id = "sos-${UUID.randomUUID().toString().take(8)}",
            truckPlate = driver.vehiclePlate.ifBlank { "KL-FLEET" },
            shipmentId = shipment?.id,
            severity = "critical",
            title = "Driver SOS: ${driver.name}",
            description = "Emergency assistance triggered for ${shipment?.code ?: "Active Unit"}$coords. Phone: ${driver.phone}",
            isResolved = false,
        )
        dao.upsertAlert(alert)
        if (shipment != null) {
            dao.insertEvent(
                ShipmentEventEntity(
                    shipmentId = shipment.id,
                    type = "sos",
                    text = "SOS emergency alert broadcast to Kochi Hub$coords",
                ),
            )
        }
        if (!offlineForced) {
            pushAlertRemote(
                RemoteNotificationPayload(
                    shipmentId = alert.shipmentId ?: "system",
                    title = alert.title,
                    message = alert.description,
                    type = "sos",
                ),
            )
        }
    }

    suspend fun resolveAlert(alertId: String) = withContext(Dispatchers.IO) {
        dao.resolveAlert(alertId)
    }

    suspend fun pullRemoteShipments() = withContext(Dispatchers.IO) {
        if (backendMode != SyncBackendMode.SUPABASE_DIRECT || supabaseApi == null) return@withContext
        runCatching {
            val key = BuildConfig.SUPABASE_ANON_KEY
            val response = supabaseApi.fetchShipments(key, "Bearer $key")
            if (response.isSuccessful) {
                val list = response.body().orEmpty().filter {
                    val dName = it.assignedDriverName ?: ""
                    dName !in listOf("Rahul Nair", "Anand Kumar") && it.id !in listOf("SHP-2026-003", "SHP-2026-002")
                }
                for (remote in list) {
                    val existing = dao.getShipmentById(remote.id)
                    val safeRemoteStatus = if (remote.status in listOf("arriving", "arrived") && (existing?.progress ?: 0f) < 0.90f) {
                        "transit"
                    } else {
                        remote.status
                    }
                    if (existing != null) {
                        if (!existing.syncPending) {
                            dao.updateShipment(
                                existing.copy(
                                    status = safeRemoteStatus,
                                    driverId = remote.assignedDriverId ?: existing.driverId,
                                    driverName = remote.assignedDriverName ?: existing.driverName,
                                    truckPlate = remote.assignedVehicleReg ?: existing.truckPlate,
                                    cargoTitle = remote.goodsType.ifBlank { existing.cargoTitle },
                                    weightTons = if (remote.weightTons > 0.0) remote.weightTons else existing.weightTons,
                                    totalDistanceKm = if (remote.distanceKm > 0.0) remote.distanceKm.toInt() else existing.totalDistanceKm,
                                    updatedAt = System.currentTimeMillis(),
                                )
                            )
                        }
                    } else {
                        val originHub = KeralaHubs.findByName(remote.origin)
                        val destHub = KeralaHubs.findByName(remote.destination)
                        dao.upsertShipment(
                            ShipmentEntity(
                                id = remote.id,
                                code = remote.id.takeLast(4).let { if (it.startsWith("-")) it.substring(1) else it },
                                originCity = originHub.name,
                                originCode = originHub.code,
                                originLat = originHub.lat,
                                originLng = originHub.lng,
                                destCity = destHub.name,
                                destCode = destHub.code,
                                destLat = destHub.lat,
                                destLng = destHub.lng,
                                cargoTitle = remote.goodsType,
                                weightTons = if (remote.weightTons > 0.0) remote.weightTons else 15.0,
                                receiverName = "Hub Manager",
                                receiverPhone = "9876543210",
                                notes = "Express Freight Route",
                                driverId = remote.assignedDriverId,
                                driverName = remote.assignedDriverName,
                                truckPlate = remote.assignedVehicleReg,
                                status = remote.status,
                                progress = if (remote.status == "delivered") 1.0f else if (remote.status == "transit") 0.5f else 0.0f,
                                totalDistanceKm = if (remote.distanceKm > 0.0) remote.distanceKm.toInt() else 350,
                                allowanceAmount = 2400,
                                isPaid = false,
                                otp = "4422",
                                syncPending = false,
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun syncPendingRecords(offlineForced: Boolean): SyncSummary = withContext(Dispatchers.IO) {
        if (offlineForced || backendMode == SyncBackendMode.OFFLINE_LOCAL) {
            return@withContext SyncSummary(
                mode = SyncBackendMode.OFFLINE_LOCAL,
                syncedRecords = 0,
                message = "Saved in local offline cache. Add NEXTJS_API_URL or SUPABASE_URL in AI Studio Secrets to sync live.",
            )
        }
        var synced = 0
        for (shipment in dao.getPendingSyncShipments()) {
            if (pushShipmentToRemote(shipment)) {
                dao.updateShipment(shipment.copy(syncPending = false))
                synced++
            }
        }
        for (pod in dao.getPendingSyncPods()) {
            if (pushPodRemote(pod)) {
                dao.upsertPodRecord(pod.copy(syncPending = false))
                synced++
            }
        }
        val telemetry = dao.getPendingTelemetry()
        val syncedIds = mutableListOf<Long>()
        for (item in telemetry) {
            val ok = pushTelemetryRemote(
                RemoteLocationPingPayload(
                    shipmentId = item.shipmentId,
                    lat = item.latitude,
                    lng = item.longitude,
                    speedKmh = item.speedKmh,
                    bearing = item.heading,
                ),
            )
            if (ok) syncedIds.add(item.id)
        }
        if (syncedIds.isNotEmpty()) {
            dao.markTelemetrySynced(syncedIds)
            synced += syncedIds.size
        }

        pullRemoteUsers()
        pullRemoteShipments()
        val label = "Supabase Live"
        SyncSummary(
            mode = backendMode,
            syncedRecords = synced,
            message = "Synced $synced pending records with $label.",
        )
    }

    private fun ShipmentEntity.toRemoteDto() = RemoteShipmentDto(
        id = id,
        origin = "${originCity} (${originCode})",
        destination = "${destCity} (${destCode})",
        goodsType = cargoTitle,
        weightTons = weightTons,
        distanceKm = totalDistanceKm.toDouble(),
        status = status,
        pickupAddress = "${originCity} Hub, Kerala",
        dropAddress = "${destCity} Hub, Kerala",
        assignedDriverId = driverId,
        assignedDriverName = driverName,
        assignedDriverPhone = null,
        assignedVehicleReg = truckPlate,
        currentMilestone = status,
    )

    private suspend fun pushShipmentToRemote(shipment: ShipmentEntity): Boolean = runCatching {
        val dto = shipment.toRemoteDto()
        when (backendMode) {
            SyncBackendMode.SUPABASE_DIRECT -> {
                val key = BuildConfig.SUPABASE_ANON_KEY
                supabaseApi?.upsertShipment(key, "Bearer $key", shipment = dto)?.isSuccessful == true
            }
            SyncBackendMode.OFFLINE_LOCAL -> false
        }
    }.getOrDefault(false)

    private suspend fun patchShipmentStatusRemote(shipment: ShipmentEntity): Boolean = runCatching {
        val patch = RemoteShipmentStatusPatch(
            status = shipment.status,
            currentMilestone = shipment.status,
        )
        when (backendMode) {
            SyncBackendMode.SUPABASE_DIRECT -> {
                val key = BuildConfig.SUPABASE_ANON_KEY
                supabaseApi?.patchShipmentStatus(key, "Bearer $key", "eq.${shipment.id}", patch)?.isSuccessful == true
            }
            SyncBackendMode.OFFLINE_LOCAL -> false
        }
    }.getOrDefault(false)

    private suspend fun pushPodRemote(pod: PodRecordEntity): Boolean = runCatching {
        val payload = RemotePodPayload(
            shipmentId = pod.shipmentId,
            receiverName = pod.recipientName,
            receiverOtp = pod.otpCode,
            signatureUrl = pod.signatureSvg,
        )
        when (backendMode) {
            SyncBackendMode.SUPABASE_DIRECT -> {
                val key = BuildConfig.SUPABASE_ANON_KEY
                supabaseApi?.insertPod(key, "Bearer $key", payload = payload)?.isSuccessful == true
            }
            SyncBackendMode.OFFLINE_LOCAL -> false
        }
    }.getOrDefault(false)

    private suspend fun pushTelemetryRemote(payload: RemoteLocationPingPayload): Boolean = runCatching {
        when (backendMode) {
            SyncBackendMode.SUPABASE_DIRECT -> {
                val key = BuildConfig.SUPABASE_ANON_KEY
                supabaseApi?.insertLocationPing(key, "Bearer $key", payload)?.isSuccessful == true
            }
            SyncBackendMode.OFFLINE_LOCAL -> false
        }
    }.getOrDefault(false)

    private suspend fun pushAlertRemote(payload: RemoteNotificationPayload): Boolean = runCatching {
        when (backendMode) {
            SyncBackendMode.SUPABASE_DIRECT -> {
                val key = BuildConfig.SUPABASE_ANON_KEY
                supabaseApi?.insertNotification(key, "Bearer $key", payload)?.isSuccessful == true
            }
            SyncBackendMode.OFFLINE_LOCAL -> false
        }
    }.getOrDefault(false)

    suspend fun getShipmentById(shipmentId: String): ShipmentEntity? = withContext(Dispatchers.IO) {
        dao.getShipmentById(shipmentId)
    }

    suspend fun pollRemoteNotifications(userId: String, role: String): List<com.example.data.remote.RemoteNotificationDto> = withContext(Dispatchers.IO) {
        if (backendMode != SyncBackendMode.SUPABASE_DIRECT || supabaseApi == null) return@withContext emptyList<com.example.data.remote.RemoteNotificationDto>()
        val result = mutableListOf<com.example.data.remote.RemoteNotificationDto>()
        runCatching {
            val key = BuildConfig.SUPABASE_ANON_KEY
            val resp = supabaseApi.fetchUnreadNotifications(key, "Bearer $key")
            if (resp.isSuccessful) {
                val list = resp.body().orEmpty()
                for (notif in list) {
                    val isForMe = (notif.userId != null && notif.userId == userId) ||
                                  (notif.targetRole != null && notif.targetRole.equals(role, ignoreCase = true)) ||
                                  (role == "admin" && (notif.type == "milestone" || notif.type == "sos")) ||
                                  (role == "driver" && notif.type == "dispatch")
                    if (isForMe) {
                        result.add(notif)
                        notif.id?.let { nid ->
                            supabaseApi.markNotificationRead(
                                apiKey = key,
                                bearer = "Bearer $key",
                                idFilter = "eq.$nid",
                                patch = mapOf("read" to true),
                            )
                        }
                    }
                }
            }
        }
        result
    }

    suspend fun pullRemoteUsers(authToken: String? = null): Unit = withContext(Dispatchers.IO) {
        val edgeApi = RemoteClientFactory.createEdgeApi()
        if (edgeApi != null && !authToken.isNullOrBlank()) {
            runCatching {
                val resp = edgeApi.getAllDrivers("Bearer $authToken")
                if (resp.isSuccessful) {
                    val drivers = resp.body().orEmpty()
                    for (d in drivers) {
                        val mappedStatus = when (d.status.lowercase()) {
                            "pending_verification", "pending" -> "pending"
                            "suspended", "blocked", "inactive" -> "blocked"
                            "active", "approved" -> "available"
                            else -> d.status
                        }
                        val existing = dao.getUserById(d.userId)
                        if (existing != null) {
                            dao.updateUser(
                                existing.copy(
                                    name = d.name,
                                    phone = d.phone,
                                    vehiclePlate = d.vehiclePlate ?: existing.vehiclePlate,
                                    licenseNumber = d.licenseNo ?: existing.licenseNumber,
                                    status = mappedStatus,
                                )
                            )
                        } else {
                            dao.upsertUser(
                                UserEntity(
                                    id = d.userId,
                                    role = "driver",
                                    name = d.name,
                                    phone = d.phone,
                                    pinHash = "123456",
                                    vehiclePlate = d.vehiclePlate.orEmpty(),
                                    licenseNumber = d.licenseNo.orEmpty(),
                                    status = mappedStatus,
                                    online = mappedStatus == "available",
                                )
                            )
                        }
                    }
                }
            }
        }
        if (backendMode != SyncBackendMode.SUPABASE_DIRECT || supabaseApi == null) return@withContext
        runCatching {
            val key = BuildConfig.SUPABASE_ANON_KEY
            val resp = supabaseApi.fetchUsers(key, "Bearer $key")
            if (resp.isSuccessful) {
                val list = resp.body().orEmpty()
                for (u in list) {
                    val existing = dao.getUserById(u.id)
                    val mappedStatus = when (u.status.lowercase()) {
                        "pending_verification", "pending" -> "pending"
                        "suspended", "blocked" -> "blocked"
                        "active", "approved" -> "available"
                        else -> u.status
                    }
                    if (existing != null) {
                        dao.updateUser(
                            existing.copy(
                                name = u.name,
                                phone = u.phone,
                                email = u.email,
                                vehiclePlate = u.plate ?: existing.vehiclePlate,
                                licenseNumber = u.license ?: existing.licenseNumber,
                                status = mappedStatus,
                            )
                        )
                    } else {
                        dao.upsertUser(
                            UserEntity(
                                id = u.id,
                                role = if (u.role == "super_admin" || u.role == "dispatcher") "admin" else u.role,
                                name = u.name,
                                phone = u.phone,
                                email = u.email,
                                pinHash = "123456",
                                vehiclePlate = u.plate.orEmpty(),
                                licenseNumber = u.license.orEmpty(),
                                status = mappedStatus,
                                online = true,
                            )
                        )
                    }
                }
            }
        }
    }
}
