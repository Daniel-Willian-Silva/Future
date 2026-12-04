# Regras R8 / ProGuard (OWASP MASVS-RESILIENCE)
# Ofusca o código em release e remove chamadas de Log de depuração.

-repackageclasses 'o'
-allowaccessmodification
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Remove logs sensíveis (Log.v, Log.d, Log.i, Log.w) e println em builds de Release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# FUTURE Domain Models (Firebase Firestore POJOs & Serialization)
-keep class com.example.domain.model.** { *; }
-keepclassmembers class com.example.domain.model.** { *; }

# Asaas Payment Gateway DTOs (Moshi + Retrofit)
-keep class com.example.data.remote.** { *; }
-keepclassmembers class com.example.data.remote.** { *; }

# Moshi & Kotlin Reflection
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class kotlin.Metadata { *; }

# Retrofit 2 & OkHttp 3
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**

# Firebase, Google Play Services, Credential Manager, App Check & Biometric
-keepattributes *Annotation*
-keepclassmembers class com.google.firebase.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class androidx.biometric.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.android.play.core.**
-dontwarn javax.annotation.**
