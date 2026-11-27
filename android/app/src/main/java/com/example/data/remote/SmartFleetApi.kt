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
data class RemoteTripDto(
    val id: String,
    @Json(name = "origin_city") val originCity: String,
    @Json(name = "origin_code") val originCode: String,
    @Json(name = "origin_lat") val originLat: Double,
    @Json(name = "origin_lng") val originLng: Double,
    @Json(name = "dest_city") val destCity: String,
    @Json(name = "dest_code") val destCode: String,
    @Json(name = "dest_lat") val destLat: Double,
    @Json(name = "dest_lng") val destLng: Double,
    @Json(name = "cargo_title") val cargoTitle: String,
    @Json(name = "weight_tons") val weightTons: Double,
    @Json(name = "truck_plate") val truckPlate: String?,
    @Json(name = "driver_id") val driverId: String?,
    val status: String,
    @Json(name = "total_distance_km") val totalDistanceKm: Double,
    @Json(name = "distance_done_km") val distanceDoneKm: Double,
    @Json(name = "allowance_amount") val allowanceAmount: Int,
    @Json(name = "is_paid") val isPaid: Boolean,
)

@JsonClass(generateAdapter = true)
data class RemotePodPayload(
    @Json(name = "trip_id") val tripId: String,
    @Json(name = "otp_code") val otpCode: String,
    @Json(name = "photo_url") val photoUrl: String,
    @Json(name = "signature_svg") val signatureSvg: String,
    @Json(name = "recipient_name") val recipientName: String,
)

@JsonClass(generateAdapter = true)
data class RemoteTelemetryPayload(
    @Json(name = "truck_plate") val truckPlate: String,
    @Json(name = "trip_id") val tripId: String?,
    val latitude: Double,
    val longitude: Double,
    @Json(name = "speed_kmh") val speedKmh: Double,
    val heading: Double,
)

@JsonClass(generateAdapter = true)
data class RemoteAlertPayload(
    @Json(name = "truck_plate") val truckPlate: String,
    @Json(name = "trip_id") val tripId: String?,
    val severity: String,
    val title: String,
    val description: String,
)

@JsonClass(generateAdapter = true)
data class RemoteTripStatusPatch(
    val status: String,
    @Json(name = "distance_done_km") val distanceDoneKm: Double,
)

/**
 * Retrofit contract for a deployed Next.js API backend backed by Supabase.
 */
interface NextJsFleetApi {
    @GET("trips")
    suspend fun fetchTrips(): Response<List<RemoteTripDto>>

    @POST("trips")
    suspend fun createTrip(@Body trip: RemoteTripDto): Response<Unit>

    @PATCH("trips/{id}")
    suspend fun updateTripStatus(
        @Path("id") tripId: String,
        @Body patch: RemoteTripStatusPatch,
    ): Response<Unit>

    @POST("pod")
    suspend fun submitPod(@Body payload: RemotePodPayload): Response<Unit>

    @POST("telemetry")
    suspend fun pushTelemetry(@Body payload: RemoteTelemetryPayload): Response<Unit>

    @POST("alerts")
    suspend fun pushAlert(@Body payload: RemoteAlertPayload): Response<Unit>
}

/**
 * Direct Supabase PostgREST contract matching supabase_setup.sql tables.
 */
interface SupabaseRestApi {
    @GET("rest/v1/trips?select=*")
    suspend fun fetchTrips(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
    ): Response<List<RemoteTripDto>>

    @POST("rest/v1/trips")
    suspend fun upsertTrip(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body trip: RemoteTripDto,
    ): Response<Unit>

    @PATCH("rest/v1/trips")
    suspend fun patchTripStatus(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body patch: RemoteTripStatusPatch,
    ): Response<Unit>

    @POST("rest/v1/proof_of_delivery")
    suspend fun insertPod(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body payload: RemotePodPayload,
    ): Response<Unit>

    @POST("rest/v1/telemetry_logs")
    suspend fun insertTelemetry(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: RemoteTelemetryPayload,
    ): Response<Unit>

    @POST("rest/v1/operational_alerts")
    suspend fun insertAlert(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body payload: RemoteAlertPayload,
    ): Response<Unit>
}

enum class SyncBackendMode {
    NEXTJS_API,
    SUPABASE_DIRECT,
    OFFLINE_LOCAL,
}

object RemoteClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
                redactHeader("apikey")
            },
        )
        .build()

    fun detectBackendMode(): SyncBackendMode {
        val nextUrl = BuildConfig.NEXTJS_API_URL.trim()
        if (nextUrl.startsWith("https://") && !nextUrl.contains("your-smartfleet-nextjs")) {
            return SyncBackendMode.NEXTJS_API
        }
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

    fun createNextJsApi(): NextJsFleetApi? {
        val raw = BuildConfig.NEXTJS_API_URL.trim()
        if (!raw.startsWith("https://") || raw.contains("your-smartfleet-nextjs")) return null
        val baseUrl = if (raw.endsWith("/")) raw else "$raw/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NextJsFleetApi::class.java)
    }

    fun createSupabaseApi(): SupabaseRestApi? {
        val raw = BuildConfig.SUPABASE_URL.trim()
        if (!raw.startsWith("https://") || raw.contains("your-project.supabase.co")) return null
        val baseUrl = if (raw.endsWith("/")) raw else "$raw/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseRestApi::class.java)
    }
}
