# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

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

# - keep itextpdf 7 core library & dependencies
-keep class com.itextpdf.** { *; }
-keep class com.itextpdf.kernel.** { *; }
-keep class com.itextpdf.layout.** { *; }
-keep class com.itextpdf.io.** { *; }
-keep class com.itextpdf.forms.** { *; }
-keep class com.itextpdf.commons.** { *; }
-keep class com.itextpdf.bouncycastle.** { *; }
-keep class com.itextpdf.bouncycastlefips.** { *; }
-keep class com.itextpdf.commons.bouncycastle.connector.** { *; }
-keep class com.itextpdf.kernel.pdf.** { *; }
-keep class com.itextpdf.kernel.geom.** { *; }
-keep class com.itextpdf.kernel.pdf.navigation.** { *; }

# - keep java.awt classes used by itextpdf (for Android compatibility)
-keep class java.awt.** { *; }
-keep class javax.imageio.** { *; }

# - keep jackson databind library used by itextpdf
-keep class com.fasterxml.jackson.** { *; }
-keep class com.fasterxml.jackson.core.** { *; }
-keep class com.fasterxml.jackson.databind.** { *; }

# - keep SLF4J logger classes
-keep class org.slf4j.** { *; }
-keep class org.slf4j.impl.** { *; }
-keep class ch.** { *; }
-keep class org.lognet_backport.util.slf4j.** { *; }

# Keep all public classes for reflection
-keep public class com.offlineupi.** { *; }

# Allow access to internal members
-keepclassmembers class * {
    @androidx.annotation.* <methods>;
    @androidx.annotation.* <fields>;
}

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