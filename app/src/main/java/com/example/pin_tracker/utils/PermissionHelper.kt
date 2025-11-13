package com.example.pin_tracker.utils

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * Permission state data class
 */
data class PermissionState(
    val locationGranted: Boolean = false,
    val phoneStateGranted: Boolean = false,
    val allGranted: Boolean = false
)

/**
 * Composable function to request and check permissions
 * Returns the permission state and a function to request permissions
 */
@Composable
fun rememberPermissionState(
    onPermissionsGranted: () -> Unit = {}
): Pair<PermissionState, () -> Unit> {
    var permissionState by remember {
        mutableStateOf(
            PermissionState(
                locationGranted = false,
                phoneStateGranted = false,
                allGranted = false
            )
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val phoneStateGranted = permissions[Manifest.permission.READ_PHONE_STATE] == true

        permissionState = PermissionState(
            locationGranted = locationGranted,
            phoneStateGranted = phoneStateGranted,
            allGranted = locationGranted && phoneStateGranted
        )

        if (permissionState.allGranted) {
            onPermissionsGranted()
        }
    }

    val requestPermissions: () -> Unit = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.READ_PHONE_STATE
            )
        )
    }

    // Check current permissions on composition
    LaunchedEffect(Unit) {
        // This will be checked in the activity context, so we'll handle it in MainActivity
    }

    return Pair(permissionState, requestPermissions)
}

/**
 * Helper function to check if permissions are granted
 */
fun checkPermissionsGranted(
    locationGranted: Boolean,
    phoneStateGranted: Boolean
): Boolean {
    return locationGranted && phoneStateGranted
}

