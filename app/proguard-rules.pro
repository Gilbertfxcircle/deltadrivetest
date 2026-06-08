# Delta NetTools Pro - ProGuard / R8 rules

# Keep Moshi generated adapters and model classes used via reflection
-keep class com.deltaplax.nettools.data.remote.model.** { *; }
-keepclassmembers class ** {
    @com.squareup.moshi.Json <fields>;
}
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# SSHJ uses BouncyCastle reflectively
-dontwarn org.bouncycastle.**
-dontwarn net.schmizz.sshj.**
-keep class net.schmizz.sshj.** { *; }

# Keep Room generated code
-keep class * extends androidx.room.RoomDatabase { *; }

# AdMob
-keep public class com.google.android.gms.ads.** { public *; }
