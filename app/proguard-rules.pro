# ── Retrofit + OkHttp ────────────────────────────────────────────────────────
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions
-keepattributes *Annotation*

# Keep Retrofit service interfaces (ApiService)
-keep interface com.pos.cashier.network.ApiService { *; }

# ── Gson (JSON models must keep field names for serialization) ────────────────
-keep class com.pos.cashier.data.model.** { *; }
-keepclassmembers class com.pos.cashier.data.model.** { *; }

# ── OkHttp ────────────────────────────────────────────────────────────────────
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# ── EncryptedSharedPreferences ────────────────────────────────────────────────
-keep class androidx.security.crypto.** { *; }
-dontwarn androidx.security.crypto.**

# ── Sunmi printer SDK (optional — loaded via reflection) ─────────────────────
-dontwarn com.sunmi.**
-keep class com.sunmi.** { *; }

# ── General Android ───────────────────────────────────────────────────────────
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
