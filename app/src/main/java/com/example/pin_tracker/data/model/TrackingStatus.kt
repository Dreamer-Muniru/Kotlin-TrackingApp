package com.example.pin_tracker.data.model

/**
 * Model for tracking status from backend API
 */
data class TrackingStatus(
    val isTracking: Boolean,
    val phoneNumber: String? = null
)

/**
 * Model for location update request to backend
 */
data class LocationUpdateRequest(
    val phoneNumber: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Model for tracking status response from backend
 */
data class TrackingStatusResponse(
    val isTracking: Boolean,
    val message: String? = null
)

