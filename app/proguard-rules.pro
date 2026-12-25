# ProGuard / R8 rules for ZioCamStamp (IDEP Studio)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable

# Kotlinx Serialization
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class com.idepstudio.ziocamstamp.domain.model.**$$serializer { *; }
-keepclassmembers class com.idepstudio.ziocamstamp.domain.model.** {
    *** Companion;
}
-keep class com.idepstudio.ziocamstamp.domain.model.** { *; }

# Room entities & DAOs
-keep class com.idepstudio.ziocamstamp.core.database.** { *; }

# MapLibre Native Android (JNI + GeoJSON + HTTP + Gson)
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class okio.** { *; }
-dontwarn okio.**

# CameraX & Camera2 Interop
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**
