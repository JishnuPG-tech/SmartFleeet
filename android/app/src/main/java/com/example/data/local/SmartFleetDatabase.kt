package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ShipmentEntity::class,
        ShipmentEventEntity::class,
        PodRecordEntity::class,
        TelemetryLogEntity::class,
        AlertEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SmartFleetDatabase : RoomDatabase() {
    abstract fun dao(): SmartFleetDao

    companion object {
        @Volatile
        private var INSTANCE: SmartFleetDatabase? = null

        fun getInstance(context: Context): SmartFleetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartFleetDatabase::class.java,
                    "smartfleet_vahan.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object SmartFleetSeedData {
    suspend fun seedIfEmpty(dao: SmartFleetDao) {
        if (dao.getUserCount() > 0) return

        val now = System.currentTimeMillis()
        val minute = 60_000L
        val hour = 3_600_000L

        val users = listOf(
            UserEntity(
                id = "a1",
                role = "admin",
                name = "Anil Menon",
                phone = "9446000001",
                email = "admin@vahan.in",
                pinHash = PinHasher.hash("9446000001", "1234"),
                company = "Menon Freight Carriers Kerala",
                hub = "Willingdon Island Port Hub, Kochi",
                status = "active",
                online = true,
            ),
            UserEntity(
                id = "d1",
                role = "driver",
                name = "Raju Kurian",
                phone = "9847012345",
                pinHash = PinHasher.hash("9847012345", "1234"),
                vehiclePlate = "KL 07 AB 1234",
                licenseNumber = "KL0720110045678",
                status = "on_trip",
                online = true,
                totalTripsCompleted = 142,
            ),
            UserEntity(
                id = "d2",
                role = "driver",
                name = "Suresh Nair",
                phone = "9946023456",
                pinHash = PinHasher.hash("9946023456", "1234"),
                vehiclePlate = "KL 08 CD 5521",
                licenseNumber = "KL0820090011223",
                status = "on_trip",
                online = true,
                totalTripsCompleted = 98,
            ),
            UserEntity(
                id = "d3",
                role = "driver",
                name = "Mohanan P",
                phone = "9895034567",
                pinHash = PinHasher.hash("9895034567", "1234"),
                vehiclePlate = "KL 01 EF 9087",
                licenseNumber = "KL0120050099871",
                status = "available",
                online = true,
                totalTripsCompleted = 215,
            ),
            UserEntity(
                id = "d4",
                role = "driver",
                name = "Abdul Salam",
                phone = "9744045678",
                pinHash = PinHasher.hash("9744045678", "1234"),
                vehiclePlate = "KL 11 GH 3342",
                licenseNumber = "KL1120180072341",
                status = "pending",
                online = false,
                totalTripsCompleted = 0,
            ),
        )
        dao.upsertUsers(users)

        val kochi = KeralaHubs.findByName("Kochi")
        val kozhikode = KeralaHubs.findByName("Kozhikode")
        val thrissur = KeralaHubs.findByName("Thrissur")
        val kannur = KeralaHubs.findByName("Kannur")
        val trivandrum = KeralaHubs.findByName("Thiruvananthapuram")
        val palakkad = KeralaHubs.findByName("Palakkad")

        val shipments = listOf(
            ShipmentEntity(
                id = "TRIP-9821",
                code = "SH-1042",
                originCity = "Kochi Port (Willingdon)",
                originCode = kochi.code,
                originLat = kochi.lat,
                originLng = kochi.lng,
                destCity = "Kozhikode Bypass Yard",
                destCode = kozhikode.code,
                destLat = kozhikode.lat,
                destLng = kozhikode.lng,
                cargoTitle = "Containerized Tiles & Cement Bags",
                weightTons = 22.4,
                receiverName = "Hari Traders",
                receiverPhone = "9847555101",
                notes = "Unload at rear gate warehouse before 7 PM",
                driverId = "d1",
                driverName = "Raju Kurian",
                truckPlate = "KL 07 AB 1234",
                status = "assigned",
                progress = 0f,
                totalDistanceKm = KeralaHubs.calculateRoadDistanceKm(kochi.lat, kochi.lng, kozhikode.lat, kozhikode.lng),
                allowanceAmount = 1800,
                isPaid = false,
                otp = "482917",
                updatedAt = now - 5 * minute,
            ),
            ShipmentEntity(
                id = "TRIP-9822",
                code = "SH-1041",
                originCity = "Thrissur",
                originCode = thrissur.code,
                originLat = thrissur.lat,
                originLng = thrissur.lng,
                destCity = "Kannur Cargo Terminal",
                destCode = kannur.code,
                destLat = kannur.lat,
                destLng = kannur.lng,
                cargoTitle = "Rice Sacks & Steel TMT Bars",
                weightTons = 18.5,
                receiverName = "Malabar Stores",
                receiverPhone = "9947555202",
                notes = "Keep tarpaulin sealed — fragile dry cargo",
                driverId = "d2",
                driverName = "Suresh Nair",
                truckPlate = "KL 08 CD 5521",
                status = "transit",
                progress = 0.54f,
                totalDistanceKm = KeralaHubs.calculateRoadDistanceKm(thrissur.lat, thrissur.lng, kannur.lat, kannur.lng),
                allowanceAmount = 1500,
                isPaid = false,
                otp = "739204",
                lastLat = 11.1842,
                lastLng = 75.8621,
                lastSpeedKmh = 54.0,
                updatedAt = now - 25 * minute,
            ),
            ShipmentEntity(
                id = "TRIP-9820",
                code = "SH-1039",
                originCity = "Thiruvananthapuram Petro Hub",
                originCode = trivandrum.code,
                originLat = trivandrum.lat,
                originLng = trivandrum.lng,
                destCity = "Kochi Refinery Gate 4",
                destCode = kochi.code,
                destLat = kochi.lat,
                destLng = kochi.lng,
                cargoTitle = "Bulk Polymer Granules",
                weightTons = 28.0,
                receiverName = "Cochin Polymers Ltd",
                receiverPhone = "9447112299",
                notes = "Weighbridge slip required at Gate 4",
                driverId = "d1",
                driverName = "Raju Kurian",
                truckPlate = "KL 07 AB 1234",
                status = "delivered",
                progress = 1.0f,
                totalDistanceKm = KeralaHubs.calculateRoadDistanceKm(trivandrum.lat, trivandrum.lng, kochi.lat, kochi.lng),
                allowanceAmount = 2200,
                isPaid = true,
                otp = "615820",
                lastLat = kochi.lat,
                lastLng = kochi.lng,
                updatedAt = now - 18 * hour,
            ),
            ShipmentEntity(
                id = "TRIP-9819",
                code = "SH-1038",
                originCity = "Palakkad Walayar Checkpost",
                originCode = palakkad.code,
                originLat = palakkad.lat,
                originLng = palakkad.lng,
                destCity = "Kochi Port (Willingdon)",
                destCode = kochi.code,
                destLat = kochi.lat,
                destLng = kochi.lng,
                cargoTitle = "Spices & Timber Planks",
                weightTons = 16.0,
                receiverName = "Spice Coast Exports",
                receiverPhone = "9846334455",
                notes = "Priority export bay 2",
                driverId = "d3",
                driverName = "Mohanan P",
                truckPlate = "KL 01 EF 9087",
                status = "delivered",
                progress = 1.0f,
                totalDistanceKm = KeralaHubs.calculateRoadDistanceKm(palakkad.lat, palakkad.lng, kochi.lat, kochi.lng),
                allowanceAmount = 1400,
                isPaid = true,
                otp = "904112",
                lastLat = kochi.lat,
                lastLng = kochi.lng,
                updatedAt = now - 30 * hour,
            ),
        )
        dao.upsertShipments(shipments)

        dao.insertEvents(
            listOf(
                ShipmentEventEntity(shipmentId = "TRIP-9821", type = "assigned", text = "Dispatched to Raju Kurian (KL 07 AB 1234)", timestampMs = now - 12 * minute),
                ShipmentEventEntity(shipmentId = "TRIP-9822", type = "assigned", text = "Dispatched to Suresh Nair (KL 08 CD 5521)", timestampMs = now - 3 * hour),
                ShipmentEventEntity(shipmentId = "TRIP-9822", type = "accepted", text = "Driver accepted job", timestampMs = now - 160 * minute),
                ShipmentEventEntity(shipmentId = "TRIP-9822", type = "loading", text = "Loading completed at Thrissur depot", timestampMs = now - 135 * minute),
                ShipmentEventEntity(shipmentId = "TRIP-9822", type = "transit", text = "Trip started on NH-66. Live GPS active.", timestampMs = now - 110 * minute),
                ShipmentEventEntity(shipmentId = "TRIP-9820", type = "assigned", text = "Dispatched to Raju Kurian", timestampMs = now - 26 * hour),
                ShipmentEventEntity(shipmentId = "TRIP-9820", type = "delivered", text = "Delivered! Receiver OTP verified & signed.", timestampMs = now - 18 * hour),
                ShipmentEventEntity(shipmentId = "TRIP-9819", type = "delivered", text = "Delivered at Kochi Port Bay 2.", timestampMs = now - 30 * hour),
            ),
        )

        dao.upsertAlerts(
            listOf(
                AlertEntity(
                    id = "alert-nh66-1",
                    truckPlate = "KL 08 CD 5521",
                    shipmentId = "TRIP-9822",
                    severity = "warning",
                    title = "NH-66 Edappally Bypass Congestion",
                    description = "Heavy transit delay near Vyttila mobility corridor (+25 mins ETA impact).",
                    isResolved = false,
                    createdAtMs = now - 35 * minute,
                ),
                AlertEntity(
                    id = "alert-maint-2",
                    truckPlate = "KL 01 EF 9087",
                    shipmentId = null,
                    severity = "critical",
                    title = "Scheduled Brake Liner Inspection",
                    description = "Preventive service due at Kalamassery workshop before next interstate run.",
                    isResolved = false,
                    createdAtMs = now - 4 * hour,
                ),
            ),
        )
    }
}
