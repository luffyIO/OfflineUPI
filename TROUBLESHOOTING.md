# 🚨 Troubleshooting Guide - Blank Screen Fix

## Issues Fixed

### 1. ✅ Missing Permissions Added to AndroidManifest.xml
Added the following permissions that were requested in code but not declared in manifest:
- `RECORD_AUDIO` - For voice commands
- `ACCESS_FINE_LOCATION` - For location tracking
- `ACCESS_COARSE_LOCATION` - For approximate location
- `WRITE_EXTERNAL_STORAGE` - For saving receipts (API 28 and below)
- `READ_EXTERNAL_STORAGE` - For reading files (API 28 and below)

### 2. ✅ Simplified UI Created
Created `SimpleDashboard.kt` - A basic working UI without complex animations or custom components that might cause crashes.

### 3. ✅ Better Error Handling in MainActivity.kt
- Added try-catch blocks around all initialization
- Added logging (Log.d/Log.e) for debugging
- Shows error screen if app fails to start
- Graceful permission denial handling

## How to Test the Fix

### Step 1: Clean Build
```bash
cd "C:\Users\mail2\Downloads\New folder\offline-upi-app"

# Clean previous builds
.\gradlew.bat clean

# Or delete manually:
# Delete: app/build folder
# Delete: .gradle folder
```

### Step 2: Rebuild APK
```bash
# Build fresh APK
.\gradlew.bat assembleDebug
```

### Step 3: Install and Test
```bash
# Uninstall old version first
adb uninstall com.offlineupi

# Install new version
adb install app\build\outputs\apk\debug\app-debug.apk

# Or manually transfer APK to phone and install
```

### Step 4: Check Logs
```bash
# View app logs in real-time
adb logcat -s MainActivity:D *:S

# Or filter for your app
adb logcat | findstr "offlineupi"
```

## Common Issues & Solutions

### Issue: App Still Shows Blank Screen

**Solution 1: Check Compose Dependencies**
Make sure all Compose dependencies are downloaded:
```bash
.\gradlew.bat build --refresh-dependencies
```

**Solution 2: Check for Crash Logs**
```bash
adb logcat AndroidRuntime:E *:S
```
Look for "FATAL EXCEPTION" or "AndroidRuntime" errors.

**Solution 3: Enable Debug Logging**
In `MainActivity.kt`, add this at the top of `onCreate`:
```kotlin
android.util.Log.d("MainActivity", "Starting app...")
```

**Solution 4: Test with Simple Layout**
Replace the entire `setContent` block in MainActivity with:
```kotlin
setContent {
    Text(
        text = "App is working!",
        modifier = Modifier.fillMaxSize(),
        fontSize = 24.sp
    )
}
```

### Issue: App Crashes on Startup

**Cause 1: Missing Dependencies**
Run this to download all dependencies:
```bash
.\gradlew.bat dependencies
```

**Cause 2: Memory Issues**
Add to `gradle.properties`:
```
org.gradle.jvmargs=-Xmx4096m
```

**Cause 3: Incompatible Device**
Check if device meets requirements:
- Android 7.0 (API 24) or higher
- Check: `adb shell getprop ro.build.version.sdk`

### Issue: Permissions Not Working

**Solution:**
1. Go to Settings → Apps → Offline UPI
2. Tap "Permissions"
3. Enable all permissions manually
4. Restart app

Or use ADB:
```bash
adb shell pm grant com.offlineupi android.permission.CALL_PHONE
adb shell pm grant com.offlineupi android.permission.CAMERA
adb shell pm grant com.offlineupi android.permission.RECORD_AUDIO
```

### Issue: USSD Not Working

**Check:**
1. Does your carrier support *99# USSD?
2. Is your SIM card active?
3. Does your bank support UPI?

Test manually:
```bash
adb shell am start -a android.intent.action.CALL -d tel:*99%23
```

## Debug Mode Testing

### Enable Verbose Logging
Add this to MainActivity.kt in the `onCreate` method before `setContent`:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // Enable debug logging
    Log.d("DEBUG", "=== APP STARTING ===")
    Log.d("DEBUG", "SDK Version: ${android.os.Build.VERSION.SDK_INT}")
    Log.d("DEBUG", "Device: ${android.os.Build.MODEL}")
    
    try {
        Log.d("DEBUG", "Initializing managers...")
        initializeManagers()
        Log.d("DEBUG", "Managers initialized successfully")
        
        // ... rest of code
    } catch (e: Exception) {
        Log.e("DEBUG", "ERROR: ${e.message}", e)
        // Show error to user
    }
}
```

### Check Compose Rendering
Test if Compose is working by temporarily replacing the UI:

```kotlin
setContent {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Test 1: Basic Text", fontSize = 20.sp)
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = { }) {
            Text("Test Button")
        }
    }
}
```

If this shows, Compose is working. The issue is with the complex UI components.

## Quick Fixes Applied

### Fix 1: Simplified Dashboard ✅
Created `SimpleDashboard.kt` with:
- No custom fonts
- No complex animations
- Basic Material3 components only
- Minimal imports

### Fix 2: Permission Handling ✅
- Request critical permissions first
- Request optional permissions separately
- Show dialog if critical permissions denied
- Don't block app if optional permissions missing

### Fix 3: Error Screens ✅
- Shows error message if app crashes
- Shows permission denied dialog
- Logs all errors for debugging

## If Still Not Working

### Nuclear Option: Create Minimal Test App

Create a new file `TestActivity.kt`:

```kotlin
package com.offlineupi.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class TestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "✅ APP IS WORKING!",
                        color = Color.Green,
                        fontSize = 28.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Offline UPI",
                        color = Color.Cyan,
                        fontSize = 24.sp
                    )
                }
            }
        }
    }
}
```

Update AndroidManifest.xml to use TestActivity:
```xml
<activity
    android:name=".activities.TestActivity"
    android:exported="true"
    android:theme="@style/Theme.OfflineUPI">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

If this works, the issue is in the complex UI components.

## Testing Checklist

- [ ] Clean build completed
- [ ] APK installs successfully
- [ ] App launches without crash
- [ ] Main screen is visible
- [ ] Buttons are clickable
- [ ] No ANR (Application Not Responding)
- [ ] Logs show no fatal errors

## Need More Help?

If app still doesn't work:

1. **Check LogCat for errors:**
   ```bash
   adb logcat -d > logs.txt
   ```
   Send logs.txt for analysis

2. **Check device compatibility:**
   ```bash
   adb shell getprop ro.build.version.release
   adb shell getprop ro.product.model
   ```

3. **Check if APK is valid:**
   ```bash
   aapt dump badging app-debug.apk
   ```

## ✅ Current Status

**Fixed:**
1. ✅ Missing permissions in AndroidManifest.xml
2. ✅ Added comprehensive error handling
3. ✅ Created simplified working UI
4. ✅ Added logging for debugging
5. ✅ Fixed potential crash points

**To Test:**
1. Clean build: `gradlew clean`
2. Rebuild: `gradlew assembleDebug`
3. Reinstall APK on device
4. Check logs: `adb logcat -s MainActivity:D`

The app should now display the main screen with buttons for QR Scanner, USSD Payment, Voice Command, and Emergency Payment.