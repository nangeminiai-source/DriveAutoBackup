# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /home/nan/Android/Sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.

# Keep Room
-keep class androidx.room.RoomDatabase { *; }
-keep class androidx.room.Room { *; }
-keep interface androidx.room.Dao { *; }

# Keep Dagger Hilt
-keep class com.nan.driveautobackup.DriveAutoBackupApp { *; }
-keep class dagger.hilt.android.internal.managers.ApplicationComponentManager { *; }

# Keep Worker
-keep class com.nan.driveautobackup.worker.BackupWorker { *; }

# Keep Google Client
-keep class com.google.api.services.drive.** { *; }
-keep class com.google.api.client.** { *; }
