# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number table, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep Room entities for serialization (Gson/Room reflection)
-keep class com.offlineupi.data.Transaction { *; }
-keep class com.offlineupi.data.SecuritySettings { *; }
-keep class com.offlineupi.data.EmergencyContact { *; }
-keep class com.offlineupi.data.TransactionType { *; }
-keep class com.offlineupi.data.TransactionStatus { *; }
-keep class com.offlineupi.data.PaymentMode { *; }

# Keep DAO interfaces for Room
-keep class com.offlineupi.data.TransactionDao { *; }
-keep class com.offlineupi.data.SecuritySettingsDao { *; }
-keep class com.offlineupi.data.EmergencyContactDao { *; }

# Keep repository for DI
-keep class com.offlineupi.data.AppRepository { *; }
-keep class com.offlineupi.data.Database { *; }

# Keep enum classes
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable classes
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep Serializable classes
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    !private <fields>;
    !private <methods>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Allow access to internal members
-keepclassmembers class * {
    @androidx.annotation.* <methods>;
    @androidx.annotation.* <fields>;
}

# R8 optimization rules
# Shrink more aggressively
-assumenosideeffects class kotlin.collections.List {
    public static boolean isReadOnly*;
}

# Keep ML Kit native libraries - only what we use
-keep class com.google.mlkit.vision.barcode.** { *; }
-keep class com.google.mlkit.vision.barcode.BarcodeScanner { *; }
-keep class com.google.mlkit.vision.barcode.BarcodeScanning { *; }

# Keep CameraX libraries - only core
-keep class androidx.camera.core.** { *; }
-keep class androidx.camera.lifecycle.** { *; }
-keep class androidx.camera.view.** { *; }

# Keep Room database classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.Dao { *; }
-keep class androidx.room.** { *; }

# Keep Activity classes with Android components
-keep @androidx.appcompat.app.AppCompatActivity class * { *; }
-keep @androidx.fragment.app.Fragment class * { *; }

# Keep Compose generated classes
-keep class * extends androidx.compose.runtime.CompositionLocal
-keep class * extends androidx.compose.runtime.ProvisionedCompositionLocal
-keep class * extends androidx.compose.runtime.CompositionLocalRef

# Keep SQLCipher classes (if re-added)
-keep class net.sqlcipher.** { *; }
-keep class net.sqlcipher.database.** { *; }

# Remove itextpdf completely if not used
-assumenosideeffects class com.itextpdf.kernel.pdf.PdfDocument { }
-assumenosideeffects class com.itextpdf.layout.Document { }

# Keep only what we actually use - bitmap generation doesn't need itextpdf
-dontnote com.itextpdf.**
-dontwarn com.itextpdf.**

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }
-keep class kotlin.coroutines.** { *; }