package com.nan.driveautobackup.data.remote

import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveService @Inject constructor(@ApplicationContext private val context: Context) {
    data class StorageQuota(val limit: Long, val usage: Long)

    private val client = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .connectTimeout(20, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS).build()

    fun invalidateClient() = client.dispatcher.cancelAll()

    fun owner() = GoogleSignIn.getLastSignedInAccount(context)?.account?.name

    fun api(): DriveApi {
        val account = GoogleSignIn.getLastSignedInAccount(context)?.account ?: throw DriveError(401)
        var token: String? = null
        var expires = 0L
        return DriveApi(client, { refresh ->
            if (owner() != account.name) throw DriveError(401)
            try {
                if (refresh) token?.let { GoogleAuthUtil.clearToken(context, it) }
                if (refresh || token == null || System.nanoTime() >= expires) {
                    token = GoogleAuthUtil.getToken(context, account, "oauth2:https://www.googleapis.com/auth/drive.file")
                    expires = System.nanoTime() + TimeUnit.MINUTES.toNanos(40)
                }
                token ?: throw DriveError(401)
            } catch (_: GoogleAuthException) {
                throw DriveError(401)
            }
        })
    }

    suspend fun getStorageQuota(): StorageQuota? = withContext(Dispatchers.IO) {
        try {
            val quota = api().quota()
            StorageQuota(quota.optLong("limit"), quota.optLong("usage"))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) { null }
    }
}
