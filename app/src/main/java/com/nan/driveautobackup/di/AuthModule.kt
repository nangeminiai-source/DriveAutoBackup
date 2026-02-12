package com.nan.driveautobackup.di

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.Scopes
import com.google.android.gms.common.api.Scope
import com.nan.driveautobackup.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AuthModule {

    @Provides
    @Singleton
    fun provideGoogleSignInClient(@ApplicationContext context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestEmail()
            .requestScopes(Scope("https://www.googleapis.com/auth/drive.file")) // Explicit string for clarity and safety
            // .requestIdToken(Constants.GOOGLE_CLIENT_ID) // IMPORTANT: For Drive API we need 'Offline Access' usually if using REST, but for Android Client Lib, account object is often enough.
            // However, Drive API V3 often requires the Account object directly. 
            // Let's stick to standard sign-in for now.
            .build()
        
        return GoogleSignIn.getClient(context, gso)
    }
}
