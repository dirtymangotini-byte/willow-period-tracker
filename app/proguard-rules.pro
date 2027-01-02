# Willow R8 rules

-keepattributes *Annotation*, Signature, Exceptions, InnerClasses, EnclosingMethod

# Keep Room entities, DAOs and database.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.SharedSQLiteStatement { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class * {
  @androidx.room.* <fields>;
  @androidx.room.* <methods>;
}

# Keep SQLCipher native entry points.
-keep class net.sqlcipher.** { *; }
-keep class net.zetetic.** { *; }

# Keep Health Connect models.
-keep class androidx.health.connect.client.** { *; }

# Keep Compose.
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Keep data classes used by serialization/backup (Gson not used, but safe).
-keepclassmembers class * {
  @androidx.room.* <methods>;
}

# Keep enum values.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Android entry points referenced by the manifest.
-keep class com.mangotini.willow.MainActivity { *; }
-keep class com.mangotini.willow.WillowApp { *; }
-keep class com.mangotini.willow.HealthPermissionsRationaleActivity { *; }
-keep class com.mangotini.willow.notifications.Reminders$* { *; }
-keep class com.mangotini.willow.widget.CalendarWidgetProvider { *; }
-keep class * extends android.app.Application { *; }
-keep class * extends android.app.Activity { *; }
-keep class * extends android.app.Service { *; }
-keep class * extends android.content.BroadcastReceiver { *; }

-dontwarn javax.lang.model.**
-dontwarn com.google.errorprone.**
-dontwarn org.conscrypt.**