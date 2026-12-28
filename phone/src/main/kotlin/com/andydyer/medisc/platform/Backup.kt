package com.andydyer.medisc.platform

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.ParcelFileDescriptor
import com.andydyer.medisc.shared.MeDiscJson
import kotlinx.serialization.Serializable
import java.io.File

/** What the app knows about the automatic backup. The backup does not contain this file. */
@Serializable
data class BackupState(val lastAskedMs: Long? = null, val tooLarge: Boolean = false) {
    /** [installedMs] is the time of the installation. A new app needs no warning. */
    fun isOld(nowMs: Long, installedMs: Long) = nowMs - maxOf(lastAskedMs ?: 0, installedMs) > MAX_AGE_MS

    companion object {
        private const val MAX_AGE_MS = 14L * 24 * 60 * 60 * 1000

        private fun file(context: Context) = File(context.noBackupFilesDir, "backup-state.json")

        fun read(context: Context): BackupState =
            runCatching { MeDiscJson.decodeFromString<BackupState>(file(context).readText()) }.getOrDefault(BackupState())

        fun write(context: Context, state: BackupState) = file(context).writeText(MeDiscJson.encodeToString(state))
    }
}

/** A full backup by Android. This class only records when Android asks, and if the data is too large. */
class MeDiscBackupAgent : BackupAgent() {
    override fun onFullBackup(data: FullBackupDataOutput) {
        BackupState.write(this, BackupState(lastAskedMs = System.currentTimeMillis()))
        super.onFullBackup(data)
    }

    override fun onQuotaExceeded(backupDataBytes: Long, quotaBytes: Long) {
        BackupState.write(this, BackupState.read(this).copy(tooLarge = true))
        super.onQuotaExceeded(backupDataBytes, quotaBytes)
    }

    // Only a key-value backup uses these two functions. This app always does a full backup.
    override fun onBackup(old: ParcelFileDescriptor?, data: BackupDataOutput?, new: ParcelFileDescriptor?) = Unit

    override fun onRestore(data: BackupDataInput?, appVersionCode: Int, newState: ParcelFileDescriptor?) = Unit
}
