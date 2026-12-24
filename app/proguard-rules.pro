# PaisaWise Production R8 / ProGuard Configuration
# Preserves Room database entities/DAOs, AppWidgets, Services, Receivers, Biometrics, and ZXing.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room Database Entities, DAOs, and Database class
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.** { *; }

# App Models & Parsers
-keep class com.example.model.** { *; }

# Android Components (Widgets, Services, BroadcastReceivers)
-keep class com.example.widget.** { *; }
-keep class com.example.service.** { *; }
-keep class com.example.receiver.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# AndroidX Biometric
-keep class androidx.biometric.** { *; }

# ZXing QR Code Generation
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
