package com.example.pin_tracker.data.repository

import com.example.pin_tracker.data.model.Device
import com.example.pin_tracker.data.model.LocationData
import com.example.pin_tracker.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Repository for managing User and Device data in Firebase Firestore
 */
class UserRepository {
    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection("users")
    private val devicesCollection = db.collection("devices")
    private val locationsCollection = db.collection("locations")

    /**
     * Creates a new user in Firestore
     * @param user The user object to create
     * @return The created user with generated ID
     */
    suspend fun createUser(user: User): Result<User> {
        return try {
            val docRef = usersCollection.document()
            val userWithId = user.copy(id = docRef.id)
            docRef.set(userWithId).await()
            Result.success(userWithId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates an existing user in Firestore
     * @param user The user object to update (must have an ID)
     * @return The updated user
     */
    suspend fun updateUser(user: User): Result<User> {
        return try {
            if (user.id.isEmpty()) {
                return Result.failure(IllegalArgumentException("User ID is required for update"))
            }
            val userWithUpdatedTime = user.copy(updatedAt = System.currentTimeMillis())
            usersCollection.document(user.id)
                .set(userWithUpdatedTime, SetOptions.merge())
                .await()
            Result.success(userWithUpdatedTime)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks if a user with the given normalized phone number already exists
     * @param normalizedPhone The normalized phone number to check
     * @return The existing user if found, null otherwise
     */
    suspend fun getUserByPhone(normalizedPhone: String): Result<User?> {
        return try {
            val querySnapshot = usersCollection
                .whereEqualTo("normalized_phone", normalizedPhone)
                .limit(1)
                .get()
                .await()

            val user = if (querySnapshot.isEmpty) {
                null
            } else {
                querySnapshot.documents[0].toObject(User::class.java)
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Creates or updates a device for a user
     * @param device The device object to save
     * @return The saved device with generated ID if new
     */
    suspend fun saveDevice(device: Device): Result<Device> {
        return try {
            // Check if device already exists for this user
            val existingDeviceQuery = devicesCollection
                .whereEqualTo("user_id", device.userId)
                .limit(1)
                .get()
                .await()

            if (existingDeviceQuery.isEmpty) {
                // Create new device
                val docRef = devicesCollection.document()
                val deviceWithId = device.copy(id = docRef.id)
                docRef.set(deviceWithId).await()
                Result.success(deviceWithId)
            } else {
                // Update existing device
                val docId = existingDeviceQuery.documents[0].id
                val deviceWithId = device.copy(id = docId, updatedAt = System.currentTimeMillis())
                devicesCollection.document(docId)
                    .set(deviceWithId, SetOptions.merge())
                    .await()
                Result.success(deviceWithId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Gets the device for a specific user
     * @param userId The user ID
     * @return The device if found, null otherwise
     */
    suspend fun getDeviceByUserId(userId: String): Result<Device?> {
        return try {
            val querySnapshot = devicesCollection
                .whereEqualTo("user_id", userId)
                .limit(1)
                .get()
                .await()

            val device = if (querySnapshot.isEmpty) {
                null
            } else {
                querySnapshot.documents[0].toObject(Device::class.java)
            }
            Result.success(device)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Saves location data for a phone number
     * This allows the admin dashboard to query locations by phone number
     * @param phoneNumber The phone number
     * @param normalizedPhone The normalized phone number
     * @param latitude Latitude coordinate
     * @param longitude Longitude coordinate
     * @return Result of the operation
     */
    suspend fun saveLocationData(
        phoneNumber: String,
        normalizedPhone: String,
        latitude: Double,
        longitude: Double
    ): Result<LocationData> {
        return try {
            // Check if location data already exists for this phone number
            val existingLocationQuery = locationsCollection
                .whereEqualTo("normalized_phone", normalizedPhone)
                .limit(1)
                .get()
                .await()

            val locationData = LocationData(
                phoneNumber = phoneNumber,
                normalizedPhone = normalizedPhone,
                latitude = latitude,
                longitude = longitude,
                timestamp = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis()
            )

            if (existingLocationQuery.isEmpty) {
                // Create new location document
                val docRef = locationsCollection.document()
                val locationWithId = locationData.copy(id = docRef.id)
                docRef.set(locationWithId).await()
                Result.success(locationWithId)
            } else {
                // Update existing location document
                val docId = existingLocationQuery.documents[0].id
                val locationWithId = locationData.copy(id = docId)
                locationsCollection.document(docId)
                    .set(locationWithId, SetOptions.merge())
                    .await()
                Result.success(locationWithId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Gets the latest location data for a phone number
     * @param normalizedPhone The normalized phone number
     * @return The location data if found, null otherwise
     */
    suspend fun getLocationByPhone(normalizedPhone: String): Result<LocationData?> {
        return try {
            val querySnapshot = locationsCollection
                .whereEqualTo("normalized_phone", normalizedPhone)
                .limit(1)
                .get()
                .await()

            val location = if (querySnapshot.isEmpty) {
                null
            } else {
                querySnapshot.documents[0].toObject(LocationData::class.java)
            }
            Result.success(location)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

