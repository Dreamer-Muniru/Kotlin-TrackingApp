package com.example.pin_tracker.data.model

import com.google.firebase.firestore.PropertyName

/**
 * Location data model for Firestore
 * Used to store location updates that can be queried by phone number
 */
data class LocationData(
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("phone_number")
    @set:PropertyName("phone_number")
    var phoneNumber: String = "",

    @get:PropertyName("normalized_phone")
    @set:PropertyName("normalized_phone")
    var normalizedPhone: String = "",

    @get:PropertyName("latitude")
    @set:PropertyName("latitude")
    var latitude: Double = 0.0,

    @get:PropertyName("longitude")
    @set:PropertyName("longitude")
    var longitude: Double = 0.0,

    @get:PropertyName("timestamp")
    @set:PropertyName("timestamp")
    var timestamp: Long = System.currentTimeMillis(),

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = System.currentTimeMillis()
) {
    constructor() : this(
        id = "",
        phoneNumber = "",
        normalizedPhone = "",
        latitude = 0.0,
        longitude = 0.0,
        timestamp = System.currentTimeMillis(),
        createdAt = System.currentTimeMillis()
    )
}

