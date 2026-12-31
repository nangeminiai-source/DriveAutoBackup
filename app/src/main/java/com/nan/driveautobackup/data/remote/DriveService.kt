package com.nan.driveautobackup.data.remote

import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveService @Inject constructor(@ApplicationContext private val context: Context) {
    data class StorageQuota(val limit: Long, val usage: Long) {
        val remaining get() = if (limit > 0) (limit - usage).coerceAtLeast(0L) else null
        val fraction get() = if (limit > 0) (usage.toFloat() / limit).coerceIn(0f, 1f) else 0f
    }

    private val quotas = QuotaCache()

    private val client = OkHttpClient.Builder()
        .dns(DriveDns())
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
            val account = owner() ?: return@withContext null
            quotas.get(account) {
                val quota = api().quota()
                check(owner() == account)
                StorageQuota(quota.optLong("limit"), quota.getLong("usage").coerceAtLeast(0L))
            }.takeIf { owner() == account }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) { null }
    }
}

// Dashboard and Account share a request. Store no credentials and never reuse quota across accounts.
internal class QuotaCache(private val now: () -> Long = { System.nanoTime() }) {
    private val lock = Mutex()
    private var saved: DriveService.StorageQuota? = null
    private var account: String? = null
    private var fetched = 0L

    suspend fun get(owner: String, fetch: suspend () -> DriveService.StorageQuota): DriveService.StorageQuota =
        lock.withLock {
            val hit = saved
            if (hit != null && account == owner && now() - fetched in 0 until TimeUnit.MINUTES.toNanos(5))
                return@withLock hit
            fetch().also {
                saved = it
                account = owner
                fetched = now()
            }
        }
}
