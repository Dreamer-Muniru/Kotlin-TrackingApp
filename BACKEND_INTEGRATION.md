# Backend Integration Guide

## Overview
The Android client app is now integrated with the admin dashboard backend at `https://pin-consult-tracker.vercel.app/`.

## How It Works

### 1. Admin Dashboard Flow
- Admin enters phone number and clicks "View User"
  - Backend queries Firestore `locations` collection by `normalized_phone`
  - Displays coordinates on map
  
- Admin clicks "Start Tracking"
  - Backend sets tracking flag for that phone number
  - Client app polls this status every 5 seconds
  
- Admin clicks "Stop Tracking"
  - Backend clears tracking flag
  - Client app stops updating location

### 2. Client App Flow
- App polls backend every 5 seconds to check if tracking is active
- When tracking is active:
  - App collects GPS location every 10 seconds
  - Updates Firestore `devices` collection
  - Updates Firestore `locations` collection (queryable by phone number)
  - Sends location update to backend API
- When tracking is inactive:
  - App stops collecting and updating location

## API Endpoints Required

The backend needs to implement these endpoints:

### GET `/api/tracking/status?phoneNumber={phoneNumber}`
**Request:**
- Query parameter: `phoneNumber` (normalized phone number)

**Response:**
```json
{
  "isTracking": true,
  "message": "Tracking is active"
}
```

### POST `/api/tracking/location`
**Request Body:**
```json
{
  "phoneNumber": "+233XXXXXXXXX",
  "latitude": 5.6037,
  "longitude": -0.1870,
  "timestamp": 1234567890
}
```

**Response:**
- HTTP 200 OK (empty body or success message)

## Firestore Collections

### `locations` Collection
Stores location data queryable by phone number for admin dashboard:
```javascript
{
  id: "doc_id",
  phone_number: "+233 555 123 456",
  normalized_phone: "+233555123456",
  latitude: 5.6037,
  longitude: -0.1870,
  timestamp: 1234567890,
  created_at: 1234567890
}
```

### `devices` Collection
Stores device information (existing):
```javascript
{
  id: "doc_id",
  user_id: "user_id",
  latitude: 5.6037,
  longitude: -0.1870,
  // ... other device fields
}
```

### `users` Collection
Stores user information (existing):
```javascript
{
  id: "user_id",
  phone_number: "+233 555 123 456",
  normalized_phone: "+233555123456",
  // ... other user fields
}
```

## Configuration

### API Base URL
The base URL is configured in `app/src/main/java/com/example/pin_tracker/api/ApiClient.kt`:
```kotlin
private const val BASE_URL = "https://pin-consult-tracker.vercel.app/"
```

If your backend uses different endpoints, update:
1. `TrackerApiService.kt` - API endpoint paths
2. `ApiClient.kt` - Base URL if needed

## Testing

1. Register a user in the app with a phone number
2. In admin dashboard, enter the phone number and click "View User"
3. Click "Start Tracking" - app should start updating location
4. Check Firestore `locations` collection for updates
5. Click "Stop Tracking" - app should stop updating

## Troubleshooting

### App not responding to tracking commands
- Check backend API endpoints match the client expectations
- Verify backend is setting/clearing tracking status correctly
- Check network connectivity and API base URL

### Location not updating
- Verify location permissions are granted
- Check GPS is enabled on device
- Verify tracking status is active (check logs)

### Firestore queries not working
- Verify Firestore security rules allow read/write
- Check `normalized_phone` field matches between collections
- Ensure phone number format is consistent

