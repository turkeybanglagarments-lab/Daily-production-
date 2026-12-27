package com.example.data.backup

import android.app.Activity
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthOutcome
}

class DriveUnauthorizedException(message: String) : Exception(message)

object GoogleDriveBackupManager {

    private const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val BACKUP_FOLDER_NAME = "DailyOps Backups"
    private const val PROP_DOCS_COUNT = "dailyopsDocs"
    private const val PROP_CREATED_MS = "dailyopsCreatedMs"

    suspend fun authorizeDriveAccess(activity: Activity): DriveAuthOutcome {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()
        val result = Identity.getAuthorizationClient(activity).authorize(request).await()
        return if (result.hasResolution() && result.pendingIntent != null) {
            DriveAuthOutcome.NeedsConsent(result.pendingIntent!!.intentSender)
        } else {
            val token = result.accessToken
            require(!token.isNullOrBlank()) { "Google Drive access token unavailable." }
            DriveAuthOutcome.Authorized(token)
        }
    }

    suspend fun uploadBackup(
        accessToken: String,
        snapshot: DailyOpsBackupSnapshot
    ): BackupMetadataSummary = withContext(Dispatchers.IO) {
        val folderId = ensureBackupFolder(accessToken)
        val fileName = BackupSnapshotCodec.buildDefaultFileName(snapshot.createdAtEpochMs)
        val rawJson = BackupSnapshotCodec.encode(snapshot)
        val boundary = "dailyops_${System.currentTimeMillis()}"

        val metadataJson = JSONObject().apply {
            put("name", fileName)
            put("mimeType", "application/json")
            put("parents", JSONArray().apply { put(folderId) })
            put("appProperties", JSONObject().apply {
                put(PROP_DOCS_COUNT, snapshot.totalDocumentsCount.toString())
                put(PROP_CREATED_MS, snapshot.createdAtEpochMs.toString())
            })
        }.toString()

        val url = URL(
            "https://www.googleapis.com/upload/drive/v3/files" +
                "?uploadType=multipart&fields=id,name,size,modifiedTime,appProperties"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 40_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        }

        try {
            BufferedOutputStream(conn.outputStream).use { out ->
                val partHeader1 = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
                val partHeader2 = "\r\n--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
                val closing = "\r\n--$boundary--\r\n"
                out.write(partHeader1.toByteArray(Charsets.UTF_8))
                out.write(metadataJson.toByteArray(Charsets.UTF_8))
                out.write(partHeader2.toByteArray(Charsets.UTF_8))
                out.write(rawJson.toByteArray(Charsets.UTF_8))
                out.write(closing.toByteArray(Charsets.UTF_8))
                out.flush()
            }

            val body = readResponseOrThrow(conn, "Upload backup to Google Drive")
            val json = JSONObject(body)
            parseDriveFileMetadata(json, rawJson.toByteArray(Charsets.UTF_8).size.toLong())
        } finally {
            conn.disconnect()
        }
    }

    suspend fun listBackups(accessToken: String): List<BackupMetadataSummary> = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode(
            "mimeType = 'application/json' and name contains 'dailyops_backup_' and trashed = false",
            "UTF-8"
        )
        val fields = URLEncoder.encode("files(id,name,size,modifiedTime,appProperties)", "UTF-8")
        val url = URL(
            "https://www.googleapis.com/drive/v3/files?q=$query&orderBy=modifiedTime%20desc&pageSize=20&fields=$fields"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }

        try {
            val body = readResponseOrThrow(conn, "List Google Drive backups")
            val filesArr = JSONObject(body).optJSONArray("files") ?: JSONArray()
            buildList {
                for (i in 0 until filesArr.length()) {
                    val item = filesArr.optJSONObject(i) ?: continue
                    add(parseDriveFileMetadata(item, 0L))
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadBackup(
        accessToken: String,
        fileId: String
    ): DailyOpsBackupSnapshot = withContext(Dispatchers.IO) {
        val encodedId = URLEncoder.encode(fileId, "UTF-8")
        val url = URL("https://www.googleapis.com/drive/v3/files/$encodedId?alt=media")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 40_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }

        try {
            val rawJson = readResponseOrThrow(conn, "Download backup from Google Drive")
            BackupSnapshotCodec.decode(rawJson)
        } finally {
            conn.disconnect()
        }
    }

    private fun ensureBackupFolder(accessToken: String): String {
        val query = URLEncoder.encode(
            "name = '$BACKUP_FOLDER_NAME' and mimeType = 'application/vnd.google-apps.folder' and trashed = false",
            "UTF-8"
        )
        val searchUrl = URL("https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,name)")
        val searchConn = (searchUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val body = readResponseOrThrow(searchConn, "Find DailyOps backup folder in Drive")
            val files = JSONObject(body).optJSONArray("files")
            if (files != null && files.length() > 0) {
                val existingId = files.optJSONObject(0)?.optString("id").orEmpty()
                if (existingId.isNotBlank()) return existingId
            }
        } finally {
            searchConn.disconnect()
        }

        val createUrl = URL("https://www.googleapis.com/drive/v3/files?fields=id")
        val createConn = (createUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        try {
            val payload = JSONObject().apply {
                put("name", BACKUP_FOLDER_NAME)
                put("mimeType", "application/vnd.google-apps.folder")
            }.toString()
            createConn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val created = readResponseOrThrow(createConn, "Create DailyOps backup folder in Drive")
            return JSONObject(created).getString("id")
        } finally {
            createConn.disconnect()
        }
    }

    private fun parseDriveFileMetadata(obj: JSONObject, fallbackSize: Long): BackupMetadataSummary {
        val props = obj.optJSONObject("appProperties")
        val docsCount = props?.optString(PROP_DOCS_COUNT)?.toIntOrNull() ?: 0
        val createdPropMs = props?.optString(PROP_CREATED_MS)?.toLongOrNull() ?: 0L
        val modifiedEpoch = if (createdPropMs > 0L) {
            createdPropMs
        } else {
            parseRfc3339Epoch(obj.optString("modifiedTime", ""))
        }
        val sizeBytes = obj.optString("size").toLongOrNull() ?: fallbackSize
        return BackupMetadataSummary(
            id = obj.optString("id", ""),
            fileName = obj.optString("name", "dailyops_backup.json"),
            createdAtEpochMs = modifiedEpoch,
            totalDocsCount = docsCount,
            sizeBytes = sizeBytes,
            sourceLabel = "Google Drive"
        )
    }

    private fun parseRfc3339Epoch(raw: String): Long {
        if (raw.isBlank()) return 0L
        val cleaned = raw.replace(Regex("\\.\\d+Z$"), "Z")
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(cleaned)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun readResponseOrThrow(conn: HttpURLConnection, action: String): String {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
        if (code == 401) {
            throw DriveUnauthorizedException("Google Drive authorization expired. Please reconnect Drive.")
        }
        if (code !in 200..299) {
            val parsedErr = runCatching {
                JSONObject(text).optJSONObject("error")?.optString("message").orEmpty()
            }.getOrDefault("")
            throw IllegalStateException(
                parsedErr.ifBlank { "$action failed (HTTP $code)" }
            )
        }
        return text
    }
}
