package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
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
        KeralaHub("Kozhikode", "KKD", 11.2588, 75.7804),
        KeralaHub("Thrissur", "TCR", 10.5276, 76.2144),
        KeralaHub("Kannur", "KNR", 11.8745, 75.3704),
        KeralaHub("Kollam", "KLM", 8.8932, 76.6141),
        KeralaHub("Alappuzha", "ALP", 9.4981, 76.3388),
        KeralaHub("Kottayam", "KTM", 9.5916, 76.5222),
        KeralaHub("Thiruvananthapuram", "TVM", 8.5241, 76.9366),
        KeralaHub("Palakkad", "PKD", 10.7867, 76.6548),
        KeralaHub("Kasaragod", "KGD", 12.4996, 74.9869),
        KeralaHub("Malappuram", "MLP", 11.0510, 76.0711),
        KeralaHub("Wayanad", "WYD", 11.6854, 76.1320),
        KeralaHub("Idukki", "IDK", 9.8494, 76.9805),
        KeralaHub("Pathanamthitta", "PTA", 9.2648, 76.7870),
        // Major Regional Freight Gateways
        KeralaHub("Bengaluru", "BLR", 12.9716, 77.5946),
        KeralaHub("Coimbatore", "CJB", 11.0168, 76.9558),
        KeralaHub("Chennai", "MAA", 13.0827, 80.2707),
        KeralaHub("Delhi", "DEL", 28.6139, 77.2090),
        KeralaHub("Assam", "ASM", 26.1445, 91.7362),
        KeralaHub("Mumbai", "BOM", 19.0760, 72.8777),
        KeralaHub("Mangaluru", "IXE", 12.9141, 74.8560),
        KeralaHub("Madurai", "IXM", 9.9252, 78.1198),
    )

    fun findByName(name: String, fallbackIndex: Int = 0): KeralaHub {
        val trimmed = name.trim()
        val found = all.firstOrNull { 
            trimmed.contains(it.name, ignoreCase = true) || 
            it.name.contains(trimmed, ignoreCase = true) ||
            trimmed.equals(it.code, ignoreCase = true) ||
            (it.code == "COK" && (trimmed.contains("Cochin", true) || trimmed.contains("Ernakulam", true) || trimmed.contains("Willingdon", true) || trimmed.contains("Vallarpadam", true))) ||
            (it.code == "PKD" && (trimmed.contains("Palakkad", true) || trimmed.contains("Palghat", true) || trimmed.equals("PGT", true) || trimmed.contains("Kinfra", true))) ||
            (it.code == "KKD" && (trimmed.contains("Kozhikode", true) || trimmed.contains("Calicut", true) || trimmed.equals("CCJ", true) || trimmed.equals("CLT", true) || trimmed.contains("Beypore", true))) ||
            (it.code == "TVM" && (trimmed.contains("Trivandrum", true) || trimmed.contains("Thiruvananthapuram", true) || trimmed.equals("TRV", true) || trimmed.contains("Thampanoor", true))) ||
            (it.code == "KLM" && (trimmed.contains("Kollam", true) || trimmed.contains("Quilon", true) || trimmed.equals("QLN", true))) ||
            (it.code == "ALP" && (trimmed.contains("Alappuzha", true) || trimmed.contains("Alleppey", true) || trimmed.equals("ALL", true))) ||
            (it.code == "KNR" && (trimmed.contains("Kannur", true) || trimmed.contains("Cannanore", true) || trimmed.equals("CNN", true))) ||
            (it.code == "KGD" && (trimmed.contains("Kasaragod", true) || trimmed.equals("KGQ", true))) ||
            (it.code == "BLR" && (trimmed.contains("Bengaluru", true) || trimmed.contains("Bangalore", true) || trimmed.contains("Whitefield", true) || trimmed.contains("Electronic City", true))) ||
            (it.code == "CJB" && (trimmed.contains("Coimbatore", true) || trimmed.contains("Peelamedu", true) || trimmed.contains("Kovai", true))) ||
            (it.code == "MAA" && (trimmed.contains("Chennai", true) || trimmed.contains("Madras", true) || trimmed.contains("Rajaji", true))) ||
            (it.code == "DEL" && (trimmed.contains("Delhi", true) || trimmed.contains("NCR", true))) ||
            (it.code == "ASM" && (trimmed.contains("Assam", true) || trimmed.contains("Guwahati", true) || trimmed.contains("Dispur", true))) ||
            (it.code == "BOM" && (trimmed.contains("Mumbai", true) || trimmed.contains("Bombay", true))) ||
            (it.code == "IXE" && (trimmed.contains("Mangaluru", true) || trimmed.contains("Mangalore", true))) ||
            (it.code == "IXM" && (trimmed.contains("Madurai", true)))
        }
        return found ?: all.getOrElse(fallbackIndex % all.size) { all.first() }
    }

    fun resolveCorridor(originStr: String, destStr: String): Pair<KeralaHub, KeralaHub> {
        val origin = findByName(originStr, 0)
        var dest = findByName(destStr, 1)
        if (origin.code == dest.code) {
            dest = if (origin.code == "COK") {
                all.first { it.code == "KKD" }
            } else {
                all.first { it.code == "COK" }
            }
        }
        return Pair(origin, dest)
    }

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
    private const val ITERATIONS = 210_000
    private const val KEY_LENGTH_BITS = 256

    fun hash(phoneDigits: String, pin: String): String {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val derived = derive(phoneDigits, pin, salt)
        return "pbkdf2_sha256:${encode(salt)}:${encode(derived)}"
    }

    fun verify(phoneDigits: String, pin: String, encoded: String): Boolean {
        val parts = encoded.split(":")
        if (parts.size != 3 || parts[0] != "pbkdf2_sha256") return false
        return try {
            val salt = Base64.decode(parts[1], Base64.NO_WRAP)
            val expected = Base64.decode(parts[2], Base64.NO_WRAP)
            salt.size == 16 &&
                expected.size == KEY_LENGTH_BITS / 8 &&
                MessageDigest.isEqual(expected, derive(phoneDigits, pin, salt))
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(phoneDigits: String, pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(
            "${phoneDigits.filter(Char::isDigit)}:$pin".toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH_BITS,
        )
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(value: ByteArray): String =
        Base64.encodeToString(value, Base64.NO_WRAP)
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



@Entity(tableName = "hubs")
data class HubEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameMl: String = "",
    val code: String,
    val state: String = "Kerala",
    val lat: Double,
    val lng: Double,
    val address: String = "",
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)

