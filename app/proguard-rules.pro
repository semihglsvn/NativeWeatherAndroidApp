# 1. Protect WorkManager and its internal Room database
-keep class androidx.work.** { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.work.**
-dontwarn androidx.room.**

# 2. Essential attributes for libraries using Reflection/Room
-keepattributes Signature,AnnotationDefault,EnclosingMethod,InnerClasses,SourceFile,LineNumberTable

# 3. Protect your own data models and networking
-keep class com.example.nativeweatherapp.models.** { *; }
-keep class com.example.nativeweatherapp.network.** { *; }

# 4. Protect Splash Screen API
-keep class androidx.core.splashscreen.** { *; }