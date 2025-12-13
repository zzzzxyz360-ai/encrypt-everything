# ProGuard configuration for Jarvis App
# This file contains application specific rules

# Add project specific ProGuard rules here.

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

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep application class
-keep class com.jarvis.app.JarvisApp { *; }

# Keep all model classes (for Room database)
-keep class com.jarvis.app.database.** { *; }

# Keep service classes
-keep class com.jarvis.app.services.** { *; }

# Keep accessibility service
-keep class com.jarvis.app.accessibility.** { *; }

# Keep launcher classes
-keep class com.jarvis.app.launcher.** { *; }

# Keep self healer classes
-keep class com.jarvis.app.selfheal.** { *; }

# Keep brain manager classes
-keep class com.jarvis.app.brain.** { *; }

# Keep coordinate classes
-keep class com.jarvis.app.coords.** { *; }

# Keep analytics manager
-keep class com.jarvis.app.analytics.** { *; }

# Keep crash handler
-keep class com.jarvis.app.crash.** { *; }

# Keep main activity
-keep class com.jarvis.app.MainActivity { *; }

# Room specific rules
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Retrofit rules
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }

# OkHttp rules
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }
-dontwarn okio.**

# Gson rules
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Coroutines rules
-dontwarn kotlinx.coroutines.flow.**

# Accessibility service specific rules
-keepclassmembers class * {
    @androidx.accessibilityservice.AccessibilityService <methods>;
}

# Service lifecycle methods
-keepclassmembers class * extends android.app.Service {
    public void *(android.content.Intent);
    public void *(android.content.Intent, int);
    public void *(java.lang.String, android.os.Bundle);
}

# Broadcast receiver methods
-keepclassmembers class * extends android.content.BroadcastReceiver {
    public void *(android.content.Context, android.content.Intent);
}

# WorkManager rules
-keep class androidx.work.** { *; }
-keep class androidx.work.impl.** { *; }

# Navigation component rules
-keepnames class androidx.navigation.fragment.NavHostFragment

# Compose rules (if using Compose)
-dontwarn androidx.compose.ui.**
-keep class androidx.compose.ui.** { *; }

# Firebase rules
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# ViewModel rules
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# LiveData rules
-keep class * extends androidx.lifecycle.LiveData {
    <init>(...);
}

# Accessibility node info rules
-keep class android.view.accessibility.AccessibilityNodeInfo {
    *;
}

# Gesture description rules
-keep class android.accessibilityservice.GestureDescription {
    *;
}

# Coordinate system specific optimizations
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification
-dontpreverify

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable implementations
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# Remove logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# Test specific rules (keep test classes)
-keep class org.junit.** { *; }
-keep class org.mockito.** { *; }
-keep class org.robolectric.** { *; }

# Room database specific rules
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-keep @androidx.room.Database class *

# Accessibility service configuration preservation
-keepattributes AccessibilityService
-keepattributes *Accessibil*Service*

# Service configuration preservation
-keepattributes Service
-keepattributes *Service*

# Manifest merging rules
-keepattributes name
-keepattributes description
-keepattributes permission
-keepattributes uses-permission

# Coordinator pattern specific rules
-keepclassmembers class * {
    public static <methods>;
    private <methods>;
}

# Observer pattern specific rules  
-keepclassmembers class * {
    public void *(...);
}

# Command pattern specific rules
-keepclassmembers class * {
    <methods>;
}

# State pattern specific rules
-keepclassmembers enum * {
    <methods>;
}

# Strategy pattern specific rules
-keepclassmembers class * {
    <methods>;
}

# Factory pattern specific rules
-keepclassmembers class * {
    public static <methods>;
}

# Singleton pattern specific rules
-keepclassmembers class * {
    private static <methods>;
}

# Builder pattern specific rules
-keepclassmembers class * {
    <methods>;
}