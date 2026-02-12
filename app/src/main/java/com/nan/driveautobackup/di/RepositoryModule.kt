package com.nan.driveautobackup.di

import com.nan.driveautobackup.data.repository.AuthRepository
import com.nan.driveautobackup.data.repository.AuthRepositoryImpl
import com.nan.driveautobackup.data.repository.FolderRepository
import com.nan.driveautobackup.data.repository.FolderRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindFolderRepository(
        folderRepositoryImpl: FolderRepositoryImpl
    ): FolderRepository
}
