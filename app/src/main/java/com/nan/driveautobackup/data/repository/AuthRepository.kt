package com.nan.driveautobackup.data.repository

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.sync.withLock
import com.nan.driveautobackup.data.local.SyncDao
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.nan.driveautobackup.data.local.BackupFolderDao
import com.nan.driveautobackup.data.local.FolderCacheDao
import com.nan.driveautobackup.data.local.UploadLogDao
import com.nan.driveautobackup.data.remote.DriveService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    fun getSignedInAccount(): GoogleSignInAccount?
    suspend fun signOut(): Boolean
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val googleSignInClient: GoogleSignInClient,
    private val folderDao: BackupFolderDao,
    private val logDao: UploadLogDao,
    private val folderCacheDao: FolderCacheDao,
    private val settingsRepository: SettingsRepository,
    private val sync: SyncDao,
    private val control: com.nan.driveautobackup.worker.BackupControl,
    private val driveService: DriveService
) : AuthRepository {

    override fun getSignedInAccount(): GoogleSignInAccount? {
        return GoogleSignIn.getLastSignedInAccount(context)
    }

    override suspend fun signOut(): Boolean {
        control.signingOut = true
        control.stop(true)
        return try {
            control.lock.withLock {
                val resolver = context.contentResolver
                resolver.persistedUriPermissions.forEach {
                    val mask = (if (it.isReadPermission) Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
                        (if (it.isWritePermission) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
                    runCatching { resolver.releasePersistableUriPermission(it.uri, mask) }
                }
                folderDao.deleteAllFolders()
                logDao.deleteAllLogs()
                folderCacheDao.deleteAll()
                sync.clearProofs()
                sync.clearPending()
                settingsRepository.clearAllSettings()
                googleSignInClient.signOut().await()
                control.clearOwner()
                true
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            control.status.value = "Logout gagal. Silakan ulangi."
            false
        } finally {
            control.signingOut = false
        }
    }
}
