# FrigateTV ProGuard Rules

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class androidx.hilt.** { *; }
-keep class com.frigate.tv.di.** { *; }

# Keep Moshi generated classes
-keep class com.squareup.moshi.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Retrofit interfaces
-keep interface com.frigate.tv.data.api.** { *; }

# Keep Repository interfaces and implementations
-keep interface com.frigate.tv.data.repository.** { *; }
-keep class com.frigate.tv.data.repository.** { *; }

# Keep data models
-keep class com.frigate.tv.data.model.** { *; }

# Keep Security classes
-keep class com.frigate.tv.security.** { *; }

# Keep Compose for TV
-keep class androidx.tv.** { *; }

# Keep Media3/ExoPlayer
-keep class androidx.media3.** { *; }
-keep class com.google.android.exoplayer2.** { *; }

# Keep OkHttp
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Keep Moshi
-keep class com.squareup.moshi.** { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }
-keep class kotlinx.coroutines.flow.** { *; }

# Keep Kotlinx datetime
-keep class kotlinx.datetime.** { *; }

# Ignore missing kotlinx.serialization classes (used internally by kotlinx-datetime)
-dontwarn kotlinx.serialization.**

# Keep Room
-keep class androidx.room.** { *; }

# Keep Hilt/ViewModel
-keep class androidx.lifecycle.** { *; }
-keep class androidx.hilt.** { *; }

# Keep Coil
-keep class coil3.** { *; }
-keep class io.coil.** { *; }

# Keep Biometric
-keep class androidx.biometric.** { *; }
-keep class androidx.credentials.** { *; }

# Keep WebRTC
-keep class org.webrtc.** { *; }

# Keep RxJava
-keep class io.reactivex.** { *; }

# Keep Gson
-keep class com.google.gson.** { *; }

# Keep Timber
-keep class timber.log.** { *; }

# Keep AndroidX Core
-keep class androidx.core.** { *; }

# Keep App classes
-keep class com.frigate.tv.** { *; }

# Keep Parcelable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep Enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Don't obfuscate annotations
-keepattributes *Annotation*

# Keep source file and line numbers for debugging
-keepattributes SourceFile,LineNumberTable

# Optimize
-optimizationpasses 5
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-dontpreverify
-verbose

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}
-assumenosideeffects class timber.log.Timber {
    public static void v(...);
    public static void d(...);
    public static void i(...);
    public static void w(...);
}