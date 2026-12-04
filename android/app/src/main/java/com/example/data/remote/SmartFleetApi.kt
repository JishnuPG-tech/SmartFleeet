package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RemoteShipmentDto(
    val id: String,
    val origin: String,
    val destination: String,
    @Json(name = "goods_type") val goodsType: String = "General Freight",
    @Json(name = "weight_tons") val weightTons: Double = 0.0,
    @Json(name = "distance_km") val distanceKm: Double = 0.0,
    val status: String = "created",
    @Json(name = "pickup_address") val pickupAddress: String? = null,
    @Json(name = "drop_address") val dropAddress: String? = null,
    @Json(name = "assigned_driver_id") val assignedDriverId: String? = null,
    @Json(name = "assigned_driver_name") val assignedDriverName: String? = null,
    @Json(name = "assigned_driver_phone") val assignedDriverPhone: String? = null,
    @Json(name = "assigned_vehicle_reg") val assignedVehicleReg: String? = null,
    @Json(name = "current_milestone") val currentMilestone: String = "created",
)

@JsonClass(generateAdapter = true)
data class RemoteShipmentStatusPatch(
    val status: String,
    @Json(name = "current_milestone") val currentMilestone: String,
)

@JsonClass(generateAdapter = true)
data class RemotePodPayload(
    @Json(name = "shipment_id") val shipmentId: String,
    @Json(name = "receiver_name") val receiverName: String,
    @Json(name = "receiver_otp") val receiverOtp: String? = null,
    @Json(name = "signature_url") val signatureUrl: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteLocationPingPayload(
    @Json(name = "shipment_id") val shipmentId: String,
    val lat: Double,
    val lng: Double,
    @Json(name = "speed_kmh") val speedKmh: Double = 0.0,
    val bearing: Double = 0.0,
    val accuracy: Double = 5.0,
)

@JsonClass(generateAdapter = true)
data class RemoteNotificationPayload(
    @Json(name = "shipment_id") val shipmentId: String,
    val title: String,
    val message: String,
    val type: String = "dispatch",
)

/**
 * Direct Supabase PostgREST API client matching live database schema.
 */
@JsonClass(generateAdapter = true)
data class RemoteUserStatusPatch(
    val status: String,
)

@JsonClass(generateAdapter = true)
data class RemoteDriverStatusPatch(
    val status: String,
    val availability: String,
)

@JsonClass(generateAdapter = true)
data class RemoteNotificationDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "target_role") val targetRole: String? = null,
    @Json(name = "shipment_id") val shipmentId: String? = null,
    val title: String,
    val message: String,
    val type: String = "dispatch",
    val read: Boolean = false,
)

interface SupabaseRestApi {
    @GET("rest/v1/users?select=*")
    suspend fun fetchUsers(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
    ): Response<List<RemoteUserDto>>

    @GET("rest/v1/shipments?select=*")
    suspend fun fetchShipments(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
    ): Response<List<RemoteShipmentDto>>

    @POST("rest/v1/shipments")
    suspend fun upsertShipment(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body shipment: RemoteShipmentDto,
    ): Response<Unit>

    @PATCH("rest/v1/shipments")
    suspend fun patchShipmentStatus(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body patch: RemoteShipmentStatusPatch,
    ): Response<Unit>

    @POST("rest/v1/proof_of_delivery")
    suspend fun insertPod(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body payload: RemotePodPayload,
    ): Response<Unit>

    @POST("rest/v1/location_pings")
    suspend fun insertLocationPing(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: RemoteLocationPingPayload,
    ): Response<Unit>

    @PATCH("rest/v1/users")
    suspend fun patchUserStatus(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("phone") phoneFilter: String,
        @Body patch: RemoteUserStatusPatch,
    ): Response<Unit>

    @PATCH("rest/v1/drivers")
    suspend fun patchDriverStatus(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("phone") phoneFilter: String,
        @Body patch: RemoteDriverStatusPatch,
    ): Response<Unit>

    @GET("rest/v1/notifications?read=eq.false&order=created_at.desc&limit=15")
    suspend fun fetchUnreadNotifications(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
    ): Response<List<RemoteNotificationDto>>

    @PATCH("rest/v1/notifications")
    suspend fun markNotificationRead(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body patch: Map<String, Boolean>,
    ): Response<Unit>

    @POST("rest/v1/notifications")
    suspend fun insertNotification(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: RemoteNotificationPayload,
    ): Response<Unit>
}

enum class SyncBackendMode {
    SUPABASE_DIRECT,
    OFFLINE_LOCAL,
}

@JsonClass(generateAdapter = true)
data class RemoteLoginRequest(
    val email: String? = null,
    val phone: String? = null,
    val password: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteUserDto(
    val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val role: String,
    val plate: String? = null,
    val license: String? = null,
    val status: String = "active",
)

@JsonClass(generateAdapter = true)
data class RemoteAuthResponse(
    val accessToken: String? = null,
    val user: RemoteUserDto? = null,
    val userId: String? = null,
    val status: String? = null,
    val error: Boolean? = null,
    val message: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteRegisterDriverRequest(
    val fullName: String,
    val phone: String,
    val password: String,
    val vehicleReg: String,
    val licenceNo: String,
)

@JsonClass(generateAdapter = true)
data class RemoteDriverDto(
    @Json(name = "user_id") val userId: String,
    val name: String,
    val phone: String,
    @Json(name = "vehicle_plate") val vehiclePlate: String? = null,
    @Json(name = "license_no") val licenseNo: String? = null,
    val status: String = "pending_verification",
    val availability: String? = "available",
)

@JsonClass(generateAdapter = true)
data class RemoteActionResponse(
    val success: Boolean? = null,
    val message: String? = null,
    val error: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteDeviceTokenRequest(
    val installationId: String,
    val token: String,
    val platform: String = "android",
)

@JsonClass(generateAdapter = true)
data class RemoteAvailabilityResponse(
    val phoneExists: Boolean = false,
    val plateExists: Boolean = false,
    val licenseExists: Boolean = false,
)

interface SmartFleetEdgeApi {
    @GET("auth/check-availability")
    suspend fun checkAvailability(
        @Query("phone") phone: String? = null,
        @Query("plate") plate: String? = null,
        @Query("license") license: String? = null,
    ): Response<RemoteAvailabilityResponse>
    @POST("auth/login")
    suspend fun adminLogin(
        @Body req: RemoteLoginRequest,
    ): Response<RemoteAuthResponse>

    @POST("auth/driver/login")
    suspend fun driverLogin(
        @Body req: RemoteLoginRequest,
    ): Response<RemoteAuthResponse>

    @POST("auth/driver/register")
    suspend fun registerDriver(
        @Body req: RemoteRegisterDriverRequest,
    ): Response<RemoteAuthResponse>

    @POST("auth/device-token")
    suspend fun registerDeviceToken(
        @Header("Authorization") bearer: String,
        @Body req: RemoteDeviceTokenRequest,
    ): Response<RemoteActionResponse>

    @GET("admin/drivers/pending")
    suspend fun getPendingDrivers(
        @Header("Authorization") bearer: String,
    ): Response<List<RemoteDriverDto>>

    @GET("admin/drivers")
    suspend fun getAllDrivers(
        @Header("Authorization") bearer: String,
    ): Response<List<RemoteDriverDto>>

    @POST("admin/drivers/{id}/approve")
    suspend fun approveDriver(
        @Header("Authorization") bearer: String,
        @Path("id") userId: String,
    ): Response<RemoteActionResponse>

    @POST("admin/drivers/{id}/reject")
    suspend fun rejectDriver(
        @Header("Authorization") bearer: String,
        @Path("id") userId: String,
    ): Response<RemoteActionResponse>
}

object RemoteClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (com.example.BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
                redactHeader("Authorization")
                redactHeader("apikey")
            },
        )
        .build()

    fun detectBackendMode(): SyncBackendMode {
        val supaUrl = BuildConfig.SUPABASE_URL.trim()
        val supaKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (supaUrl.startsWith("https://") &&
            !supaUrl.contains("your-project.supabase.co") &&
            supaKey.isNotEmpty() &&
            supaKey != "YOUR_SUPABASE_ANON_KEY"
        ) {
            return SyncBackendMode.SUPABASE_DIRECT
        }
        return SyncBackendMode.OFFLINE_LOCAL
    }

    fun createEdgeApi(): SmartFleetEdgeApi? {
        val supa = BuildConfig.SUPABASE_URL.trim()
        val raw = BuildConfig.NEXTJS_API_URL.trim().ifBlank {
            if (supa.startsWith("https://")) "$supa/functions/v1/api/" else ""
        }
        if (!raw.startsWith("https://")) return null
        val baseUrl = if (raw.endsWith("/")) raw else "$raw/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SmartFleetEdgeApi::class.java)
    }

    fun createSupabaseApi(): SupabaseRestApi? {
        val raw = BuildConfig.SUPABASE_URL.trim()
        if (!raw.startsWith("https://") || raw.contains("your-project.supabase.co")) return null
        val baseUrl = if (raw.endsWith("/")) raw else "${raw}/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseRestApi::class.java)
    }
}
