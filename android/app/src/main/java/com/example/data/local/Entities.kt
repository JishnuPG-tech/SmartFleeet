package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.security.MessageDigest
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class KeralaHub(
    val name: String,
    val code: String,
    val lat: Double,
    val lng: Double,
)

object KeralaHubs {
    val all: List<KeralaHub> = listOf(
        KeralaHub("Kochi", "COK", 9.9312, 76.2673),
        KeralaHub("Kozhikode", "CCJ", 11.2588, 75.7804),
        KeralaHub("Thrissur", "TCR", 10.5276, 76.2144),
        KeralaHub("Kannur", "CNN", 11.8745, 75.3704),
        KeralaHub("Kollam", "QLN", 8.8932, 76.6141),
        KeralaHub("Alappuzha", "ALL", 9.4981, 76.3388),
        KeralaHub("Kottayam", "KTM", 9.5916, 76.5222),
        KeralaHub("Thiruvananthapuram", "TRV", 8.5241, 76.9366),
        KeralaHub("Palakkad", "PGT", 10.7867, 76.6548),
        KeralaHub("Kasaragod", "KGQ", 12.4996, 74.9869),
        KeralaHub("Malappuram", "MLP", 11.0510, 76.0711),
        KeralaHub("Wayanad", "WYD", 11.6854, 76.1320),
        KeralaHub("Idukki", "IDK", 9.8494, 76.9805),
        KeralaHub("Pathanamthitta", "PTA", 9.2648, 76.7870),
    )

    fun findByName(name: String): KeralaHub =
        all.firstOrNull { name.contains(it.name, ignoreCase = true) } ?: all.first()

    fun calculateRoadDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double,
    ): Int {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val straightKm = 2 * 6371.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return (straightKm * 1.25).roundToInt().coerceAtLeast(15)
    }
}

object PinHasher {
    private const val SALT = "vahan_kerala_fleet_v2"

    fun hash(phoneDigits: String, pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$SALT:${phoneDigits.filter(Char::isDigit)}:$pin"
        return digest.digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val role: String, // "admin" | "driver"
    val name: String,
    val phone: String,
    val email: String = "",
    val pinHash: String,
    val company: String = "",
    val hub: String = "",
    val vehiclePlate: String = "",
    val licenseNumber: String = "",
    val status: String, // "available" | "on_trip" | "pending" | "blocked" | "active"
    val online: Boolean = true,
    val totalTripsCompleted: Int = 0,
)

@Entity(tableName = "shipments")
data class ShipmentEntity(
    @PrimaryKey val id: String,
    val code: String,
    val originCity: String,
    val originCode: String,
    val originLat: Double,
    val originLng: Double,
    val destCity: String,
    val destCode: String,
    val destLat: Double,
    val destLng: Double,
    val cargoTitle: String,
    val weightTons: Double,
    val receiverName: String,
    val receiverPhone: String,
    val notes: String,
    val driverId: String?,
    val driverName: String?,
    val truckPlate: String?,
    val status: String, // assigned, accepted, loading, transit, arriving, delivered, declined, cancelled
    val progress: Float,
    val totalDistanceKm: Int,
    val allowanceAmount: Int,
    val isPaid: Boolean,
    val otp: String,
    val otpAttempts: Int = 0,
    val otpLocked: Boolean = false,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val lastSpeedKmh: Double = 0.0,
    val declineReason: String? = null,
    val overrideReason: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncPending: Boolean = false,
)

@Entity(tableName = "shipment_events")
data class ShipmentEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shipmentId: String,
    val type: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pod_records")
data class PodRecordEntity(
    @PrimaryKey val shipmentId: String,
    val otpCode: String,
    val photoPath: String,
    val signatureSvg: String,
    val recipientName: String,
    val verifiedAtMs: Long = System.currentTimeMillis(),
    val syncPending: Boolean = true,
)

@Entity(tableName = "telemetry_logs")
data class TelemetryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shipmentId: String,
    val truckPlate: String,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val heading: Double,
    val recordedAtMs: Long = System.currentTimeMillis(),
    val syncPending: Boolean = true,
)

@Entity(tableName = "operational_alerts")
data class AlertEntity(
    @PrimaryKey val id: String,
    val truckPlate: String,
    val shipmentId: String?,
    val severity: String, // "warning" | "critical"
    val title: String,
    val description: String,
    val isResolved: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)
