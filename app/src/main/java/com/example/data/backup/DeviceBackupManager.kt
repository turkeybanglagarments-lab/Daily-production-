package com.example.data.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

class DeviceBackupManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val backupsDir: File
        get() = File(appContext.filesDir, "backups").apply { mkdirs() }

    fun isAutoBackupEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, true)

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
    }

    fun getLastAutoSnapshotHash(): String? = prefs.getString(KEY_LAST_AUTO_HASH, null)

    fun setLastAutoSnapshotHash(hash: String) {
        prefs.edit().putString(KEY_LAST_AUTO_HASH, hash).apply()
    }

    fun getLastDeviceBackupEpochMs(): Long = prefs.getLong(KEY_LAST_DEVICE_BACKUP_MS, 0L)

    fun getLastDriveBackupEpochMs(): Long = prefs.getLong(KEY_LAST_DRIVE_BACKUP_MS, 0L)

    fun recordDriveBackupEpochMs(epochMs: Long) {
        prefs.edit().putLong(KEY_LAST_DRIVE_BACKUP_MS, epochMs).apply()
    }

    fun isDriveConnected(): Boolean = prefs.getBoolean(KEY_DRIVE_CONNECTED, false)

    fun setDriveConnected(connected: Boolean) {
        prefs.edit().putBoolean(KEY_DRIVE_CONNECTED, connected).apply()
    }

    fun saveBackupToDevice(
        snapshot: DailyOpsBackupSnapshot,
        isAuto: Boolean = false,
        snapshotHash: String? = null
    ): BackupMetadataSummary {
        val rawJson = BackupSnapshotCodec.encode(snapshot)
        val fileName = if (isAuto) {
            "auto_${BackupSnapshotCodec.buildDefaultFileName(snapshot.createdAtEpochMs)}"
        } else {
            BackupSnapshotCodec.buildDefaultFileName(snapshot.createdAtEpochMs)
        }
        val outFile = File(backupsDir, fileName)
        outFile.writeText(rawJson, Charsets.UTF_8)

        pruneBackupsDir()

        var savedLocationLabel = "Device Storage"
        if (!isAuto) {
            val downloadsCopy = saveCopyToDownloads(fileName, rawJson)
            if (downloadsCopy) {
                savedLocationLabel = "Device + Downloads/DailyOps/Backups"
            }
        } else {
            savedLocationLabel = "Auto Device Snapshot"
        }

        val editor = prefs.edit().putLong(KEY_LAST_DEVICE_BACKUP_MS, snapshot.createdAtEpochMs)
        if (!snapshotHash.isNullOrBlank()) {
            editor.putString(KEY_LAST_AUTO_HASH, snapshotHash)
        }
        editor.apply()

        return BackupMetadataSummary(
            id = fileName,
            fileName = fileName,
            createdAtEpochMs = snapshot.createdAtEpochMs,
            totalDocsCount = snapshot.totalDocumentsCount,
            sizeBytes = outFile.length(),
            sourceLabel = savedLocationLabel
        )
    }

    fun listDeviceBackups(): List<BackupMetadataSummary> {
        val files = backupsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()
        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                val quick = runCatching {
                    BackupSnapshotCodec.tryReadQuickCounts(file.readText(Charsets.UTF_8))
                }.getOrNull()
                val isAuto = file.name.startsWith("auto_")
                BackupMetadataSummary(
                    id = file.name,
                    fileName = file.name,
                    createdAtEpochMs = quick?.first?.takeIf { it > 0L } ?: file.lastModified(),
                    totalDocsCount = quick?.second ?: 0,
                    sizeBytes = file.length(),
                    sourceLabel = if (isAuto) "Auto Snapshot" else "Manual Backup"
                )
            }
    }

    fun readDeviceBackup(fileName: String): DailyOpsBackupSnapshot {
        val target = File(backupsDir, fileName)
        require(target.exists() && target.isFile) { "Backup file not found on device." }
        return BackupSnapshotCodec.decode(target.readText(Charsets.UTF_8))
    }

    fun deleteDeviceBackup(fileName: String) {
        val target = File(backupsDir, fileName)
        if (target.exists() && target.isFile) {
            target.delete()
        }
    }

    fun exportToSafUri(uri: Uri, snapshot: DailyOpsBackupSnapshot): Long {
        val rawJson = BackupSnapshotCodec.encode(snapshot)
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(rawJson.toByteArray(Charsets.UTF_8))
        } ?: error("Could not write backup to selected file location.")
        prefs.edit().putLong(KEY_LAST_DEVICE_BACKUP_MS, snapshot.createdAtEpochMs).apply()
        return rawJson.toByteArray(Charsets.UTF_8).size.toLong()
    }

    fun importFromSafUri(uri: Uri): DailyOpsBackupSnapshot {
        val rawJson = appContext.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Could not read selected backup file.")
        return BackupSnapshotCodec.decode(rawJson)
    }

    private fun saveCopyToDownloads(fileName: String, rawJson: String): Boolean {
        return runCatching {
            val bytes = rawJson.toByteArray(Charsets.UTF_8)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = appContext.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/DailyOps/Backups")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: return false
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(
                    appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: appContext.filesDir,
                    "DailyOps/Backups"
                ).apply { mkdirs() }
                File(dir, fileName).writeBytes(bytes)
                true
            }
        }.getOrDefault(false)
    }

    private fun pruneBackupsDir() {
        val allFiles = backupsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return
        val autos = allFiles.filter { it.name.startsWith("auto_") }.sortedByDescending { it.lastModified() }
        autos.drop(MAX_AUTO_BACKUPS).forEach { it.delete() }
        val manuals = allFiles.filter { !it.name.startsWith("auto_") }.sortedByDescending { it.lastModified() }
        manuals.drop(MAX_MANUAL_BACKUPS).forEach { it.delete() }
    }

    private companion object {
        const val PREFS_NAME = "dailyops_backup_prefs"
        const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        const val KEY_LAST_AUTO_HASH = "last_auto_snapshot_hash"
        const val KEY_LAST_DEVICE_BACKUP_MS = "last_device_backup_ms"
        const val KEY_LAST_DRIVE_BACKUP_MS = "last_drive_backup_ms"
        const val KEY_DRIVE_CONNECTED = "drive_connected"
        const val MAX_AUTO_BACKUPS = 3
        const val MAX_MANUAL_BACKUPS = 10
    }
}
