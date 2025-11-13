package com.example.pin_tracker.data.model

import com.google.firebase.firestore.PropertyName

/**
 * Device model for Firebase Firestore
 * Represents device information associated with a user
 */
data class Device(
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("user_id")
    @set:PropertyName("user_id")
    var userId: String = "",

    @get:PropertyName("latitude")
    @set:PropertyName("latitude")
    var latitude: Double = 0.0,

    @get:PropertyName("longitude")
    @set:PropertyName("longitude")
    var longitude: Double = 0.0,

    @get:PropertyName("date")
    @set:PropertyName("date")
    var date: Long = System.currentTimeMillis(),

    @get:PropertyName("brand")
    @set:PropertyName("brand")
    var brand: String = "",

    @get:PropertyName("os_version")
    @set:PropertyName("os_version")
    var osVersion: String = "",

    @get:PropertyName("model")
    @set:PropertyName("model")
    var model: String = "",

    @get:PropertyName("imei")
    @set:PropertyName("imei")
    var imei: String = "",

    @get:PropertyName("telephony_number")
    @set:PropertyName("telephony_number")
    var telephonyNumber: String = "",

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = System.currentTimeMillis(),

    @get:PropertyName("updated_at")
    @set:PropertyName("updated_at")
    var updatedAt: Long = System.currentTimeMillis()
) {
    constructor() : this(
        id = "",
        userId = "",
        latitude = 0.0,
        longitude = 0.0,
        date = System.currentTimeMillis(),
        brand = "",
        osVersion = "",
        model = "",
        imei = "",
        telephonyNumber = "",
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )
}

