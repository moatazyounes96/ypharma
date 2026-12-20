# PharmaDex R8 / ProGuard Rules

# Keep Room entities, DAOs, and generated database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.younes.pharmadex.reminders.data.** { *; }

# Keep SQLCipher native bindings
-keep class net.zetetic.** { *; }
-keep class net.sqlcipher.** { *; }

# Keep Kotlin Serialization & models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.younes.pharmadex.**$$serializer { *; }
-keepclassmembers class com.younes.pharmadex.** { *** Companion; }
-keepclasseswithmembers class com.younes.pharmadex.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep OkHttp / Firebase Messaging
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class com.younes.pharmadex.data.PushService { *; }

# Keep AppWidgetProvider & BroadcastReceivers referenced in AndroidManifest.xml
-keep class com.younes.pharmadex.reminders.alarm.** { *; }
-keep class com.younes.pharmadex.reminders.widget.** { *; }
