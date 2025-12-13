# Proguard rules for Jarvis Assistant

# Keep all classes in com.jarvis package
-keep class com.jarvis.** { *; }

# Keep Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# Keep Retrofit interfaces
-keep interface com.squareup.retrofit2.** { *; }
-keep class com.squareup.retrofit2.** { *; }
-keepclasseswithmembers class * {
    @com.squareup.retrofit2.http.<*> <methods>;
}

# Keep OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Keep Gson
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class * implements com.google.gson.JsonDeserializer
-keep class * implements com.google.gson.JsonSerializer

# Keep Google Auth
-keep class com.google.auth.** { *; }

# Keep Accessibility Service
-keep class android.accessibilityservice.AccessibilityService
-keep class * extends android.accessibilityservice.AccessibilityService

# Keep Android lifecycle
-keep class androidx.lifecycle.** { *; }

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep view constructors for inflation
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
}

# Optimization
-optimizationpasses 5
-dontusemixedcaseclassnames

# Verbose logging
-verbose

# KeepAttributes for debugging
-keepattributes SourceFile,LineNumberTable,*Annotation*,Exceptions,Signature
