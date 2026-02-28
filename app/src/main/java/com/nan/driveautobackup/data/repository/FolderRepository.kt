package com.nan.driveautobackup.data.repository

import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.local.BackupFolderDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface FolderRepository {
    fun getAllFolders(): Flow<List<BackupFolder>>
    suspend fun addFolder(folder: BackupFolder)
    suspend fun deleteFolder(folder: BackupFolder)
    suspend fun toggleFolder(folder: BackupFolder)
    suspend fun updateFolderSettings(folder: BackupFolder)
}

@Singleton
class FolderRepositoryImpl @Inject constructor(
    private val folderDao: BackupFolderDao
) : FolderRepository {

    override fun getAllFolders(): Flow<List<BackupFolder>> {
        return folderDao.getAllFolders()
    }

    override suspend fun addFolder(folder: BackupFolder) {
        folderDao.insertFolder(folder)
    }

    override suspend fun deleteFolder(folder: BackupFolder) {
        folderDao.deleteFolder(folder)
    }

    override suspend fun toggleFolder(folder: BackupFolder) {
        folderDao.updateFolder(folder.copy(isEnabled = !folder.isEnabled))
    }
    
    override suspend fun updateFolderSettings(folder: BackupFolder) {
        folderDao.updateFolder(folder)
    }
}
