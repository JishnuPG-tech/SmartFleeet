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
    version = 5,
    exportSchema = true,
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

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE users SET pinHash = ''")
            }
        }

        fun getInstance(context: Context): SmartFleetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartFleetDatabase::class.java,
                    "smartfleet_vahan.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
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

    }
}
