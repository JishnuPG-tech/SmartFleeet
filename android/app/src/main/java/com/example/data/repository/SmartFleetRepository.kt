package com.example.data.repository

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
import com.example.data.remote.RemoteAssignmentRequest
import com.example.data.remote.RemoteCancelShipmentRequest
import com.example.data.remote.RemoteMilestoneRequest
import com.example.data.remote.RemoteSosPayload
import com.example.data.remote.RemotePodPayload
import com.example.data.remote.RemoteShipmentDraft
import com.example.data.remote.RemoteShipmentDto
import com.example.data.remote.SyncBackendMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import kotlin.random.Random

data class SyncSummary(
    val mode: SyncBackendMode,
    val syncedRecords: Int,
    val message: String,
)

class SmartFleetRepository(
    private val dao: SmartFleetDao,
    private val authTokenProvider: () -> String? = { null },
) {
    private val edgeApi = RemoteClientFactory.createEdgeApi(authTokenProvider)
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

            if (resp == null || !resp.isSuccessful) return@withContext null
            if (resp.isSuccessful) {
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
                        pinHash = PinHasher.hash(u.phone, cleanPassword),
                        company = if (isEmail) "SmartFleet Global" else "",
                        hub = if (isEmail) "Cochin Marine Terminal Hub, Kochi" else "",
                        vehiclePlate = u.plate.orEmpty(),
                        licenseNumber = u.license.orEmpty(),
                        status = when (u.status?.lowercase()) {
                            "pending_verification", "pending" -> "pending"
                            "suspended", "blocked", "inactive" -> "blocked"
                            else -> "active"
                        },
                        online = true,
                    )
                    dao.upsertUser(mapped)
                    return@withContext mapped
                }
                return@withContext null
            }
        }

        // 2. Local database fallback
        if (backendMode != SyncBackendMode.OFFLINE_LOCAL) return@withContext null
        val cleanPhone = cleanIdentifier.filter(Char::isDigit).takeLast(10)
        val user = (if (isEmail) {
            dao.getUserByEmail(cleanIdentifier.lowercase())
        } else if (cleanPhone.isNotEmpty()) {
            dao.getUserByPhone(cleanPhone)
        } else {
            null
        }) ?: return@withContext null

        if (PinHasher.verify(user.phone, cleanPassword, user.pinHash) && user.status != "blocked") {
            user
        } else {
            null
        }
    }

    suspend fun registerFcmToken(
        installId: String,
        fcmToken: String,
        userId: String? = null,
    ) = withContext(Dispatchers.IO) {
        val api = edgeApi ?: return@withContext
        if (authTokenProvider().isNullOrBlank()) return@withContext
        runCatching {
            api.registerDeviceToken(
                com.example.data.remote.RemoteDeviceTokenRequest(
                    installationId = installId,
                    token = fcmToken,
                    userId = userId,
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

    suspend fun approveDriver(driverId: String) = withContext(Dispatchers.IO) {
        val api = edgeApi
        if (backendMode == SyncBackendMode.EDGE_API) {
            if (authTokenProvider().isNullOrBlank()) {
                throw IllegalStateException("Sign in as an administrator to approve drivers.")
            }
            val response = api?.approveDriver(driverId)
                ?: throw IllegalStateException("Fleet API is unavailable.")
            if (!response.isSuccessful) {
                throw IllegalStateException("Driver approval failed (${response.code()}).")
            }
        }
        dao.getUserById(driverId)?.let { driver ->
            dao.updateUser(driver.copy(status = "available", online = true))
        }
    }

    suspend fun rejectDriver(driverId: String) = withContext(Dispatchers.IO) {
        val api = edgeApi
        if (backendMode == SyncBackendMode.EDGE_API) {
            if (authTokenProvider().isNullOrBlank()) {
                throw IllegalStateException("Sign in as an administrator to reject drivers.")
            }
            val response = api?.rejectDriver(driverId)
                ?: throw IllegalStateException("Fleet API is unavailable.")
            if (!response.isSuccessful) {
                throw IllegalStateException("Driver rejection failed (${response.code()}).")
            }
        }
        dao.getUserById(driverId)?.let { driver ->
            dao.updateUser(driver.copy(status = "blocked", online = false))
        }
    }

    suspend fun fetchDriverApprovalStatus(userId: String, phone: String? = null): String? = withContext(Dispatchers.IO) {
        val api = edgeApi ?: return@withContext dao.getUserById(userId)?.status
        runCatching {
            val res = api.getDriverStatus(userId = userId, phone = phone)
            if (res.isSuccessful) {
                res.body()?.status
            } else {
                dao.getUserById(userId)?.status
            }
        }.getOrDefault(dao.getUserById(userId)?.status)
    }

    suspend fun updateUserLocalStatus(userId: String, status: String) = withContext(Dispatchers.IO) {
        dao.getUserById(userId)?.let { u ->
            dao.updateUser(u.copy(status = status, online = status == "available"))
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
            otp = "",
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
            dao.updateShipment(shipment.copy(syncPending = false))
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
        val remoteConfirmed = !offlineForced && backendMode == SyncBackendMode.EDGE_API
        if (remoteConfirmed) {
            patchShipmentStatusRemote(current.copy(status = newStatus), declineReason ?: eventText)
        }
        val updated = current.copy(
            status = newStatus,
            progress = progress,
            declineReason = declineReason ?: current.declineReason,
            updatedAt = System.currentTimeMillis(),
            syncPending = !remoteConfirmed,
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
    }

    suspend fun requestDeliveryOtp(shipmentId: String) = withContext(Dispatchers.IO) {
        if (backendMode != SyncBackendMode.EDGE_API || authTokenProvider().isNullOrBlank()) {
            throw IOException("Recipient verification requires an authenticated online session.")
        }
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = api.requestPodOtp(shipmentId)
        if (!response.isSuccessful) throw IOException("Unable to send recipient verification code (${response.code()}).")
    }

    suspend fun submitProofOfDelivery(
        shipmentId: String,
        otpCode: String,
        photoPath: String,
        signatureSvg: String,
        offlineForced: Boolean,
    ) = withContext(Dispatchers.IO) {
        val shipment = dao.getShipmentById(shipmentId) ?: return@withContext
        if (offlineForced || backendMode != SyncBackendMode.EDGE_API) {
            throw IOException("Delivery cannot be confirmed offline. Reconnect and verify the recipient code.")
        }
        val pod = PodRecordEntity(
            shipmentId = shipmentId,
            otpCode = "",
            photoPath = photoPath,
            signatureSvg = signatureSvg,
            recipientName = shipment.receiverName,
            syncPending = false,
        )
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = api.submitPod(
            RemotePodPayload(
                shipmentId = shipmentId,
                receiverName = shipment.receiverName,
                otp = otpCode,
                signatureUrl = signatureSvg,
                lat = shipment.lastLat,
                lng = shipment.lastLng,
            ),
        )
        if (!response.isSuccessful) {
            throw IOException("Recipient verification or delivery confirmation failed (${response.code()}).")
        }
        dao.upsertPodRecord(pod)
        dao.updateShipment(
            shipment.copy(
                status = "delivered",
                progress = 1.0f,
                syncPending = false,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        dao.insertEvent(
            ShipmentEventEntity(
                shipmentId = shipmentId,
                type = "delivered",
                text = "Delivery confirmed by the authenticated fleet API.",
            ),
        )
        shipment.driverId?.let { driverId ->
            dao.getUserById(driverId)?.let { driver ->
                dao.updateUser(driver.copy(status = "available", totalTripsCompleted = driver.totalTripsCompleted + 1))
            }
        }
    }

    suspend fun adminOverrideOtp(
        shipmentId: String,
        reason: String,
        offlineForced: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (backendMode == SyncBackendMode.EDGE_API) {
            throw IllegalStateException("Delivery overrides are disabled until an audited server-side workflow is configured.")
        }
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
        val remoteConfirmed = if (backendMode == SyncBackendMode.EDGE_API) {
            if (authTokenProvider().isNullOrBlank()) {
                throw IOException("Sign in as an administrator to reassign shipments.")
            }
            val vehiclePlate = newDriver.vehiclePlate.takeIf(String::isNotBlank)
                ?: throw IOException("The selected driver has no registered vehicle.")
            val response = edgeApi?.assignShipment(
                shipmentId,
                RemoteAssignmentRequest(newDriverId, vehiclePlate),
            ) ?: throw IOException("Fleet API is unavailable.")
            if (!response.isSuccessful) throw IOException("Shipment reassignment failed (${response.code()}).")
            true
        } else {
            false
        }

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
                syncPending = !remoteConfirmed,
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

        val activeStatuses = listOf("transit", "in_transit", "loading", "arriving", "reached_drop", "accepted")
        val isTripActive = shipment.status in activeStatuses

        dao.updateShipment(
            shipment.copy(
                lastLat = lat,
                lastLng = lng,
                lastSpeedKmh = speedKmh,
                progress = if (isTripActive) maxOf(shipment.progress, computedProgress) else shipment.progress,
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
            pushSosRemote(alert.shipmentId, lat, lng)
        }
    }

    suspend fun resolveAlert(alertId: String) = withContext(Dispatchers.IO) {
        dao.resolveAlert(alertId)
    }

    suspend fun pullRemoteShipments() = withContext(Dispatchers.IO) {
        val api = edgeApi ?: return@withContext
        if (authTokenProvider().isNullOrBlank()) return@withContext
        val response = api.fetchShipments()
        if (!response.isSuccessful) throw IOException("Shipment sync failed (${response.code()}).")
        val remoteShipments = response.body().orEmpty()
        val remoteIds = remoteShipments.map { it.id }
        if (remoteIds.isEmpty()) {
            dao.deleteAllShipments()
        } else {
            dao.deleteShipmentsNotIn(remoteIds)
        }
        for (remote in remoteShipments) {
            val remoteStatus = when (remote.status.lowercase()) {
                "loaded" -> "loading"
                "in_transit" -> "transit"
                "reached_drop" -> "arriving"
                "reached_pickup" -> "accepted"
                "rejected" -> "declined"
                else -> remote.status.lowercase()
            }
            val remoteProgress = when (remoteStatus) {
                "delivered" -> 1.0f
                "arriving", "reached_drop" -> 0.92f
                "transit", "in_transit" -> 0.50f
                "loading", "loaded" -> 0.15f
                else -> 0.0f
            }

            val existing = dao.getShipmentById(remote.id)
                ?: dao.getShipmentByCode(remote.id)
                ?: dao.getShipmentByCode(remote.id.takeLast(4))
            if (existing != null) {
                // DO NOT overwrite locally delivered shipment back to active status
                if (existing.status == "delivered" && remoteStatus != "delivered") {
                    continue
                }
                if (!existing.syncPending) {
                    dao.updateShipment(
                        existing.copy(
                            status = remoteStatus,
                            progress = if (remoteStatus == "delivered") 1.0f else maxOf(existing.progress, remoteProgress),
                            driverId = remote.assignedDriverId,
                            driverName = remote.assignedDriverName,
                            truckPlate = remote.assignedVehicleReg,
                            cargoTitle = remote.goodsType,
                            weightTons = remote.weightTons,
                            receiverPhone = remote.recipientPhone.orEmpty(),
                            totalDistanceKm = remote.distanceKm.toInt(),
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
                        code = remote.id.takeLast(4),
                        originCity = originHub.name,
                        originCode = originHub.code,
                        originLat = originHub.lat,
                        originLng = originHub.lng,
                        destCity = destHub.name,
                        destCode = destHub.code,
                        destLat = destHub.lat,
                        destLng = destHub.lng,
                        cargoTitle = remote.goodsType,
                        weightTons = remote.weightTons,
                        receiverName = "",
                        receiverPhone = remote.recipientPhone.orEmpty(),
                        notes = "",
                        driverId = remote.assignedDriverId,
                        driverName = remote.assignedDriverName,
                        truckPlate = remote.assignedVehicleReg,
                        status = when (remote.status.lowercase()) {
                            "loaded" -> "loading"
                            "in_transit" -> "transit"
                            "reached_drop" -> "arriving"
                            "reached_pickup" -> "accepted"
                            "rejected" -> "declined"
                            else -> remote.status.lowercase()
                        },
                        progress = when (remote.status.lowercase()) {
                            "delivered" -> 1.0f
                            "arriving", "reached_drop" -> 0.92f
                            "in_transit", "transit" -> 0.5f
                            "loading", "loaded" -> 0.15f
                            else -> 0.0f
                        },
                        totalDistanceKm = remote.distanceKm.toInt(),
                        allowanceAmount = 0,
                        isPaid = false,
                        otp = "",
                        syncPending = false,
                    )
                )
            }
        }
    }

    suspend fun syncPendingRecords(offlineForced: Boolean): SyncSummary = withContext(Dispatchers.IO) {
        if (offlineForced || backendMode == SyncBackendMode.OFFLINE_LOCAL) {
            return@withContext SyncSummary(
                mode = SyncBackendMode.OFFLINE_LOCAL,
                syncedRecords = 0,
                message = "Changes remain saved locally and are pending authenticated server sync.",
            )
        }
        if (authTokenProvider().isNullOrBlank()) {
            return@withContext SyncSummary(
                mode = SyncBackendMode.EDGE_API,
                syncedRecords = 0,
                message = "Sign in to sync pending changes with the fleet API.",
            )
        }
        var synced = 0
        for (shipment in dao.getPendingSyncShipments()) {
            pushShipmentToRemote(shipment)
            dao.updateShipment(shipment.copy(syncPending = false))
            synced++
        }
        for (pod in dao.getPendingSyncPods()) {
            pushPodRemote(pod)
            dao.upsertPodRecord(pod.copy(syncPending = false))
            synced++
        }
        val telemetry = dao.getPendingTelemetry()
        val syncedIds = mutableListOf<Long>()
        for (item in telemetry) {
            pushTelemetryRemote(
                RemoteLocationPingPayload(
                    shipmentId = item.shipmentId,
                    lat = item.latitude,
                    lng = item.longitude,
                    speedKmh = item.speedKmh,
                    bearing = item.heading,
                ),
            )
            syncedIds.add(item.id)
        }
        if (syncedIds.isNotEmpty()) {
            dao.markTelemetrySynced(syncedIds)
            synced += syncedIds.size
        }

        pullRemoteShipments()
        SyncSummary(
            mode = backendMode,
            syncedRecords = synced,
            message = "Synced $synced pending records with the authenticated fleet API.",
        )
    }

    private fun ShipmentEntity.toRemoteDto() = RemoteShipmentDraft(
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
        assignedVehicleReg = truckPlate,
        recipientPhone = receiverPhone.takeIf(String::isNotBlank),
    )

    private suspend fun pushShipmentToRemote(shipment: ShipmentEntity) {
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = api.createShipment(shipment.toRemoteDto())
        if (!response.isSuccessful) throw IOException("Shipment sync failed (${response.code()}).")
    }

    private suspend fun patchShipmentStatusRemote(shipment: ShipmentEntity, reason: String? = null) {
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = if (shipment.status == "cancelled") {
            api.cancelShipment(
                shipment.id,
                RemoteCancelShipmentRequest(reason?.takeIf(String::isNotBlank) ?: "Cancelled by dispatch"),
            )
        } else {
            val milestone = when (shipment.status) {
                "loading" -> "loaded"
                "arriving" -> "reached_drop"
                "declined" -> "rejected"
                else -> shipment.status
            }
            api.updateMilestone(shipment.id, RemoteMilestoneRequest(milestone))
        }
        if (!response.isSuccessful) throw IOException("Shipment status sync failed (${response.code()}).")
    }

    private suspend fun pushPodRemote(pod: PodRecordEntity) {
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = api.submitPod(RemotePodPayload(
            shipmentId = pod.shipmentId,
            receiverName = pod.recipientName,
            otp = pod.otpCode,
            signatureUrl = pod.signatureSvg,
        ))
        if (!response.isSuccessful) throw IOException("Proof-of-delivery sync failed (${response.code()}).")
    }

    private suspend fun pushTelemetryRemote(payload: RemoteLocationPingPayload) {
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = api.insertLocationPing(payload)
        if (!response.isSuccessful) throw IOException("Location sync failed (${response.code()}).")
    }

    private suspend fun pushSosRemote(shipmentId: String?, lat: Double?, lng: Double?) {
        val api = edgeApi ?: throw IOException("Fleet API is unavailable.")
        val response = api.sendSos(RemoteSosPayload(shipmentId, lat, lng))
        if (!response.isSuccessful) throw IOException("SOS alert sync failed (${response.code()}).")
    }

    suspend fun getShipmentById(shipmentId: String): ShipmentEntity? = withContext(Dispatchers.IO) {
        dao.getShipmentById(shipmentId)
    }

    suspend fun pollRemoteNotifications(userId: String, role: String): List<com.example.data.remote.RemoteNotificationDto> = withContext(Dispatchers.IO) {
        if (authTokenProvider().isNullOrBlank()) return@withContext emptyList()
        val api = edgeApi ?: return@withContext emptyList()
        val response = api.fetchUnreadNotifications()
        if (!response.isSuccessful) throw IOException("Notification sync failed (${response.code()}).")
        val notifications = response.body().orEmpty().filter { it.userId == userId }
        for (notification in notifications) {
            notification.id?.let { id ->
                val markReadResponse = api.markNotificationRead(id)
                if (!markReadResponse.isSuccessful) {
                    throw IOException("Unable to mark notification as read (${markReadResponse.code()}).")
                }
            }
        }
        notifications
    }

    suspend fun pullRemoteUsers(role: String? = null): Unit = withContext(Dispatchers.IO) {
        if (authTokenProvider().isNullOrBlank()) return@withContext
        val api = edgeApi ?: return@withContext
        val response = runCatching { api.getAllDrivers() }.getOrNull() ?: return@withContext
        if (!response.isSuccessful) return@withContext
        val remoteDrivers = response.body().orEmpty()
        val remoteIds = remoteDrivers.map { it.userId }
        if (remoteIds.isEmpty()) {
            dao.deleteAllDrivers()
            dao.deleteAllDriverShipments()
        } else {
            dao.deleteDriversNotIn(remoteIds)
            dao.deleteShipmentsForDeletedDrivers(remoteIds)
        }
        for (driver in remoteDrivers) {
            val mappedStatus = when (driver.status.lowercase()) {
                "pending_verification", "pending" -> "pending"
                "suspended", "blocked", "inactive" -> "blocked"
                "active", "approved" -> "available"
                else -> driver.status
            }
            val existing = dao.getUserById(driver.userId)
            if (existing != null) {
                dao.updateUser(
                    existing.copy(
                        name = driver.name,
                        phone = driver.phone,
                        vehiclePlate = driver.vehiclePlate ?: existing.vehiclePlate,
                        licenseNumber = driver.licenseNo ?: existing.licenseNumber,
                        status = mappedStatus,
                    )
                )
            } else {
                dao.upsertUser(
                    UserEntity(
                        id = driver.userId,
                        role = "driver",
                        name = driver.name,
                        phone = driver.phone,
                        pinHash = "",
                        vehiclePlate = driver.vehiclePlate.orEmpty(),
                        licenseNumber = driver.licenseNo.orEmpty(),
                        status = mappedStatus,
                        online = mappedStatus == "available",
                    )
                )
            }
        }
    }
}
