package com.nan.driveautobackup.worker

import android.content.Context
import androidx.core.content.edit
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
    // Serializes manual and periodic jobs with restore and account cleanup.
    val lock = Mutex()
    val generation = AtomicLong()
    private val prefs = app.getSharedPreferences("backup_control", Context.MODE_PRIVATE)
    val paused = MutableStateFlow(prefs.getBoolean("paused", false))
    val status = MutableStateFlow("")
    @Volatile var signingOut = false

    @Synchronized fun bind(owner: String): Boolean {
        val saved = prefs.getString("owner", null)
        if (saved != null) return owner == saved
        // Synchronous persistence must succeed before reading a source for this account.
        val editor = prefs.edit()
        editor.putString("owner", owner)
        return editor.commit()
    }

    fun stop(pause: Boolean) {
        if (paused.value && !pause) return
        generation.incrementAndGet()
        paused.value = pause
        prefs.edit { putBoolean("paused", pause) }
        WorkManager.getInstance(app).cancelUniqueWork("manual_backup")
        drive.invalidateClient()
        status.value = if (pause) "Backup dijeda" else "Dihentikan. Jadwal otomatis tetap aktif."
    }

    fun resume() {
        paused.value = false
        prefs.edit { putBoolean("paused", false) }
        status.value = ""
    }

    fun clearOwner() {
        prefs.edit { clear() }
        paused.value = false
        status.value = ""
    }
}
