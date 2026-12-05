package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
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
    @Json(name = "recipient_phone") val recipientPhone: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteShipmentDraft(
    val id: String,
    val origin: String,
    val destination: String,
    @Json(name = "goods_type") val goodsType: String,
    @Json(name = "weight_tons") val weightTons: Double,
    @Json(name = "distance_km") val distanceKm: Double,
    val status: String,
    @Json(name = "pickup_address") val pickupAddress: String,
    @Json(name = "drop_address") val dropAddress: String,
    @Json(name = "assigned_driver_id") val assignedDriverId: String?,
    @Json(name = "assigned_vehicle_reg") val assignedVehicleReg: String?,
    @Json(name = "recipient_phone") val recipientPhone: String?,
)

@JsonClass(generateAdapter = true)
data class RemotePodPayload(
    val shipmentId: String,
    val receiverName: String,
    val otp: String,
    val signatureUrl: String? = null,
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
    val shipmentId: String?,
    val title: String,
    val message: String,
    val type: String = "dispatch",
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

enum class SyncBackendMode {
    EDGE_API,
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
data class RemoteMilestoneRequest(
    val milestone: String,
)

@JsonClass(generateAdapter = true)
data class RemoteAssignmentRequest(
    val driverId: String,
    val vehiclePlate: String,
)

@JsonClass(generateAdapter = true)
data class RemoteCancelShipmentRequest(
    val reason: String,
)

@JsonClass(generateAdapter = true)
data class RemoteSosPayload(
    val shipmentId: String?,
    val lat: Double?,
    val lng: Double?,
)

@JsonClass(generateAdapter = true)
data class RemoteDeviceTokenRequest(
    val installationId: String,
    val token: String,
    val platform: String = "android",
    val userId: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteAvailabilityResponse(
    val phoneExists: Boolean = false,
    val plateExists: Boolean = false,
    val licenseExists: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class RemoteDriverStatusDto(
    val id: String,
    val name: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val status: String? = "pending",
    val plate: String? = null,
    val license: String? = null,
)

interface SmartFleetEdgeApi {
    @GET("auth/driver-status")
    suspend fun getDriverStatus(
        @Query("userId") userId: String? = null,
        @Query("phone") phone: String? = null,
    ): Response<RemoteDriverStatusDto>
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

    @GET("shipments")
    suspend fun fetchShipments(): Response<List<RemoteShipmentDto>>

    @POST("shipments")
    suspend fun createShipment(
        @Body shipment: RemoteShipmentDraft,
    ): Response<RemoteActionResponse>

    @POST("driver/trips/{id}/milestone")
    suspend fun updateMilestone(
        @Path("id") shipmentId: String,
        @Body request: RemoteMilestoneRequest,
    ): Response<RemoteActionResponse>

    @POST("shipments/{id}/assign")
    suspend fun assignShipment(
        @Path("id") shipmentId: String,
        @Body request: RemoteAssignmentRequest,
    ): Response<RemoteActionResponse>

    @POST("shipments/{id}/cancel")
    suspend fun cancelShipment(
        @Path("id") shipmentId: String,
        @Body request: RemoteCancelShipmentRequest,
    ): Response<RemoteActionResponse>

    @POST("tracking/pings")
    suspend fun insertLocationPing(
        @Body payload: RemoteLocationPingPayload,
    ): Response<RemoteActionResponse>

    @POST("shipments/{id}/pod/request-otp")
    suspend fun requestPodOtp(
        @Path("id") shipmentId: String,
    ): Response<RemoteActionResponse>

    @POST("proof_of_delivery")
    suspend fun submitPod(
        @Body payload: RemotePodPayload,
    ): Response<RemoteActionResponse>

    @POST("driver/sos")
    suspend fun sendSos(
        @Body payload: RemoteSosPayload,
    ): Response<RemoteActionResponse>

    @GET("notifications?unread=true")
    suspend fun fetchUnreadNotifications(): Response<List<RemoteNotificationDto>>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") notificationId: String,
    ): Response<RemoteActionResponse>

    @POST("auth/device-token")
    suspend fun registerDeviceToken(
        @Body req: RemoteDeviceTokenRequest,
    ): Response<RemoteActionResponse>

    @GET("admin/drivers/pending")
    suspend fun getPendingDrivers(): Response<List<RemoteDriverDto>>

    @GET("admin/drivers")
    suspend fun getAllDrivers(): Response<List<RemoteDriverDto>>

    @POST("admin/drivers/{id}/approve")
    suspend fun approveDriver(
        @Path("id") userId: String,
    ): Response<RemoteActionResponse>

    @POST("admin/drivers/{id}/reject")
    suspend fun rejectDriver(
        @Path("id") userId: String,
    ): Response<RemoteActionResponse>
}

object RemoteClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun okHttp(tokenProvider: () -> String?): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(AuthTokenInterceptor(tokenProvider))
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (com.example.BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
                    redactHeader("Authorization")
                    redactHeader("apikey")
                },
            )
            .build()

    fun detectBackendMode(): SyncBackendMode {
        return if (edgeBaseUrl() != null) SyncBackendMode.EDGE_API else SyncBackendMode.OFFLINE_LOCAL
    }

    fun createEdgeApi(tokenProvider: () -> String? = { null }): SmartFleetEdgeApi? {
        val baseUrl = edgeBaseUrl() ?: return null
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp(tokenProvider))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SmartFleetEdgeApi::class.java)
    }

    private fun edgeBaseUrl(): String? {
        val supa = BuildConfig.SUPABASE_URL.trim()
        val raw = BuildConfig.NEXTJS_API_URL.trim().ifBlank {
            if (supa.startsWith("https://") && !supa.contains("your-project.supabase.co")) {
                "$supa/functions/v1/api/"
            } else {
                ""
            }
        }
        if (!raw.startsWith("https://") || raw.contains("your-project.supabase.co")) return null
        return if (raw.endsWith("/")) raw else "$raw/"
    }
}

private class AuthTokenInterceptor(
    private val tokenProvider: () -> String?,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val isPublic = path.endsWith("/auth/login") ||
            path.endsWith("/auth/admin/login") ||
            path.endsWith("/auth/driver/login") ||
            path.endsWith("/auth/driver/login-pin") ||
            path.endsWith("/auth/driver/register") ||
            path.endsWith("/auth/driver-status") ||
            path.endsWith("/auth/check-availability") ||
            path.endsWith("/app/version") ||
            path.endsWith("/releases/latest") ||
            path.endsWith("/health")
        if (isPublic) return chain.proceed(request)

        val token = tokenProvider()?.takeIf(String::isNotBlank)
        if (token.isNullOrBlank()) {
            return chain.proceed(request)
        }
        return chain.proceed(
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build(),
        )
    }
}
