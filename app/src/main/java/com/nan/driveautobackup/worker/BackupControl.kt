package com.nan.driveautobackup.worker

import android.content.Context
import androidx.work.WorkManager
import com.nan.driveautobackup.data.remote.DriveService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupControl @Inject constructor(
    @ApplicationContext private val app: Context,
    private val drive: DriveService
) {
    val lock = Mutex()
    val generation = AtomicLong()
    private val prefs = app.getSharedPreferences("backup_control", Context.MODE_PRIVATE)
    val paused = MutableStateFlow(prefs.getBoolean("paused", false))
    val status = MutableStateFlow("")
    @Volatile var signingOut = false

    @Synchronized fun bind(owner: String): Boolean {
        val saved = prefs.getString("owner", null)
        if (saved != null) return owner == saved
        return prefs.edit().putString("owner", owner).commit()
    }

    fun stop(pause: Boolean) {
        generation.incrementAndGet()
        paused.value = pause
        prefs.edit().putBoolean("paused", pause).apply()
        WorkManager.getInstance(app).cancelUniqueWork("manual_backup")
        drive.invalidateClient()
        status.value = if (pause) "Backup dijeda" else "Dihentikan. Jadwal otomatis tetap aktif."
    }

    fun resume() {
        paused.value = false
        prefs.edit().putBoolean("paused", false).apply()
        status.value = ""
    }

    fun clearOwner() {
        prefs.edit().clear().apply()
        paused.value = false
        status.value = ""
    }
}
