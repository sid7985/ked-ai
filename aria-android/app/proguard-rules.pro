# ═══════════════════════════════════════════════════════════
# ARIA ProGuard / R8 Rules
# ═══════════════════════════════════════════════════════════

# ── Room Database ──
-keep class com.arkai.aria.data.db.entities.** { *; }
-keep class com.arkai.aria.data.db.dao.** { *; }
-keep class com.arkai.aria.data.db.AriaDatabase { *; }
-keep class com.arkai.aria.data.db.dao.CategoryStat { *; }

# ── kotlinx.serialization ──
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Keep @Serializable data classes
-keep,includedescriptorclasses class com.arkai.aria.ml.**$$serializer { *; }
-keepclassmembers class com.arkai.aria.ml.** {
    *** Companion;
}

# ── Retrofit ──
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class com.arkai.aria.ml.GeminiApiService { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# ── Hilt / Dagger ──
-dontwarn dagger.hilt.internal.**
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# ── SQLCipher ──
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# ── Health Connect ──
-keep class androidx.health.connect.** { *; }
-dontwarn androidx.health.connect.**

# ── WorkManager + Hilt Workers ──
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class com.arkai.aria.health.HealthSyncWorker { *; }
-keep class com.arkai.aria.automation.RoutineWorker { *; }
-keep class com.arkai.aria.automation.ReminderWorker { *; }

# ── Firebase / Crashlytics ──
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
-dontwarn com.google.firebase.**

# ── RevenueCat ──
-keep class com.revenuecat.** { *; }
-dontwarn com.revenuecat.**

# ── TensorFlow Lite ──
-dontwarn org.tensorflow.**
-keep class org.tensorflow.** { *; }

# ── General ──
-keepnames class * implements java.io.Serializable
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# ── DataStore ──
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }

# ── Kotlin Coroutines ──
-dontwarn kotlinx.coroutines.**
