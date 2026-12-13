# Aura ProGuard / R8 release rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Android service entry points declared in AndroidManifest.xml
-keep public class com.example.assistant.AuraVoiceInteractionService { *; }
-keep public class com.example.assistant.AuraVoiceInteractionSessionService { *; }
-keep public class com.example.assistant.AuraQuickSettingsTileService { *; }

# Keep Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep Kotlin coroutines & Firebase App Check reflection classes
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keep class com.google.firebase.appcheck.** { *; }
