package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartFleetDao {
    // Users & Drivers
    @Query("SELECT * FROM users ORDER BY role ASC, name ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserEntity>)

    @Query("DELETE FROM users WHERE role = 'driver' AND id NOT IN (:activeIds)")
    suspend fun deleteDriversNotIn(activeIds: List<String>)

    @Query("DELETE FROM users WHERE role = 'driver'")
    suspend fun deleteAllDrivers()

    @Query("DELETE FROM shipments WHERE driverId IS NOT NULL AND driverId NOT IN (:activeIds)")
    suspend fun deleteShipmentsForDeletedDrivers(activeIds: List<String>)

    @Query("DELETE FROM shipments WHERE driverId IS NOT NULL")
    suspend fun deleteAllDriverShipments()

    @Query("DELETE FROM shipments WHERE id NOT IN (:activeIds)")
    suspend fun deleteShipmentsNotIn(activeIds: List<String>)

    @Query("DELETE FROM shipments")
    suspend fun deleteAllShipments()

    @Update
    suspend fun updateUser(user: UserEntity)

    // Shipments
    @Query("SELECT * FROM shipments ORDER BY updatedAt DESC")
    fun observeAllShipments(): Flow<List<ShipmentEntity>>

    @Query("SELECT * FROM shipments WHERE id = :id LIMIT 1")
    suspend fun getShipmentById(id: String): ShipmentEntity?

    @Query("SELECT * FROM shipments WHERE code = :code LIMIT 1")
    suspend fun getShipmentByCode(code: String): ShipmentEntity?

    @Query("SELECT COUNT(*) FROM shipments")
    suspend fun getShipmentCount(): Int

    @Query("SELECT * FROM shipments WHERE syncPending = 1")
    suspend fun getPendingSyncShipments(): List<ShipmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShipment(shipment: ShipmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShipments(shipments: List<ShipmentEntity>)

    @Update
    suspend fun updateShipment(shipment: ShipmentEntity)

    // Shipment Events
    @Query("SELECT * FROM shipment_events ORDER BY timestampMs ASC")
    fun observeAllEvents(): Flow<List<ShipmentEventEntity>>

    @Query("SELECT * FROM shipment_events WHERE shipmentId = :shipmentId ORDER BY timestampMs ASC")
    fun observeEventsForShipment(shipmentId: String): Flow<List<ShipmentEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: ShipmentEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<ShipmentEventEntity>)

    @Query("DELETE FROM shipment_events WHERE shipmentId = :shipmentId AND type IN ('arriving', 'arrived')")
    suspend fun deleteArrivedEvents(shipmentId: String)

    // Proof of Delivery
    @Query("SELECT * FROM pod_records")
    fun observeAllPodRecords(): Flow<List<PodRecordEntity>>

    @Query("SELECT * FROM pod_records WHERE shipmentId = :shipmentId LIMIT 1")
    suspend fun getPodRecord(shipmentId: String): PodRecordEntity?

    @Query("SELECT * FROM pod_records WHERE syncPending = 1")
    suspend fun getPendingSyncPods(): List<PodRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPodRecord(pod: PodRecordEntity)

    // Telemetry
    @Query("SELECT * FROM telemetry_logs WHERE syncPending = 1 ORDER BY recordedAtMs ASC LIMIT 50")
    suspend fun getPendingTelemetry(): List<TelemetryLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTelemetry(log: TelemetryLogEntity)

    @Query("UPDATE telemetry_logs SET syncPending = 0 WHERE id IN (:ids)")
    suspend fun markTelemetrySynced(ids: List<Long>)

    // Operational Alerts
    @Query("SELECT * FROM operational_alerts ORDER BY isResolved ASC, createdAtMs DESC")
    fun observeAlerts(): Flow<List<AlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlert(alert: AlertEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlerts(alerts: List<AlertEntity>)

    @Query("UPDATE operational_alerts SET isResolved = 1 WHERE id = :alertId")
    suspend fun resolveAlert(alertId: String)

    @Query("DELETE FROM users WHERE email != 'jishnupg2005@gmail.com' AND name != 'Jishnu' AND phone NOT IN ('8590731979', '9876543210')")
    suspend fun deleteLegacyDemoUsers()

    @Query("DELETE FROM shipments WHERE driverName IN ('Rahul Nair', 'Anand Kumar') OR id IN ('SHP-2026-003', 'SHP-2026-002') OR code IN ('002', '003') OR id LIKE 'TRIP-%'")
    suspend fun deleteLegacyDemoShipments()

    // Dynamic Hubs & Locations
    @Query("SELECT * FROM hubs WHERE isActive = 1 ORDER BY name ASC")
    fun observeAllHubs(): Flow<List<HubEntity>>

    @Query("SELECT * FROM hubs WHERE isActive = 1 ORDER BY name ASC")
    suspend fun getAllHubs(): List<HubEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHubs(hubs: List<HubEntity>)

    @Query("SELECT COUNT(*) FROM hubs")
    suspend fun getHubCount(): Int

}
