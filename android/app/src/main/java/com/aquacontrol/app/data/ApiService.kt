package com.aquacontrol.app.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Retrofit interface for the AquaControl backend. */
interface ApiService {

    @GET("devices")
    suspend fun listDevices(): List<Device>

    @GET("devices/{id}")
    suspend fun getDevice(@Path("id") id: String): Device

    @GET("devices/{id}/telemetry/latest")
    suspend fun latest(@Path("id") id: String): LatestTelemetry

    @GET("devices/{id}/telemetry/history")
    suspend fun history(
        @Path("id") id: String,
        @Query("metric") metric: String? = null,
        @Query("start") start: String,
        @Query("end") end: String,
        @Query("max_points") maxPoints: Int = 300,
    ): List<MetricSeries>

    @GET("devices/{id}/actuators")
    suspend fun actuators(@Path("id") id: String): List<ActuatorState>

    // --- control ---
    @POST("devices/{id}/control/light")
    suspend fun light(@Path("id") id: String, @Body body: LightCommand): CommandResult

    @POST("devices/{id}/control/filter")
    suspend fun filter(@Path("id") id: String, @Body body: FilterCommand): CommandResult

    @POST("devices/{id}/control/pump")
    suspend fun pump(@Path("id") id: String, @Body body: PumpCommand): CommandResult

    @POST("devices/{id}/control/heater")
    suspend fun heater(@Path("id") id: String, @Body body: HeaterCommand): CommandResult

    @POST("devices/{id}/control/feed")
    suspend fun feed(@Path("id") id: String, @Body body: FeedCommand): CommandResult

    // --- thresholds ---
    @GET("devices/{id}/thresholds")
    suspend fun thresholds(@Path("id") id: String): List<Threshold>

    @PUT("devices/{id}/thresholds/{metric}")
    suspend fun updateThreshold(
        @Path("id") id: String,
        @Path("metric") metric: String,
        @Body body: ThresholdUpdate,
    ): Threshold

    // --- alerts ---
    @GET("devices/{id}/alerts")
    suspend fun alerts(
        @Path("id") id: String,
        @Query("active") active: Boolean? = null,
        @Query("limit") limit: Int = 100,
    ): List<Alert>

    @POST("devices/{id}/alerts/{alertId}/resolve")
    suspend fun resolveAlert(@Path("id") id: String, @Path("alertId") alertId: Int): Alert

    // --- schedules ---
    @GET("devices/{id}/schedules/feeding")
    suspend fun feedingSchedules(@Path("id") id: String): List<FeedingSchedule>

    @POST("devices/{id}/schedules/feeding")
    suspend fun addFeeding(@Path("id") id: String, @Body body: FeedingSchedule): FeedingSchedule

    @DELETE("devices/{id}/schedules/feeding/{sid}")
    suspend fun deleteFeeding(@Path("id") id: String, @Path("sid") sid: Int)

    @GET("devices/{id}/schedules/light")
    suspend fun lightScenarios(@Path("id") id: String): List<LightScenario>

    @POST("devices/{id}/schedules/light")
    suspend fun addLight(@Path("id") id: String, @Body body: LightScenario): LightScenario

    @DELETE("devices/{id}/schedules/light/{sid}")
    suspend fun deleteLight(@Path("id") id: String, @Path("sid") sid: Int)

    // --- push ---
    @POST("push/tokens")
    suspend fun registerPush(@Body body: PushTokenIn)
}
