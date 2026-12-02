package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        ShipmentEntity::class,
        ShipmentEventEntity::class,
        PodRecordEntity::class,
        TelemetryLogEntity::class,
        AlertEntity::class,
        HubEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class SmartFleetDatabase : RoomDatabase() {
    abstract fun dao(): SmartFleetDao

    companion object {
        @Volatile
        private var INSTANCE: SmartFleetDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve local tables across v1 -> v2 schema upgrade
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve local tables across v2 -> v3 schema upgrade
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve local tables across v3 -> v4 schema upgrade
            }
        }

        fun getInstance(context: Context): SmartFleetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartFleetDatabase::class.java,
                    "smartfleet_vahan.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object SmartFleetSeedData {
    suspend fun seedIfEmpty(dao: SmartFleetDao) {
        // Purge all legacy fake demo data
        dao.deleteLegacyDemoUsers()
        dao.deleteLegacyDemoShipments()

        // 1. Seed Dynamic Hubs if empty
        if (dao.getHubCount() == 0) {
            val hubs = KeralaHubs.all.map { hub ->
                HubEntity(
                    id = "HUB-${hub.code}",
                    name = hub.name,
                    nameMl = "",
                    code = hub.code,
                    state = if (hub.code in listOf("DEL", "ASM", "BLR", "CJB", "MAA", "BOM")) "Regional" else "Kerala",
                    lat = hub.lat,
                    lng = hub.lng,
                    isActive = true,
                )
            }
            dao.upsertHubs(hubs)
        }

        // 2. Seed Users: Exclusively Admin and Driver Jishnu
        if (dao.getUserCount() == 0) {
            val users = listOf(
                UserEntity(
                    id = "c0000000-0000-0000-0000-000000000001",
                    role = "admin",
                    name = "Jishnu PG",
                    phone = "9847012345",
                    email = "jishnupg2005@gmail.com",
                    pinHash = "Jishnu2005",
                    company = "SmartFleet Global",
                    hub = "Kochi Logistics Terminal",
                    status = "active",
                    online = true,
                ),
                UserEntity(
                    id = "b0000000-0000-0000-0000-000000000001",
                    role = "driver",
                    name = "Jishnu",
                    phone = "8590731979",
                    email = "jishnu.driver@smartfleet.io",
                    pinHash = "Jishnu2005",
                    vehiclePlate = "KL-07-CD-5678",
                    licenseNumber = "DL-KL07-202400999",
                    status = "available",
                    online = true,
                    totalTripsCompleted = 0,
                ),
            )
            dao.upsertUsers(users)
        }

        // 3. Seed 1 initial clean trip for Driver Jishnu
        if (dao.getShipmentCount() == 0) {
            val initialShipment = ShipmentEntity(
                id = "SHP-2026-001",
                code = "001",
                originCity = "Kochi",
                originCode = "COK",
                originLat = 9.9312,
                originLng = 76.2673,
                destCity = "Kozhikode",
                destCode = "KKD",
                destLat = 11.2588,
                destLng = 75.7804,
                cargoTitle = "Container Electronics & Components",
                weightTons = 18.5,
                receiverName = "Hub Manager",
                receiverPhone = "9876543210",
                notes = "Express Freight Route",
                driverId = "b0000000-0000-0000-0000-000000000001",
                driverName = "Jishnu",
                truckPlate = "KL-07-CD-5678",
                status = "transit",
                progress = 0.52f,
                totalDistanceKm = 185,
                allowanceAmount = 2400,
                isPaid = false,
                otp = "4422",
                syncPending = false,
            )
            dao.upsertShipment(initialShipment)
            val seedNow = System.currentTimeMillis()
            dao.insertEvent(
                ShipmentEventEntity(
                    shipmentId = "SHP-2026-001",
                    type = "assigned",
                    text = "Kochi Logistics Hub — Dispatched & Assigned to Jishnu (KL-07-CD-5678)",
                    timestampMs = seedNow - 14_400_000L,
                )
            )
            dao.insertEvent(
                ShipmentEventEntity(
                    shipmentId = "SHP-2026-001",
                    type = "loading",
                    text = "Cargo loaded (Container Electronics, 18.5 T) at Kochi Terminal",
                    timestampMs = seedNow - 10_800_000L,
                )
            )
            dao.insertEvent(
                ShipmentEventEntity(
                    shipmentId = "SHP-2026-001",
                    type = "transit",
                    text = "In Transit on NH-66 Freight Corridor (52% completed · 96 km covered)",
                    timestampMs = seedNow - 3_600_000L,
                )
            )
        }
    }
}
