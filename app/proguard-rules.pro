# CircleRush release rules. Compose, AndroidX and Google Mobile Ads ship their
# own consumer rules.
-keepattributes *Annotation*

# WorkManager is pulled in by Google Mobile Ads / DataTransport and creates its
# Room database implementation through reflection. Keep Room generated classes.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.work.impl.** { *; }
-keep class androidx.work.WorkManagerInitializer { *; }
-dontwarn androidx.work.**
