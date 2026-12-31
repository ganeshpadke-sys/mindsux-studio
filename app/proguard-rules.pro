-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep class com.mindsux.studio.data.model.** { *; }
-keep class kotlinx.serialization.** { *; }

# Media3
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
