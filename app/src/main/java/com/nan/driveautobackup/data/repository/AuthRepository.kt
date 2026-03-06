package com.nan.driveautobackup.data.repository

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.nan.driveautobackup.data.local.BackupFolderDao
import com.nan.driveautobackup.data.local.FolderCacheDao
import com.nan.driveautobackup.data.local.ResumeSessionDao
import com.nan.driveautobackup.data.local.UploadLogDao
import com.nan.driveautobackup.data.remote.DriveService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    fun getSignedInAccount(): GoogleSignInAccount?
    suspend fun signOut()
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val googleSignInClient: GoogleSignInClient,
    private val folderDao: BackupFolderDao,
    private val logDao: UploadLogDao,
    private val folderCacheDao: FolderCacheDao,
    private val settingsRepository: SettingsRepository,
    private val resumeSessionDao: ResumeSessionDao,
    private val driveService: DriveService
) : AuthRepository {

    override fun getSignedInAccount(): GoogleSignInAccount? {
        return GoogleSignIn.getLastSignedInAccount(context)
    }

    override suspend fun signOut() {
        try {
            // 0. Invalidate cached Drive client (prevent stale credentials)
            driveService.invalidateClient()
            
            // 1. Clear all local data (FAST - Local DB/Disk)
            folderDao.deleteAllFolders()
            logDao.deleteAllLogs()
            folderCacheDao.deleteAll()
            resumeSessionDao.deleteAll()
            settingsRepository.clearAllSettings()
            
            // 2. Google Sign Out (SLOW - Network)
            // Reverting to safe await as requested by user.
            googleSignInClient.signOut().await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
