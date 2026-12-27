package com.example.data.backup

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupDocRecord(
    val id: String,
    val fields: Map<String, Any?>
)

data class DailyOpsBackupSnapshot(
    val version: Int = BACKUP_FORMAT_VERSION,
    val appName: String = BACKUP_APP_NAME,
    val userId: String,
    val userEmail: String = "",
    val createdAtIso: String,
    val createdAtEpochMs: Long,
    val collections: Map<String, List<BackupDocRecord>>,
    val profitSettings: BackupDocRecord? = null
) {
    val totalDocumentsCount: Int
        get() = collections.values.sumOf { it.size } + (if (profitSettings != null) 1 else 0)
}

data class BackupMetadataSummary(
    val id: String,
    val fileName: String,
    val createdAtEpochMs: Long,
    val totalDocsCount: Int,
    val sizeBytes: Long,
    val sourceLabel: String
)

data class BackupUiState(
    val autoDeviceBackupEnabled: Boolean = true,
    val isWorking: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastDeviceBackupEpochMs: Long = 0L,
    val lastDriveBackupEpochMs: Long = 0L,
    val isDriveConnected: Boolean = false,
    val deviceBackups: List<BackupMetadataSummary> = emptyList(),
    val driveBackups: List<BackupMetadataSummary> = emptyList()
)

object BackupSchema {
    const val BACKUP_FORMAT_VERSION = 1
    const val BACKUP_APP_NAME = "DailyOps"
    const val PROFIT_SETTINGS_DOC_ID = "profitConfig"

    val USER_COLLECTIONS = listOf(
        "items",
        "customerItemPrices",
        "regularPrices",
        "customers",
        "orders",
        "productions",
        "deliveries",
        "dailyProductions",
        "expenses",
        "rawMaterialEntries",
        "qcRecords"
    )
}

const val BACKUP_FORMAT_VERSION = BackupSchema.BACKUP_FORMAT_VERSION
const val BACKUP_APP_NAME = BackupSchema.BACKUP_APP_NAME

object BackupSnapshotCodec {

    private const val TS_SECONDS_KEY = "__ts"
    private const val TS_NANOS_KEY = "__ns"

    fun buildDefaultFileName(epochMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return "dailyops_backup_${fmt.format(Date(epochMs))}.json"
    }

    fun formatTimestampIso(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        return fmt.format(Date(epochMs))
    }

    fun formatDisplayDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "Never"
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return fmt.format(Date(epochMs))
    }

    fun encode(snapshot: DailyOpsBackupSnapshot): String {
        val root = linkedMapOf<String, Any?>(
            "version" to snapshot.version,
            "appName" to snapshot.appName,
            "userId" to snapshot.userId,
            "userEmail" to snapshot.userEmail,
            "createdAtIso" to snapshot.createdAtIso,
            "createdAtEpochMs" to snapshot.createdAtEpochMs,
            "totalDocsCount" to snapshot.totalDocumentsCount,
            "collections" to snapshot.collections.mapValues { (_, docs) ->
                docs.map { doc ->
                    linkedMapOf(
                        "id" to doc.id,
                        "fields" to doc.fields
                    )
                }
            }
        )
        if (snapshot.profitSettings != null) {
            root["profitSettings"] = linkedMapOf(
                "id" to snapshot.profitSettings.id,
                "fields" to snapshot.profitSettings.fields
            )
        }
        val sb = StringBuilder(4096)
        writeJsonValue(root, sb)
        return sb.toString()
    }

    fun decode(rawJson: String): DailyOpsBackupSnapshot {
        val parsed = JsonParser(rawJson).parseRoot()
        @Suppress("UNCHECKED_CAST")
        val root = parsed as? Map<String, Any?>
            ?: throw IllegalArgumentException("Selected file is not a valid JSON object.")

        val appName = root["appName"] as? String ?: ""
        require(appName == BACKUP_APP_NAME || root.containsKey("collections")) {
            "Selected file is not a valid DailyOps backup snapshot."
        }
        val version = (root["version"] as? Number)?.toInt() ?: BACKUP_FORMAT_VERSION
        val userId = root["userId"] as? String ?: ""
        val userEmail = root["userEmail"] as? String ?: ""
        val createdAtIso = root["createdAtIso"] as? String ?: ""
        val createdAtEpochMs = (root["createdAtEpochMs"] as? Number)?.toLong() ?: 0L

        @Suppress("UNCHECKED_CAST")
        val colsRaw = root["collections"] as? Map<String, Any?> ?: emptyMap()
        val collections = linkedMapOf<String, List<BackupDocRecord>>()
        colsRaw.forEach { (colName, listRaw) ->
            val items = listRaw as? List<*> ?: emptyList<Any?>()
            val docs = items.mapNotNull { entry ->
                @Suppress("UNCHECKED_CAST")
                val obj = entry as? Map<String, Any?> ?: return@mapNotNull null
                val id = obj["id"] as? String ?: ""
                if (id.isBlank()) return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                val fields = decodeMap(obj["fields"] as? Map<String, Any?> ?: emptyMap())
                BackupDocRecord(id = id, fields = fields)
            }
            collections[colName] = docs
        }

        @Suppress("UNCHECKED_CAST")
        val settingsRaw = root["profitSettings"] as? Map<String, Any?>
        val profitSettings = if (settingsRaw != null) {
            val id = (settingsRaw["id"] as? String)
                ?.takeIf { it.isNotBlank() }
                ?: BackupSchema.PROFIT_SETTINGS_DOC_ID
            @Suppress("UNCHECKED_CAST")
            val fields = decodeMap(settingsRaw["fields"] as? Map<String, Any?> ?: emptyMap())
            BackupDocRecord(id = id, fields = fields)
        } else {
            null
        }

        return DailyOpsBackupSnapshot(
            version = version,
            appName = BACKUP_APP_NAME,
            userId = userId,
            userEmail = userEmail,
            createdAtIso = createdAtIso,
            createdAtEpochMs = createdAtEpochMs,
            collections = collections,
            profitSettings = profitSettings
        )
    }

    fun tryReadQuickCounts(rawJson: String): Pair<Long, Int>? {
        return runCatching {
            val decoded = decode(rawJson)
            decoded.createdAtEpochMs to decoded.totalDocumentsCount
        }.getOrNull()
    }

    private fun writeJsonValue(value: Any?, sb: StringBuilder) {
        when (value) {
            null -> sb.append("null")
            is Timestamp -> {
                sb.append("{\"")
                sb.append(TS_SECONDS_KEY)
                sb.append("\":")
                sb.append(value.seconds)
                sb.append(",\"")
                sb.append(TS_NANOS_KEY)
                sb.append("\":")
                sb.append(value.nanoseconds)
                sb.append('}')
            }
            is Date -> {
                val sec = value.time / 1000L
                val nano = ((value.time % 1000L) * 1_000_000L).toInt()
                sb.append("{\"")
                sb.append(TS_SECONDS_KEY)
                sb.append("\":")
                sb.append(sec)
                sb.append(",\"")
                sb.append(TS_NANOS_KEY)
                sb.append("\":")
                sb.append(nano)
                sb.append('}')
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                value.forEach { (k, v) ->
                    if (k is String) {
                        if (!first) sb.append(',')
                        first = false
                        writeJsonString(k, sb)
                        sb.append(':')
                        writeJsonValue(v, sb)
                    }
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                value.forEach { item ->
                    if (!first) sb.append(',')
                    first = false
                    writeJsonValue(item, sb)
                }
                sb.append(']')
            }
            is Boolean -> sb.append(if (value) "true" else "false")
            is Byte, is Short, is Int, is Long -> sb.append(value.toString())
            is Double -> {
                if (value.isNaN() || value.isInfinite()) sb.append("null")
                else sb.append(value.toString())
            }
            is Float -> {
                if (value.isNaN() || value.isInfinite()) sb.append("null")
                else sb.append(value.toDouble().toString())
            }
            is Number -> sb.append(value.toDouble().toString())
            else -> writeJsonString(value.toString(), sb)
        }
    }

    private fun writeJsonString(text: String, sb: StringBuilder) {
        sb.append('"')
        for (i in 0 until text.length) {
            when (val ch = text[i]) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private fun decodeMap(rawMap: Map<String, Any?>): Map<String, Any?> {
        val result = linkedMapOf<String, Any?>()
        rawMap.forEach { (k, v) ->
            result[k] = decodeValue(v)
        }
        return result
    }

    private fun decodeValue(raw: Any?): Any? {
        return when (raw) {
            null -> null
            is Map<*, *> -> {
                val sec = raw[TS_SECONDS_KEY] as? Number
                val nano = raw[TS_NANOS_KEY] as? Number
                if (sec != null && nano != null && raw.size == 2) {
                    Timestamp(sec.toLong(), nano.toInt())
                } else {
                    @Suppress("UNCHECKED_CAST")
                    decodeMap(raw as Map<String, Any?>)
                }
            }
            is List<*> -> raw.map { decodeValue(it) }
            is Int -> raw.toLong()
            is Long, is Double, is Boolean, is String -> raw
            is Float -> raw.toDouble()
            else -> raw.toString()
        }
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true", true)
                'f' -> expectLiteral("false", false)
                'n' -> expectLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at index $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val code = src.substring(pos, pos + 4).toInt(16)
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            var isFloat = false
            while (pos < src.length) {
                val ch = src[pos]
                when {
                    ch in '0'..'9' -> pos++
                    ch == '.' || ch == 'e' || ch == 'E' || ch == '+' || ch == '-' -> {
                        if (ch == '.' || ch == 'e' || ch == 'E') isFloat = true
                        pos++
                    }
                    else -> break
                }
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDouble()
            } else {
                token.toLongOrNull() ?: token.toDouble()
            }
        }

        private fun <T> expectLiteral(literal: String, result: T): T {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at index $pos")
            }
            pos += literal.length
            return result
        }

        private fun expect(expected: Char) {
            skipWhitespace()
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos++
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun skipWhitespace() {
            while (pos < src.length) {
                when (src[pos]) {
                    ' ', '\t', '\r', '\n' -> pos++
                    else -> return
                }
            }
        }
    }
}
