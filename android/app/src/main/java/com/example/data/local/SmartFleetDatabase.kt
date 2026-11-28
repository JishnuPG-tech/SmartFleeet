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
        // Clean out legacy fake demo data
        dao.deleteLegacyDemoUsers()
        dao.deleteLegacyDemoShipments()

        if (dao.getUserCount() > 0) return

        val users = listOf(
            UserEntity(
                id = "c0000000-0000-0000-0000-000000000001",
                role = "admin",
                name = "Jishnu PG",
                phone = "9847012345",
                email = "jishnupg2005@gmail.com",
                pinHash = "Jishnu2005",
                company = "SmartFleet Global",
                hub = "Cochin Marine Terminal Hub, Kochi",
                status = "active",
                online = true,
            ),
            UserEntity(
                id = "b0000000-0000-0000-0000-000000000001",
                role = "driver",
                name = "Rahul Nair",
                phone = "9876543210",
                email = "rahul.driver@smartfleet.io",
                pinHash = "123456",
                vehiclePlate = "KL-07-CD-5678",
                licenseNumber = "DL-KL07-202200192",
                status = "available",
                online = true,
                totalTripsCompleted = 142,
            ),
            UserEntity(
                id = "b0000000-0000-0000-0000-000000000002",
                role = "driver",
                name = "Anand Kumar",
                phone = "9876543211",
                email = "anand.driver@smartfleet.io",
                pinHash = "123456",
                vehiclePlate = "KL-01-AB-1234",
                licenseNumber = "DL-KL01-202100881",
                status = "available",
                online = true,
                totalTripsCompleted = 98,
            ),
        )
        dao.upsertUsers(users)
    }
}
