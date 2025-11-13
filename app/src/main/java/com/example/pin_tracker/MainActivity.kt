package com.example.pin_tracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.pin_tracker.data.model.Device
import com.example.pin_tracker.data.model.User
import com.example.pin_tracker.data.repository.UserRepository
import com.example.pin_tracker.services.TrackingService
import com.example.pin_tracker.services.UserService
import com.example.pin_tracker.ui.theme.Pin_TrackerTheme
import com.example.pin_tracker.utils.DeviceInfoHelper
import com.example.pin_tracker.utils.PhoneValidator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Pin_TrackerTheme {
                AppContent()
            }
        }
    }
}

/**
 * Main app content that handles the flow:
 * 1. Check permissions
 * 2. Request permissions if needed
 * 3. Show register screen
 * 4. Collect and display data
 */
@Composable
fun AppContent() {
    val context = LocalContext.current
    var permissionsGranted by remember { mutableStateOf(false) }
    var showDataDialog by remember { mutableStateOf(false) }
    var collectedData by remember { mutableStateOf<Pair<User, Device>?>(null) }
    var isUserLoggedIn by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf<User?>(null) }

    // Check if user is logged in and permissions on startup
    LaunchedEffect(Unit) {
        val locationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

        val phoneStateGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        permissionsGranted = locationGranted && phoneStateGranted
        
        // Check if user is already logged in
        val user = UserService.getCurrentUser(context)
        isUserLoggedIn = user != null
        currentUser = user
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val phoneStateGranted = permissions[Manifest.permission.READ_PHONE_STATE] == true

        permissionsGranted = locationGranted && phoneStateGranted
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        when {
            !permissionsGranted -> {
                PermissionRequestScreen(
                    modifier = Modifier.padding(innerPadding),
                    onRequestPermissions = {
                        // Build permission list based on Android version
                        val permissionsToRequest = mutableListOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.READ_PHONE_STATE
                        )
                        
                        // Add READ_PHONE_NUMBERS for Android 10+ (API 29+)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                            permissionsToRequest.add(Manifest.permission.READ_PHONE_NUMBERS)
                        }
                        
                        permissionLauncher.launch(permissionsToRequest.toTypedArray())
                    }
                )
            }
            isUserLoggedIn && currentUser != null -> {
                // Show home screen if user is logged in
                HomeScreen(
                    modifier = Modifier.padding(innerPadding),
                    user = currentUser!!,
                    onLogout = {
                        UserService.clearUser(context)
                        isUserLoggedIn = false
                        currentUser = null
                    }
                )
            }
            else -> {
                // Show registration screen
                RegisterScreen(
                    modifier = Modifier.padding(innerPadding),
                    onRegisterComplete = { user, device ->
                        collectedData = Pair(user, device)
                        showDataDialog = true
                    }
                )
            }
        }
    }

    // Show data dialog after registration
    collectedData?.let { (user, device) ->
        if (showDataDialog) {
            DataDisplayDialog(
                user = user,
                device = device,
                onDismiss = {
                    showDataDialog = false
                    // After dismissing dialog, navigate to home screen
                    isUserLoggedIn = true
                    currentUser = user
                }
            )
        }
    }
}

/**
 * Permission request screen
 */
@Composable
fun PermissionRequestScreen(
    modifier: Modifier = Modifier,
    onRequestPermissions: () -> Unit
) {
    val gradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F2027),
            Color(0xFF203A43),
            Color(0xFF2C5364)
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FC).copy(alpha = 0.98f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFF2C5364),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                    text = "Permissions Required",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F2027),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "This app needs access to your location and device information to track your device.",
                    fontSize = 16.sp,
                    color = Color(0xFF465B6E),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onRequestPermissions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2C5364),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Grant Permissions",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Register screen with phone number input
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    modifier: Modifier = Modifier,
    onRegisterComplete: (User, Device) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phoneNumber by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isValid = PhoneValidator.isValid(phoneNumber)
    val snackbarHostState = remember { SnackbarHostState() }

    val gradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F2027),
            Color(0xFF203A43),
            Color(0xFF2C5364)
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FC).copy(alpha = 0.98f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Welcome",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F2027)
                )
                Text(
                    text = "Register with your phone number",
                    fontSize = 20.sp,
                    color = Color(0xFF465B6E),
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { input ->
                        val sanitized = input
                            .replace(" ", "")
                            .take(1).let { first ->
                                if (first == "+") "+" else first.filter { it.isDigit() }
                            } + input.drop(1).filter { it.isDigit() }
                        phoneNumber = sanitized.take(16)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = Color(0xFF2C5364)
                        )
                    },
                    label = { Text("Phone number") },
                    placeholder = { Text(text = "+233 555 123 456") },
                    singleLine = true,
                    enabled = !isLoading
                )

                Spacer(modifier = Modifier.height(8.dp))
                
                // Debug: Show validation status (can be removed later)
                if (phoneNumber.isNotEmpty()) {
                    Text(
                        text = if (isValid) "✓ Valid phone number" else "✗ Invalid phone number format",
                        fontSize = 12.sp,
                        color = if (isValid) Color(0xFF27AE60) else Color(0xFFE74C3C),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        Log.d("RegisterScreen", "Register button clicked. isValid: $isValid, isLoading: $isLoading, phoneNumber: $phoneNumber")
                        if (isValid && !isLoading) {
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                try {
                                    Log.d("RegisterScreen", "Starting registration process...")
                                    val repository = UserRepository()
                                    val normalizedPhone = PhoneValidator.normalize(phoneNumber)
                                    Log.d("RegisterScreen", "Normalized phone: $normalizedPhone")
                                    
                                    if (normalizedPhone.isEmpty()) {
                                        throw IllegalArgumentException("Invalid phone number format")
                                    }
                                    
                                    // Check if user already exists
                                    Log.d("RegisterScreen", "Checking for existing user...")
                                    val existingUserResult = repository.getUserByPhone(normalizedPhone)
                                    val existingUser = existingUserResult.getOrNull()
                                    Log.d("RegisterScreen", "Existing user found: ${existingUser != null}")
                                    
                                    val user = if (existingUser != null) {
                                        // User exists, use existing user
                                        existingUser.copy(
                                            updatedAt = System.currentTimeMillis(),
                                            isActive = true
                                        )
                                    } else {
                                        // Create new user
                                        User(
                                            phoneNumber = phoneNumber,
                                            normalizedPhone = normalizedPhone,
                                            createdAt = System.currentTimeMillis(),
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    }

                                    // Collect device info
                                    Log.d("RegisterScreen", "Collecting device info...")
                                    val deviceInfoHelper = DeviceInfoHelper(context)
                                    val device = deviceInfoHelper.collectDeviceInfo(user.id.ifEmpty { normalizedPhone })
                                    Log.d("RegisterScreen", "Device info collected")

                                    // Save user to Firestore
                                    Log.d("RegisterScreen", "Saving user to Firestore...")
                                    val userResult = if (existingUser != null) {
                                        // Update existing user
                                        repository.updateUser(user.copy(id = existingUser.id))
                                    } else {
                                        repository.createUser(user)
                                    }
                                    
                                    val savedUser = userResult.getOrElse {
                                        Log.e("RegisterScreen", "Failed to save user", it)
                                        throw Exception("Failed to save user: ${it.message}", it)
                                    }
                                    Log.d("RegisterScreen", "User saved with ID: ${savedUser.id}")
                                    
                                    // Update device with user ID
                                    val deviceWithUserId = device.copy(userId = savedUser.id)
                                    
                                    // Save device to Firestore
                                    Log.d("RegisterScreen", "Saving device to Firestore...")
                                    val deviceResult = repository.saveDevice(deviceWithUserId)
                                    val savedDevice = deviceResult.getOrElse {
                                        Log.e("RegisterScreen", "Failed to save device", it)
                                        throw Exception("Failed to save device: ${it.message}", it)
                                    }
                                    Log.d("RegisterScreen", "Device saved with ID: ${savedDevice.id}")
                                    
                                    // Save user to local storage
                                    UserService.saveUser(context, savedUser)
                                    Log.d("RegisterScreen", "User saved to local storage")
                                    
                                    Log.d("RegisterScreen", "Registration successful!")
                                    
                                    // Complete registration
                                    onRegisterComplete(savedUser, savedDevice)
                                } catch (e: Exception) {
                                    Log.e("RegisterScreen", "Error during registration", e)
                                    errorMessage = e.message ?: "An error occurred during registration"
                                    snackbarHostState.showSnackbar(
                                        message = errorMessage ?: "Registration failed. Please try again.",
                                        duration = androidx.compose.material3.SnackbarDuration.Long
                                    )
                                } finally {
                                    isLoading = false
                                }
                            }
                        } else {
                            Log.w("RegisterScreen", "Button clicked but validation failed. isValid: $isValid")
                            if (!isValid) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = "Please enter a valid phone number",
                                        duration = androidx.compose.material3.SnackbarDuration.Short
                                    )
                                }
                            }
                        }
                    },
                    enabled = isValid && !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isValid && !isLoading) Color(0xFF2C5364) else Color(0xFFB0C4CE),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (isLoading) "Collecting Data..." else "Register",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
        
        // Snackbar for error messages
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.padding(16.dp)
        )
    }
}

/**
 * Data display dialog that shows all collected information
 */
@Composable
fun DataDisplayDialog(
    user: User,
    device: Device,
    onDismiss: () -> Unit
) {
    // Format data for display
    val dataText = formatDataForDisplay(user, device)

    // Log to console
    Log.d("TrackerPin", "========== COLLECTED DATA ==========")
    Log.d("TrackerPin", dataText)
    Log.d("TrackerPin", "====================================")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "✅ Registration Successful",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color(0xFF27AE60)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = "Your data has been saved to Firestore!\n\n",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF27AE60),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = dataText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Continue to Home")
            }
        }
    )
}

/**
 * Format user and device data for display
 */
fun formatDataForDisplay(user: User, device: Device): String {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    
    return buildString {
        appendLine("═══════════════════════════════════")
        appendLine("USER INFORMATION")
        appendLine("═══════════════════════════════════")
        appendLine("Phone Number: ${user.phoneNumber}")
        appendLine("Normalized Phone: ${user.normalizedPhone}")
        appendLine("User ID: ${user.id.ifEmpty { "Not set (will be generated)" }}")
        appendLine("Created At: ${dateFormat.format(Date(user.createdAt))}")
        appendLine("Updated At: ${dateFormat.format(Date(user.updatedAt))}")
        appendLine("Is Active: ${user.isActive}")
        appendLine()
        appendLine("═══════════════════════════════════")
        appendLine("DEVICE INFORMATION")
        appendLine("═══════════════════════════════════")
        appendLine("Device ID: ${device.id.ifEmpty { "Not set (will be generated)" }}")
        appendLine("User ID: ${device.userId.ifEmpty { "Not set" }}")
        appendLine()
        appendLine("📍 LOCATION")
        if (device.latitude == 0.0 && device.longitude == 0.0) {
            appendLine("⚠️ Location not available")
            appendLine("Possible reasons:")
            appendLine("  - GPS/Location services disabled")
            appendLine("  - No location fix obtained yet")
            appendLine("  - Location permissions not granted")
            appendLine("Latitude: 0.0")
            appendLine("Longitude: 0.0")
        } else {
            appendLine("Latitude: ${device.latitude}")
            appendLine("Longitude: ${device.longitude}")
        }
        appendLine("Date: ${dateFormat.format(Date(device.date))}")
        appendLine()
        appendLine("📱 DEVICE DETAILS")
        appendLine("Brand: ${device.brand}")
        appendLine("Model: ${device.model}")
        appendLine("OS Version: ${device.osVersion}")
        
        // Display IMEI or Android ID properly
        val deviceId = device.imei
        if (deviceId.isNotEmpty()) {
            // Check if it looks like Android ID (16 hex chars) or IMEI (15 digits)
            val isAndroidId = deviceId.length == 16 && deviceId.all { it.isLetterOrDigit() && (it.isDigit() || it in 'a'..'f' || it in 'A'..'F') }
            val isImei = deviceId.length == 15 && deviceId.all { it.isDigit() }
            
            if (isImei) {
                appendLine("IMEI: $deviceId")
            } else if (isAndroidId) {
                appendLine("IMEI: Not available (using Android ID as fallback)")
                appendLine("Android ID: $deviceId")
            } else {
                appendLine("Device Identifier: $deviceId")
            }
        } else {
            appendLine("IMEI: Not available")
            appendLine("Android ID: Not available")
        }
        
        appendLine("Telephony Number: ${device.telephonyNumber.ifEmpty { "Not available (carrier may not store on SIM)" }}")
        appendLine()
        appendLine("🕐 TIMESTAMPS")
        appendLine("Created At: ${dateFormat.format(Date(device.createdAt))}")
        appendLine("Updated At: ${dateFormat.format(Date(device.updatedAt))}")
        appendLine("═══════════════════════════════════")
    }
}

/**
 * Home screen that displays user and device information
 * Similar to the React Native LocationViewer
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    user: User,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var device by remember { mutableStateOf<Device?>(null) }
    var locationData by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var lastUpdateTime by remember { mutableStateOf<Date?>(null) }
    var isTrackingActive by remember { mutableStateOf(false) }
    
    val trackingService = remember { TrackingService() }

    // Load device information
    LaunchedEffect(user.id) {
        if (user.id.isNotEmpty()) {
            isLoading = true
            try {
                val repository = UserRepository()
                val deviceResult = repository.getDeviceByUserId(user.id)
                device = deviceResult.getOrNull()
                
                // If device exists, get location
                device?.let {
                    if (it.latitude != 0.0 && it.longitude != 0.0) {
                        locationData = Pair(it.latitude, it.longitude)
                        lastUpdateTime = Date(it.updatedAt)
                    }
                }
            } catch (e: Exception) {
                Log.e("HomeScreen", "Error loading device", e)
            } finally {
                isLoading = false
            }
        }
    }

    // Poll tracking status from backend
    LaunchedEffect(user.normalizedPhone) {
        if (user.normalizedPhone.isEmpty()) return@LaunchedEffect
        
        while (true) {
            try {
                val isTracking = trackingService.checkTrackingStatus(user.normalizedPhone)
                isTrackingActive = isTracking
                Log.d("HomeScreen", "Tracking status: $isTracking")
            } catch (e: Exception) {
                Log.e("HomeScreen", "Error checking tracking status", e)
            }
            kotlinx.coroutines.delay(5000) // Check every 5 seconds
        }
    }

    // Update location when tracking is active
    LaunchedEffect(user.id, isTrackingActive) {
        if (user.id.isEmpty() || !isTrackingActive) return@LaunchedEffect
        
        while (isTrackingActive) {
            try {
                val deviceInfoHelper = DeviceInfoHelper(context)
                val updatedDevice = deviceInfoHelper.collectDeviceInfo(user.id)
                
                if (updatedDevice.latitude != 0.0 && updatedDevice.longitude != 0.0) {
                    val repository = UserRepository()
                    
                    // Update device in Firestore
                    val deviceWithUserId = updatedDevice.copy(userId = user.id)
                    repository.saveDevice(deviceWithUserId)
                    
                    // Save location data for admin dashboard query
                    repository.saveLocationData(
                        phoneNumber = user.phoneNumber,
                        normalizedPhone = user.normalizedPhone,
                        latitude = updatedDevice.latitude,
                        longitude = updatedDevice.longitude
                    )
                    
                    // Update location to backend API
                    trackingService.updateLocation(
                        phoneNumber = user.normalizedPhone,
                        latitude = updatedDevice.latitude,
                        longitude = updatedDevice.longitude
                    )
                    
                    // Update UI
                    device = deviceWithUserId
                    locationData = Pair(updatedDevice.latitude, updatedDevice.longitude)
                    lastUpdateTime = Date(updatedDevice.updatedAt)
                    
                    Log.d("HomeScreen", "Location updated: ${updatedDevice.latitude}, ${updatedDevice.longitude}")
                }
            } catch (e: Exception) {
                Log.e("HomeScreen", "Error updating location", e)
            }
            
            kotlinx.coroutines.delay(10000) // Update every 10 seconds when tracking
        }
    }

    val gradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F2027),
            Color(0xFF203A43),
            Color(0xFF2C5364)
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
            .verticalScroll(rememberScrollState())
    ) {
        // Header Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2C3E50))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "GPS Tracker",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = user.phoneNumber.ifEmpty { "Not registered" },
                    fontSize = 14.sp,
                    color = Color(0xFFBDC3C7)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Status Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // System Status Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (device != null) "✅" else "❌",
                        fontSize = 32.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "System",
                        fontSize = 12.sp,
                        color = Color(0xFF7F8C8D)
                    )
                    Text(
                        text = if (device != null) "Active" else "Inactive",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C3E50)
                    )
                }
            }

            // Tracking Status Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isTrackingActive) "🟢" else "⏸️",
                        fontSize = 32.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tracking",
                        fontSize = 12.sp,
                        color = Color(0xFF7F8C8D)
                    )
                    Text(
                        text = if (isTrackingActive) "Active" else "Inactive",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isTrackingActive) Color(0xFF27AE60) else Color(0xFF7F8C8D)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Device Info Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "📱 Device Info",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF34495E),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                device?.let {
                    Text(
                        text = "${it.brand} ${it.model}",
                        fontSize = 16.sp,
                        color = Color(0xFF2C3E50)
                    )
                    Text(
                        text = "OS ${it.osVersion}",
                        fontSize = 14.sp,
                        color = Color(0xFF7F8C8D),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } ?: run {
                    Text(
                        text = "Loading device info...",
                        fontSize = 14.sp,
                        color = Color(0xFF7F8C8D)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Coordinates Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "📍 Coordinates",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF34495E),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                locationData?.let { (lat, lng) ->
                    Text(
                        text = lat.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3498DB),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = lng.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3498DB)
                    )
                } ?: run {
                    Text(
                        text = "⏳ Waiting for location...",
                        fontSize = 14.sp,
                        color = Color(0xFF7F8C8D)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Last Update Card
        lastUpdateTime?.let {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "🕐 Last Update",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF34495E),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    Text(
                        text = dateFormat.format(it),
                        fontSize = 16.sp,
                        color = Color(0xFF2C3E50)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Logout Button
        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE74C3C),
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Default.ExitToApp,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Logout",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

/**
 * Preview functions for Android Studio
 */
@Preview(showBackground = true)
@Composable
fun PermissionRequestScreenPreview() {
    Pin_TrackerTheme {
        PermissionRequestScreen(
            onRequestPermissions = { }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun RegisterScreenPreview() {
    Pin_TrackerTheme {
        // Preview doesn't need actual functionality, just UI
        RegisterScreen(
            modifier = Modifier,
            onRegisterComplete = { _, _ -> }
        )
    }
}