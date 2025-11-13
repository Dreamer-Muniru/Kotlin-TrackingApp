package com.example.pin_tracker.data.model

import com.google.firebase.firestore.PropertyName

/**
 * User model for Firebase Firestore
 * Represents a registered user in the system
 */
data class User(
    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("phone_number")
    @set:PropertyName("phone_number")
    var phoneNumber: String = "",

    @get:PropertyName("normalized_phone")
    @set:PropertyName("normalized_phone")
    var normalizedPhone: String = "", // Normalized format: +233XXXXXXXXX

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = System.currentTimeMillis(),

    @get:PropertyName("updated_at")
    @set:PropertyName("updated_at")
    var updatedAt: Long = System.currentTimeMillis(),

    @get:PropertyName("is_active")
    @set:PropertyName("is_active")
    var isActive: Boolean = true
) {
    constructor() : this(
        id = "",
        phoneNumber = "",
        normalizedPhone = "",
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
        isActive = true
    )
}

