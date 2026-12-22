# Keep source file and line numbers for readable release crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room database entities and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep Firebase Firestore / data model classes marked with @Keep or @IgnoreExtraProperties
-keep @androidx.annotation.Keep class * { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class com.example.data.cloud.** { *; }

# Keep Moshi reflection adapters if used
-keepclassmembers class com.squareup.moshi.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Credential Manager / Google Identity classes
-dontwarn com.google.android.gms.**
-dontwarn androidx.credentials.**
