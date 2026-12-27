package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupMetadataSummary
import com.example.data.backup.BackupSnapshotCodec
import com.example.data.backup.BackupUiState
import com.example.ui.components.BackSubheaderButton
import com.example.ui.components.BackToHome3DButton
import com.example.ui.components.Floating3DIconBadge
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import java.util.Locale

private sealed interface BackupRestoreTarget {
    data class Device(val summary: BackupMetadataSummary) : BackupRestoreTarget
    data class Drive(val summary: BackupMetadataSummary) : BackupRestoreTarget
}

@Composable
fun BackupAndRestoreScreen(
    uiState: BackupUiState,
    userEmail: String?,
    onToggleAutoDeviceBackup: (Boolean) -> Unit,
    onBackupNowToDevice: () -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupJson: () -> Unit,
    onRestoreDeviceBackup: (BackupMetadataSummary) -> Unit,
    onDeleteDeviceBackup: (BackupMetadataSummary) -> Unit,
    onBackupNowToDrive: () -> Unit,
    onRefreshDriveBackups: () -> Unit,
    onRestoreDriveBackup: (BackupMetadataSummary) -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingRestore by remember { mutableStateOf<BackupRestoreTarget?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("backup_and_restore_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BackSubheaderButton(onClick = onBackToHome)
        }

        // Top Overview Status Card
        item {
            GlassNeonCard(
                cornerRadius = 22.dp,
                borderStart = NeonEmerald.copy(0.75f),
                borderEnd = NeonCyan.copy(0.75f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Floating3DIconBadge(
                            icon = Icons.Outlined.Backup,
                            primaryGlow = NeonEmerald,
                            secondaryGlow = NeonCyan,
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device & Google Drive Backup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Text(
                                text = "Backs up all Orders, Productions, Daily Prod, Raw Materials, QC, Deliveries, Customers & Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }

                    if (uiState.isWorking) {
                        LinearProgressIndicator(
                            color = NeonCyan,
                            trackColor = GlassNavyElevated,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    uiState.statusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeonEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonEmerald
                                )
                            }
                        }
                    }

                    uiState.errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeonRose.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonRose,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = GlassNavyElevated)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CosmicNavySurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Last Device Backup", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = BackupSnapshotCodec.formatDisplayDateTime(uiState.lastDeviceBackupEpochMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CosmicNavySurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Last Google Drive", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = BackupSnapshotCodec.formatDisplayDateTime(uiState.lastDriveBackupEpochMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald
                                )
                            }
                        }
                    }

                    // Auto Device Backup Switch
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CosmicNavySurface.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, GlassNavyElevated),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Backup on Device",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = "Quietly saves an offline snapshot after edits without draining battery.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.autoDeviceBackupEnabled,
                                onCheckedChange = onToggleAutoDeviceBackup,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF04141D),
                                    checkedTrackColor = NeonEmerald
                                ),
                                modifier = Modifier.testTag("auto_device_backup_switch")
                            )
                        }
                    }
                }
            }
        }

        // Device Backup & JSON Export/Import Section
        item {
            GlassNeonCard(
                cornerRadius = 20.dp,
                borderStart = NeonCyan.copy(0.6f),
                borderEnd = NeonBlue.copy(0.6f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneAndroid,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "This Device Storage",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Text(
                                text = "Saves locally + Downloads/DailyOps/Backups",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                        }
                    }

                    FuturisticGradientButton(
                        text = if (uiState.isWorking) "Backing up..." else "Backup Now to Device",
                        icon = Icons.Outlined.SaveAlt,
                        enabled = !uiState.isWorking,
                        gradientColors = listOf(NeonCyan, NeonBlue),
                        contentColor = Color(0xFF04141D),
                        onClick = onBackupNowToDevice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_device_now_button")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportBackupJson,
                            enabled = !uiState.isWorking,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_backup_json_button")
                        ) {
                            Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onImportBackupJson,
                            enabled = !uiState.isWorking,
                            border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrestigeGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_backup_json_button")
                        ) {
                            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON", maxLines = 1)
                        }
                    }

                    if (uiState.deviceBackups.isNotEmpty()) {
                        HorizontalDivider(color = GlassNavyElevated)
                        Text(
                            text = "Saved Device Snapshots (${uiState.deviceBackups.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        items(uiState.deviceBackups, key = { "dev_${it.id}" }) { summary ->
            BackupSummaryRowCard(
                summary = summary,
                accent = NeonCyan,
                enabled = !uiState.isWorking,
                onRestore = { pendingRestore = BackupRestoreTarget.Device(summary) },
                onDelete = { onDeleteDeviceBackup(summary) }
            )
        }

        // Google Drive Backup Section
        item {
            GlassNeonCard(
                cornerRadius = 20.dp,
                borderStart = NeonEmerald.copy(0.65f),
                borderEnd = CyberPurple.copy(0.65f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = NeonEmerald
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive Cloud Backup",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Text(
                                text = userEmail?.takeIf { it.isNotBlank() }?.let { "Folder: DailyOps Backups ($it)" }
                                    ?: "Folder: DailyOps Backups in your Google Drive",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FuturisticGradientButton(
                            text = if (uiState.isWorking) "Syncing..." else "Backup to Google Drive",
                            icon = Icons.Outlined.CloudUpload,
                            enabled = !uiState.isWorking,
                            gradientColors = listOf(NeonEmerald, NeonCyan),
                            contentColor = Color(0xFF04141D),
                            onClick = onBackupNowToDrive,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("backup_google_drive_button")
                        )
                        OutlinedButton(
                            onClick = onRefreshDriveBackups,
                            enabled = !uiState.isWorking,
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 48.dp)
                                .testTag("refresh_google_drive_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Load List", maxLines = 1)
                        }
                    }

                    if (uiState.driveBackups.isNotEmpty()) {
                        HorizontalDivider(color = GlassNavyElevated)
                        Text(
                            text = "Google Drive Backups (${uiState.driveBackups.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonEmerald
                        )
                    }
                }
            }
        }

        items(uiState.driveBackups, key = { "drv_${it.id}" }) { summary ->
            BackupSummaryRowCard(
                summary = summary,
                accent = NeonEmerald,
                enabled = !uiState.isWorking,
                onRestore = { pendingRestore = BackupRestoreTarget.Drive(summary) },
                onDelete = null
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            BackToHome3DButton(onClick = onBackToHome)
        }
    }

    pendingRestore?.let { target ->
        val summary = when (target) {
            is BackupRestoreTarget.Device -> target.summary
            is BackupRestoreTarget.Drive -> target.summary
        }
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = CosmicNavySurface,
            title = {
                Text("Restore Backup Snapshot?", color = TextIcePrimary)
            },
            text = {
                Text(
                    "This will restore ${summary.totalDocsCount} record(s) from ${summary.fileName} (${BackupSnapshotCodec.formatDisplayDateTime(summary.createdAtEpochMs)}) into your active DailyOps workspace.",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestore = null
                        when (target) {
                            is BackupRestoreTarget.Device -> onRestoreDeviceBackup(summary)
                            is BackupRestoreTarget.Drive -> onRestoreDriveBackup(summary)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color(0xFF04141D)),
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("Restore Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text("Cancel", color = TextNebulaMuted)
                }
            }
        )
    }
}

@Composable
private fun BackupSummaryRowCard(
    summary: BackupMetadataSummary,
    accent: Color,
    enabled: Boolean,
    onRestore: () -> Unit,
    onDelete: (() -> Unit)?
) {
    GlassNeonCard(
        cornerRadius = 16.dp,
        borderStart = accent.copy(0.45f),
        borderEnd = GlassNavyElevated,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (onDelete == null) Icons.Outlined.CloudDownload else Icons.Outlined.SaveAlt,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.fileName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = TextIcePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeKb = (summary.sizeBytes / 1024.0).coerceAtLeast(0.1)
                val meta = buildString {
                    append(BackupSnapshotCodec.formatDisplayDateTime(summary.createdAtEpochMs))
                    if (summary.totalDocsCount > 0) append(" • ${summary.totalDocsCount} docs")
                    if (summary.sizeBytes > 0L) append(String.format(Locale.US, " • %.1f KB", sizeKb))
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary.sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            OutlinedButton(
                onClick = onRestore,
                enabled = enabled,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Restore", style = MaterialTheme.typography.labelMedium)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, enabled = enabled) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete snapshot",
                        tint = NeonRose
                    )
                }
            }
        }
    }
}
