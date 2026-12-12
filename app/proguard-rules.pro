-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keep class com.mahn.mony.data.local.db.** { *; }
-dontwarn kotlinx.serialization.**
