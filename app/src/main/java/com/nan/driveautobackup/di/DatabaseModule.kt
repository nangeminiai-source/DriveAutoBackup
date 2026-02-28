package com.nan.driveautobackup.di

import android.content.Context
import androidx.room.Room
import com.nan.driveautobackup.data.local.AppDatabase
import com.nan.driveautobackup.data.local.BackupFolderDao
import com.nan.driveautobackup.data.local.FolderCacheDao
import com.nan.driveautobackup.data.local.ResumeSessionDao
import com.nan.driveautobackup.data.local.UploadLogDao
import com.nan.driveautobackup.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            Constants.DATABASE_NAME
        )
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .fallbackToDestructiveMigration() // Clear DB on schema change (fallback if migration fails)
            .build()
    }
    
    // Migration: Add per-folder settings columns for custom file type, size, and auto-delete
    private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN useGlobalSettings INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN filterImages INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN filterVideos INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN filterDocuments INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN filterAudio INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN filterOthers INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN minFileSize INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN maxFileSize INTEGER DEFAULT NULL")
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN autoDeleteAge INTEGER DEFAULT NULL")
        }
    }
    
    // Migration: Add createdAt column to backup_folders for stable ordering
    private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            // Add createdAt column with default value of current timestamp
            // Existing folders will get current time as createdAt (so they appear in current order)
            db.execSQL("ALTER TABLE backup_folders ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}")
        }
    }
    
    // Migration: Add folder_cache table for duplicate prevention
    private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS folder_cache (
                    folderPath TEXT NOT NULL PRIMARY KEY,
                    driveId TEXT NOT NULL,
                    createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}
                )
            """.trimIndent())
        }
    }
    
    // Migration: Add resume_sessions table for upload resume support
    private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS resume_sessions (
                    filePath TEXT NOT NULL PRIMARY KEY,
                    sessionUri TEXT NOT NULL,
                    fileName TEXT NOT NULL,
                    mimeType TEXT NOT NULL,
                    fileSize INTEGER NOT NULL,
                    parentFolderId TEXT,
                    bytesUploaded INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}
                )
            """.trimIndent())
        }
    }

    @Provides
    fun provideFolderDao(database: AppDatabase): BackupFolderDao {
        return database.folderDao()
    }

    @Provides
    fun provideLogDao(database: AppDatabase): UploadLogDao {
        return database.logDao()
    }
    
    @Provides
    fun provideFolderCacheDao(database: AppDatabase): FolderCacheDao {
        return database.folderCacheDao()
    }
    
    @Provides
    fun provideResumeSessionDao(database: AppDatabase): ResumeSessionDao {
        return database.resumeSessionDao()
    }
}
