#!/bin/bash

echo "Building Offline UPI APK..."
echo ""

# Check if Android SDK is installed
if [ -z "$ANDROID_HOME" ]; then
    echo "ERROR: ANDROID_HOME environment variable is not set!"
    echo "Please install Android Studio and set ANDROID_HOME to your SDK path."
    exit 1
fi

echo "Android SDK found at: $ANDROID_HOME"
echo ""

# Clean previous builds
echo "Cleaning previous builds..."
./gradlew clean
if [ $? -ne 0 ]; then
    echo "ERROR: Clean failed!"
    exit 1
fi

# Build debug APK
echo "Building debug APK..."
./gradlew assembleDebug
if [ $? -ne 0 ]; then
    echo "ERROR: Build failed!"
    exit 1
fi

echo ""
echo "=========================================="
echo "BUILD SUCCESSFUL!"
echo "=========================================="
echo ""
echo "APK Location: app/build/outputs/apk/debug/app-debug.apk"
echo ""