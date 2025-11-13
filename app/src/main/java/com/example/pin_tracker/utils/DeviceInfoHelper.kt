package com.example.pin_tracker.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.pin_tracker.data.model.Device
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

/**
 * Helper class to collect device information
 * Requires appropriate permissions to be granted
 */
class DeviceInfoHelper(private val context: Context) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    
    companion object {
        private const val TAG = "DeviceInfoHelper"
        private const val LOCATION_TIMEOUT_MS = 10000L // 10 seconds timeout
    }

    /**
     * Collects all device information
     * @return Device object with all available information
     */
    suspend fun collectDeviceInfo(userId: String): Device {
        // Get IMEI first
        val imei = getIMEI()
        val androidId = getAndroidId()
        
        // If IMEI is empty, store Android ID in IMEI field for display
        // (We'll label it properly in the display)
        val deviceIdentifier = if (imei.isNotEmpty()) {
            imei
        } else {
            androidId
        }
        
        val device = Device(
            userId = userId,
            date = System.currentTimeMillis(),
            brand = getDeviceBrand(),
            osVersion = getOSVersion(),
            model = getDeviceModel(),
            imei = deviceIdentifier, // Will contain IMEI or Android ID
            telephonyNumber = getTelephonyNumber(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        // Get GPS coordinates if permission is granted
        // Use a more reliable method with longer timeout
        Log.d(TAG, "Starting location retrieval...")
        val location = getCurrentLocationWithCallback()
        if (location != null) {
            device.latitude = location.latitude
            device.longitude = location.longitude
            Log.d(TAG, "Location set: ${device.latitude}, ${device.longitude}, accuracy: ${location.accuracy}m")
        } else {
            Log.w(TAG, "Location is null - GPS may be disabled or location services unavailable")
        }

        return device
    }

    /**
     * Gets device brand (e.g., Samsung, Google, Xiaomi)
     */
    private fun getDeviceBrand(): String {
        return Build.BRAND ?: "Unknown"
    }

    /**
     * Gets device model (e.g., SM-G991B, Pixel 7)
     */
    private fun getDeviceModel(): String {
        return Build.MODEL ?: "Unknown"
    }

    /**
     * Gets OS version (e.g., Android 13)
     */
    private fun getOSVersion(): String {
        return "Android ${Build.VERSION.RELEASE}"
    }

    /**
     * Gets IMEI if permission is granted
     * Returns IMEI if available, otherwise returns empty string
     * On Android 10+, tries all available SIM slots to get IMEI
     */
    private fun getIMEI(): String {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "READ_PHONE_STATE permission not granted for IMEI")
            return ""
        }
        
        return try {
            val telephonyManager =
                context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    // For Android 8.0+ (API 26+), use getImei()
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            // Android 10+ - try all available SIM slots
                            // First, try to get all active subscriptions to find available slots
                            try {
                                val subscriptionService = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE)
                                val subscriptionManager = subscriptionService as? SubscriptionManager
                                
                                // Try to get IMEI from all active subscription slots
                                subscriptionManager?.let { sm ->
                                    try {
                                        @Suppress("DEPRECATION")
                                        val activeSubscriptions = sm.activeSubscriptionInfoList
                                        activeSubscriptions?.forEach { info ->
                                            try {
                                                val slotIndex = info.simSlotIndex
                                                val imei = telephonyManager.getImei(slotIndex)
                                                if (!imei.isNullOrEmpty()) {
                                                    Log.d(TAG, "Got IMEI for slot $slotIndex: $imei")
                                                    return imei
                                                }
                                            } catch (e: SecurityException) {
                                                Log.w(TAG, "IMEI access denied for slot ${info.simSlotIndex}: ${e.message}")
                                            } catch (e: Exception) {
                                                Log.w(TAG, "Error getting IMEI for slot ${info.simSlotIndex}: ${e.message}")
                                            }
                                        }
                                    } catch (e: SecurityException) {
                                        Log.w(TAG, "Security exception accessing SubscriptionManager: ${e.message}")
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Error accessing SubscriptionManager: ${e.message}")
                                    }
                                }
                            } catch (e: Exception) {
                                Log.w(TAG, "Error getting SubscriptionManager: ${e.message}")
                            }
                            
                            // Try common slot indices (0, 1) even if SubscriptionManager fails
                            for (slotIndex in 0..1) {
                                try {
                                    val imei = telephonyManager.getImei(slotIndex)
                                    if (!imei.isNullOrEmpty()) {
                                        Log.d(TAG, "Got IMEI for slot $slotIndex: $imei")
                                        return imei
                                    }
                                } catch (e: SecurityException) {
                                    Log.w(TAG, "IMEI access denied for slot $slotIndex: ${e.message}")
                                } catch (e: Exception) {
                                    // Slot might not exist, continue to next
                                }
                            }
                            
                            // Try without subscription ID (for single SIM devices or as fallback)
                            try {
                                val imei = telephonyManager.imei
                                if (!imei.isNullOrEmpty()) {
                                    Log.d(TAG, "Got IMEI (no slot specified): $imei")
                                    return imei
                                }
                            } catch (e: SecurityException) {
                                Log.w(TAG, "IMEI access denied (no slot): ${e.message}")
                            } catch (e: Exception) {
                                Log.w(TAG, "Error getting IMEI (no slot): ${e.message}")
                            }
                            
                            Log.w(TAG, "IMEI not accessible - all methods tried")
                            ""
                        } else {
                            // Android 8.0-9.0
                            val imei = telephonyManager.imei
                            if (!imei.isNullOrEmpty()) {
                                Log.d(TAG, "Got IMEI: $imei")
                                imei
                            } else {
                                Log.w(TAG, "IMEI is null or empty")
                                ""
                            }
                        }
                    } catch (e: SecurityException) {
                        Log.w(TAG, "IMEI access denied: ${e.message}")
                        ""
                    } catch (e: Exception) {
                        Log.e(TAG, "Error getting IMEI: ${e.message}", e)
                        ""
                    }
                }
                else -> {
                    // For Android 7.1 and below, use deviceId
                    try {
                        @Suppress("DEPRECATION")
                        val deviceId = telephonyManager.deviceId
                        if (!deviceId.isNullOrEmpty()) {
                            Log.d(TAG, "Got Device ID: $deviceId")
                            deviceId
                        } else {
                            Log.w(TAG, "Device ID is null or empty")
                            ""
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error getting Device ID: ${e.message}", e)
                        ""
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in getIMEI: ${e.message}", e)
            ""
        }
    }
    
    /**
     * Gets Android ID as device identifier
     */
    private fun getAndroidId(): String {
        return try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Android ID: ${e.message}", e)
            ""
        }
    }

    /**
     * Gets telephony number (phone number) if permission is granted
     * Tries multiple methods including SubscriptionManager for all SIM slots
     * Returns empty string if permission is not available or number is not set
     * Note: Many carriers don't store the phone number on the SIM card
     */
    private fun getTelephonyNumber(): String {
        // Check for appropriate permission based on Android version
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ requires READ_PHONE_NUMBERS
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_NUMBERS
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 9 and below only need READ_PHONE_STATE
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED
        }
        
        if (!hasPermission) {
            Log.w(TAG, "Phone number permission not granted")
            return ""
        }
        
        return try {
            val telephonyManager =
                context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            
            // Method 1: Try to get line 1 number from TelephonyManager
            try {
                var phoneNumber = telephonyManager.line1Number
                
                // Clean up the number (remove non-digits except +)
                phoneNumber = phoneNumber?.replace("[^+\\d]".toRegex(), "")?.trim()
                
                // Check if number is valid
                if (!phoneNumber.isNullOrEmpty() && phoneNumber.length >= 7) {
                    Log.d(TAG, "Got phone number from TelephonyManager: $phoneNumber")
                    return phoneNumber
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "Security exception getting line1Number: ${e.message}")
            } catch (e: Exception) {
                Log.w(TAG, "Error getting line1Number: ${e.message}")
            }
            
            // Method 2: Try SubscriptionManager for Android 6.0+ (more reliable for multi-SIM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    val subscriptionService = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE)
                    if (subscriptionService != null) {
                        val subscriptionManager = subscriptionService as? SubscriptionManager
                        subscriptionManager?.let { sm ->
                            try {
                                // Use getActiveSubscriptionInfoList() which is the public API
                                // Available from API 22 (Android 5.1) onwards
                                @Suppress("DEPRECATION")
                                val activeSubscriptions = sm.activeSubscriptionInfoList
                                activeSubscriptions?.forEach { info ->
                                    try {
                                        val number = info.number
                                        if (!number.isNullOrEmpty() && number.length >= 7) {
                                            val cleaned = number.replace("[^+\\d]".toRegex(), "").trim()
                                            if (cleaned.length >= 7) {
                                                Log.d(TAG, "Got phone number from SubscriptionManager (slot ${info.simSlotIndex}): $cleaned")
                                                return cleaned
                                            }
                                        }
                                    } catch (e: SecurityException) {
                                        Log.w(TAG, "Security exception reading subscription info for slot ${info.simSlotIndex}: ${e.message}")
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Error reading subscription info for slot ${info.simSlotIndex}: ${e.message}")
                                    }
                                }
                            } catch (e: SecurityException) {
                                Log.w(TAG, "Security exception accessing SubscriptionManager: ${e.message}")
                            } catch (e: Exception) {
                                Log.w(TAG, "Error accessing SubscriptionManager: ${e.message}")
                            }
                        }
                    }
                } catch (e: SecurityException) {
                    Log.w(TAG, "Security exception getting SubscriptionManager service: ${e.message}")
                } catch (e: Exception) {
                    Log.w(TAG, "Error getting SubscriptionManager service: ${e.message}")
                }
            }
            
            // Method 3: For Android 10+, try using TelephonyManager with subscription ID
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val subscriptionService = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE)
                    val subscriptionManager = subscriptionService as? SubscriptionManager
                    subscriptionManager?.let { sm ->
                        try {
                            @Suppress("DEPRECATION")
                            val activeSubscriptions = sm.activeSubscriptionInfoList
                            activeSubscriptions?.forEach { info ->
                                try {
                                    // Try to create TelephonyManager for specific subscription
                                    val subscriptionId = info.subscriptionId
                                    
                                    // Try creating TelephonyManager with subscription ID
                                    try {
                                        val tmForSub = telephonyManager.createForSubscriptionId(subscriptionId)
                                        val number = tmForSub.line1Number
                                        if (!number.isNullOrEmpty() && number.length >= 7) {
                                            val cleaned = number.replace("[^+\\d]".toRegex(), "").trim()
                                            if (cleaned.length >= 7) {
                                                Log.d(TAG, "Got phone number from TelephonyManager for subscription $subscriptionId: $cleaned")
                                                return cleaned
                                            }
                                        }
                                    } catch (e: SecurityException) {
                                        Log.w(TAG, "Security exception getting number for subscription $subscriptionId: ${e.message}")
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Error getting number for subscription $subscriptionId: ${e.message}")
                                    }
                                } catch (e: Exception) {
                                    Log.w(TAG, "Error processing subscription: ${e.message}")
                                }
                            }
                        } catch (e: SecurityException) {
                            Log.w(TAG, "Security exception accessing subscriptions: ${e.message}")
                        } catch (e: Exception) {
                            Log.w(TAG, "Error accessing subscriptions: ${e.message}")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error in subscription-based method: ${e.message}")
                }
            }
            
            Log.w(TAG, "Phone number not available from SIM card (carrier may not store it)")
            ""
        } catch (e: SecurityException) {
            Log.w(TAG, "Phone number access denied: ${e.message}")
            ""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting telephony number: ${e.message}", e)
            ""
        }
    }

    /**
     * Gets current GPS location - uses multiple methods for reliability
     * Returns null if permission is not available or location cannot be retrieved
     */
    private suspend fun getCurrentLocationWithCallback(): Location? {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        if (!hasFineLocation && !hasCoarseLocation) {
            Log.w(TAG, "Location permissions not granted")
            return null
        }
        
        // Check if location services are enabled
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val isLocationEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        
        if (!isLocationEnabled) {
            Log.w(TAG, "Location services are disabled. Please enable GPS/Location in device settings.")
        }
        
        return try {
            Log.d(TAG, "Attempting to get location...")
            
            // Method 1: Try getCurrentLocation() - most reliable for fresh location
            try {
                val locationRequest = LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    5000L
                ).apply {
                    setMaxUpdateDelayMillis(10000)
                    setWaitForAccurateLocation(true)
                }.build()
                
                Log.d(TAG, "Requesting current location with getCurrentLocation()...")
                val currentLocation = fusedLocationClient.getCurrentLocation(
                    locationRequest.priority,
                    null
                ).await()
                
                if (currentLocation != null) {
                    Log.d(TAG, "Got current location: ${currentLocation.latitude}, ${currentLocation.longitude}, accuracy: ${currentLocation.accuracy}m")
                    return currentLocation
                } else {
                    Log.w(TAG, "getCurrentLocation() returned null")
                }
            } catch (e: Exception) {
                Log.w(TAG, "getCurrentLocation() failed: ${e.message}")
            }
            
            // Method 2: Try location callbacks
            Log.d(TAG, "Trying location callbacks...")
            var location = requestLocationUpdates()
            
            if (location != null) {
                Log.d(TAG, "Got location from callbacks: ${location.latitude}, ${location.longitude}")
                return location
            }
            
            // Method 3: Fallback to last known location (even if old)
            Log.d(TAG, "Trying last known location as fallback...")
            location = fusedLocationClient.lastLocation.await()
            
            if (location != null) {
                val ageMinutes = (System.currentTimeMillis() - location.time) / 60000
                Log.d(TAG, "Got last known location (age: ${ageMinutes} minutes): ${location.latitude}, ${location.longitude}")
                return location
            } else {
                Log.w(TAG, "All location methods failed - location is null")
            }
            
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error in getCurrentLocationWithCallback: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Requests location updates using location callbacks
     * Used as fallback if getCurrentLocation() fails
     */
    private suspend fun requestLocationUpdates(): Location? {
        var locationCallback: LocationCallback? = null
        return try {
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                1000L // Update interval
            ).apply {
                setMaxUpdateDelayMillis(5000)
                setWaitForAccurateLocation(false) // Don't wait too long
                setMinUpdateIntervalMillis(1000)
            }.build()
            
            var receivedLocation: Location? = null
            locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    try {
                        result.lastLocation?.let {
                            receivedLocation = it
                            Log.d(TAG, "Received location update: ${it.latitude}, ${it.longitude}, accuracy: ${it.accuracy}m")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in location callback: ${e.message}", e)
                    }
                }
            }
            
            // Request location updates - use main looper for callbacks
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                android.os.Looper.getMainLooper()
            )
            
            // Wait for location with timeout
            val timeout = 20000L // 20 seconds
            val startTime = System.currentTimeMillis()
            
            while (receivedLocation == null && (System.currentTimeMillis() - startTime < timeout)) {
                delay(500) // Check every 500ms
            }
            
            // Stop location updates (always cleanup)
            try {
                locationCallback?.let {
                    fusedLocationClient.removeLocationUpdates(it)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error removing location updates: ${e.message}")
            }
            
            if (receivedLocation != null) {
                Log.d(TAG, "Successfully got location from callbacks: ${receivedLocation!!.latitude}, ${receivedLocation!!.longitude}")
            } else {
                Log.w(TAG, "Location callback timeout - no location received within $timeout ms")
            }
            
            receivedLocation
        } catch (e: SecurityException) {
            Log.e(TAG, "Security exception requesting location: ${e.message}", e)
            // Cleanup on error
            try {
                locationCallback?.let {
                    fusedLocationClient.removeLocationUpdates(it)
                }
            } catch (cleanupError: Exception) {
                Log.w(TAG, "Error cleaning up location updates: ${cleanupError.message}")
            }
            null
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Illegal state exception requesting location: ${e.message}", e)
            // Cleanup on error
            try {
                locationCallback?.let {
                    fusedLocationClient.removeLocationUpdates(it)
                }
            } catch (cleanupError: Exception) {
                Log.w(TAG, "Error cleaning up location updates: ${cleanupError.message}")
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting location updates: ${e.message}", e)
            // Cleanup on error
            try {
                locationCallback?.let {
                    fusedLocationClient.removeLocationUpdates(it)
                }
            } catch (cleanupError: Exception) {
                Log.w(TAG, "Error cleaning up location updates: ${cleanupError.message}")
            }
            null
        }
    }
}

