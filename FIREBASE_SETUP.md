# Firebase Setup Instructions

## Step 1: Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click "Add project" or select an existing project
3. Follow the setup wizard to create your project

## Step 2: Add Android App to Firebase

1. In your Firebase project, click the Android icon (or "Add app" → Android)
2. Enter your package name: `com.example.pin_tracker`
3. Enter app nickname (optional): "Tracker Pin"
4. Enter SHA-1 (optional for now, needed later for Authentication)
5. Click "Register app"

## Step 3: Download google-services.json

1. Download the `google-services.json` file
2. Place it in the `app` directory (same level as `build.gradle.kts`)
   - Path: `app/google-services.json`

## Step 4: Enable Firestore Database

1. In Firebase Console, go to "Build" → "Firestore Database"
2. Click "Create database"
3. Choose "Start in test mode" (for development)
4. Select a location for your database
5. Click "Enable"

## Step 5: Configure Firestore Security Rules

**IMPORTANT:** You need to configure Firestore security rules to allow your app to write data.

1. In Firebase Console, go to "Build" → "Firestore Database"
2. Click on the "Rules" tab
3. Replace the existing rules with one of the following:

### Option A: Test Mode (Development Only - Allows all reads/writes)
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if true;
    }
  }
}
```

### Option B: Production-Ready Rules (Recommended for production)
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users collection
    match /users/{userId} {
      allow read, write: if true; // Allow all for now, can be restricted later
    }
    
    // Devices collection
    match /devices/{deviceId} {
      allow read, write: if true; // Allow all for now, can be restricted later
    }
  }
}
```

4. Click "Publish" to save the rules
5. Wait a few seconds for the rules to propagate

**Note:** Test mode rules expire after 30 days. Make sure to update to production rules before deploying to production.

## Step 6: Verify Setup

After placing `google-services.json` in the `app` directory, the Google Services plugin will automatically find it and configure your app.

## Important Notes

- The `google-services.json` file contains sensitive configuration data
- Do NOT commit this file to public repositories
- Make sure it's in your `.gitignore` file (it should be automatically ignored)
- Each Firebase project has a unique `google-services.json` file

## Troubleshooting

### Permission Denied Errors

If you get "PERMISSION_DENIED: Missing or insufficient permission" errors:

1. **Check Firestore Security Rules:**
   - Go to Firebase Console → Firestore Database → Rules
   - Make sure you've published rules that allow writes (see Step 5 above)
   - Rules can take a few seconds to propagate after publishing

2. **Verify Test Mode:**
   - If you started in test mode, it expires after 30 days
   - Update your rules to allow writes (see Step 5)

3. **Check Internet Connection:**
   - Make sure your device/emulator has internet access
   - Firestore requires an active internet connection

### Other Common Issues

If you still get errors after placing the file:
1. Make sure the file is named exactly `google-services.json` (lowercase)
2. Make sure it's in the `app` directory (not `app/src/main`)
3. Sync your project (File → Sync Project with Gradle Files)
4. Clean and rebuild your project
5. Make sure you've enabled Firestore Database in Firebase Console

