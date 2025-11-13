package com.example.pin_tracker.api

import com.example.pin_tracker.data.model.LocationUpdateRequest
import com.example.pin_tracker.data.model.TrackingStatusResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * API service interface for communicating with the backend tracker API
 */
interface TrackerApiService {
    /**
     * Check if tracking is active for a phone number
     * @param phoneNumber The phone number to check
     * @return Tracking status response
     */
    @GET("api/tracking/status")
    suspend fun getTrackingStatus(
        @Query("phoneNumber") phoneNumber: String
    ): Response<TrackingStatusResponse>

    /**
     * Update location for a phone number
     * @param request Location update request
     * @return Success response
     */
    @POST("api/tracking/location")
    suspend fun updateLocation(
        @Body request: LocationUpdateRequest
    ): Response<Unit>
}

