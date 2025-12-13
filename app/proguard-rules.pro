# Keep Android framework classes
-keep class android.** { *; }
-keep interface android.** { *; }

# Keep androidx library classes
-keep class androidx.** { *; }
-keep interface androidx.** { *; }

# Keep Room database classes
-keep class * extends androidx.room.RoomDatabase
-keep @interface androidx.room.*
-keep class androidx.room.**

# Keep Kotlin coroutines
-keep class kotlin.coroutines.** { *; }
-keep class kotlinx.coroutines.** { *; }

# Keep our app classes
-keep class com.voicecontrol.app.** { *; }

# Keep enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep data classes
-keepclassmembers class * {
    *** component1();
    *** component2();
    *** component3();
    *** component4();
    *** component5();
}

# Don't shrink resource references
-keep class **.R$* {
    public static <fields>;
}
