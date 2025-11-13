package com.example.pin_tracker.services

import android.util.Log
import com.example.pin_tracker.api.ApiClient
import com.example.pin_tracker.data.model.LocationUpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Service to manage tracking status and location updates
 */
class TrackingService {
    private val apiService = ApiClient.trackerApiService
    private val _isTrackingActive = MutableStateFlow(false)
    val isTrackingActive: StateFlow<Boolean> = _isTrackingActive.asStateFlow()

    companion object {
        private const val TAG = "TrackingService"
        private const val POLL_INTERVAL_MS = 5000L // Poll every 5 seconds
    }

    /**
     * Check tracking status from backend
     * @param phoneNumber The phone number to check
     * @return true if tracking is active, false otherwise
     */
    suspend fun checkTrackingStatus(phoneNumber: String): Boolean {
        return try {
            val response = apiService.getTrackingStatus(phoneNumber)
            if (response.isSuccessful) {
                val status = response.body()
                val isTracking = status?.isTracking ?: false
                _isTrackingActive.value = isTracking
                Log.d(TAG, "Tracking status for $phoneNumber: $isTracking")
                isTracking
            } else {
                Log.w(TAG, "Failed to get tracking status: ${response.code()} ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking tracking status", e)
            false
        }
    }

    /**
     * Update location to backend
     * @param phoneNumber The phone number
     * @param latitude Latitude coordinate
     * @param longitude Longitude coordinate
     * @return true if update was successful
     */
    suspend fun updateLocation(
        phoneNumber: String,
        latitude: Double,
        longitude: Double
    ): Boolean {
        return try {
            val request = LocationUpdateRequest(
                phoneNumber = phoneNumber,
                latitude = latitude,
                longitude = longitude,
                timestamp = System.currentTimeMillis()
            )
            val response = apiService.updateLocation(request)
            if (response.isSuccessful) {
                Log.d(TAG, "Location updated successfully: $latitude, $longitude")
                true
            } else {
                Log.w(TAG, "Failed to update location: ${response.code()} ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating location", e)
            false
        }
    }

    /**
     * Set tracking status locally (for testing or manual control)
     */
    fun setTrackingStatus(isActive: Boolean) {
        _isTrackingActive.value = isActive
    }
}

