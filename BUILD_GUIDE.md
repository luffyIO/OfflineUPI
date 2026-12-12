# 🚀 Build & Deployment Guide

## Quick Start (5 minutes)

### Step 1: Prerequisites
- [ ] Android Studio Hedgehog (2023.1.1) or newer
- [ ] JDK 17 or higher
- [ ] Android SDK 34
- [ ] Active internet connection (for first build)

### Step 2: Open Project
1. Launch Android Studio
2. File → Open
3. Select `offline-upi-app` folder
4. Wait for Gradle sync (2-3 minutes)

### Step 3: Build APK
**Option A - Using Android Studio:**
```
Build → Build Bundle(s) / APK(s) → Build APK(s)
```

**Option B - Command Line:**
```bash
# Windows
.\gradlew.bat assembleDebug

# Linux/Mac
./gradlew assembleDebug
```

**Option C - Build Script:**
```bash
# Windows
build_apk.bat

# Linux/Mac  
chmod +x build_apk.sh
./build_apk.sh
```

### Step 4: Find APK
```
app/build/outputs/apk/debug/app-debug.apk
```

---

## 📋 Detailed Setup

### 1. Environment Variables

**Windows:**
```batch
set ANDROID_HOME=C:\Users\%USERNAME%\AppData\Local\Android\Sdk
set PATH=%PATH%;%ANDROID_HOME%\platform-tools
```

**Linux/Mac:**
```bash
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/platform-tools
```

### 2. SDK Components Required

Open SDK Manager (Tools → SDK Manager):
- ✅ Android SDK Platform 34
- ✅ Android SDK Build-Tools 34.0.0
- ✅ Android SDK Command-line Tools
- ✅ Android Emulator (optional)

### 3. Device Setup

**Enable Developer Options:**
1. Settings → About Phone
2. Tap "Build Number" 7 times
3. Developer Options → USB Debugging (Enable)

**Install APK:**
```bash
# Via ADB
adb install app/build/outputs/apk/debug/app-debug.apk

# Or drag APK to emulator/device
```

---

## 🔧 Build Configurations

### Debug Build
```bash
./gradlew assembleDebug
```
- Debug symbols included
- Logging enabled
- Faster build
- Larger APK size (~25MB)

### Release Build
```bash
./gradlew assembleRelease
```
- ProGuard/R8 enabled
- Code obfuscation
- Optimized APK (~15MB)
- Requires signing

### Sign Release APK

**Create Keystore:**
```bash
keytool -genkey -v \
  -keystore offline-upi.keystore \
  -alias offlineupi \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

**Configure Signing:**
Create `keystore.properties`:
```properties
storeFile=offline-upi.keystore
storePassword=your_password
keyAlias=offlineupi
keyPassword=your_password
```

---

## 🐛 Troubleshooting

### Issue 1: Gradle Sync Failed
```
Solution: File → Invalidate Caches → Invalidate and Restart
```

### Issue 2: Out of Memory
```
Solution: Add to gradle.properties:
org.gradle.jvmargs=-Xmx4096m -XX:MaxMetaspaceSize=512m
```

### Issue 3: Duplicate Classes
```
Solution: ./gradlew clean
          ./gradlew build --refresh-dependencies
```

### Issue 4: Compose Preview Not Working
```
Solution: Enable in Settings:
Experimental → Enable Compose Preview
```

### Issue 5: Biometric Not Working
```
Check: Device must have:
- Fingerprint sensor or Face ID
- Enrolled biometrics
- Android 6.0+ (API 23+)
```

---

## 📱 Device Requirements

### Minimum
- Android 7.0 (API 24)
- 2GB RAM
- Active SIM card
- UPI-enabled bank account

### Recommended
- Android 10+ (API 29)
- 4GB+ RAM
- Biometric sensors
- NFC (optional)

---

## 🧪 Testing

### Unit Tests
```bash
./gradlew test
```

### Instrumented Tests
```bash
./gradlew connectedAndroidTest
```

### Test Coverage
```bash
./gradlew jacocoTestReport
```

---

## 🚀 Deployment

### Google Play Store

**1. Prepare Release:**
```bash
./gradlew bundleRelease
```

**2. Upload:**
- Open Play Console
- Create new release
- Upload AAB file
- Add release notes
- Submit for review

### Direct Distribution

**APK:**
```bash
# Generate signed APK
./gradlew assembleRelease

# Share via:
# - WhatsApp
# - Email
# - Website download
```

**Firebase App Distribution:**
```bash
./gradlew assembleRelease appDistributionUploadRelease
```

---

## 📊 Build Sizes

| Component | Debug | Release |
|-----------|-------|---------|
| APK Size | ~25 MB | ~15 MB |
| Download Size | ~20 MB | ~12 MB |
| Installed Size | ~45 MB | ~35 MB |

### Size Breakdown:
- Compose UI: ~8 MB
- ML Kit: ~5 MB
- iText PDF: ~4 MB
- Security/Crypto: ~2 MB
- Resources: ~6 MB

---

## 🔒 Security Checklist

Before release:
- [ ] Enable ProGuard/R8
- [ ] Remove debug logs
- [ ] Use release signing
- [ ] Enable app signing (Play Store)
- [ ] Check permissions (minimal)
- [ ] Verify no hardcoded keys
- [ ] Test on multiple devices
- [ ] Security audit complete

---

## 🌐 Localization

### Add New Language
1. Create `values-<lang>/strings.xml`
2. Translate all strings
3. Add to `resConfigs` in build.gradle
4. Test on device

### Supported Languages:
- English (en)
- Hindi (hi)
- Tamil (ta)
- Telugu (te)
- Marathi (mr)
- Bengali (bn)
- Gujarati (gu)
- Kannada (kn)
- Malayalam (ml)
- Punjabi (pa)

---

## 🆘 Support

**Build Issues?**
- Check Android Studio logs (Help → Show Log)
- Run with `--stacktrace` flag
- Clear Gradle cache: `./gradlew cleanBuildCache`

**Runtime Issues?**
- Check logcat for errors
- Verify permissions granted
- Test on physical device

---

## 🎉 Success!

You should now have a working APK!

**Next Steps:**
1. Install on Android device
2. Grant all permissions
3. Set up PIN/Biometric
4. Register your bank account
5. Start making offline payments!

**Happy Building!** 🚀