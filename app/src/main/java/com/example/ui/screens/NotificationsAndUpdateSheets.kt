package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.GithubReleaseInfo
import com.example.data.model.MediaType
import com.example.data.model.NotificationCategory
import com.example.data.model.SmartNotification
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraError
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSuccess
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    notifications: List<SmartNotification>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenMedia: (String, MediaType) -> Unit,
    onTriggerDigest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeyraSurface,
        contentColor = VeyraText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Notifications, null, tint = VeyraPrimary)
                    Text("Akıllı Bildirimler", style = MaterialTheme.typography.titleLarge, color = VeyraText)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = VeyraTextMuted)
                }
            }

            OutlinedButton(
                onClick = onTriggerDigest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = VeyraPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Günün Önerisi ve Sezon Hatırlatıcısı Oluştur", color = VeyraPrimary)
            }

            if (notifications.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VeyraSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Henüz bildirimin yok. Yukarıdaki butonla kişisel öneri özeti oluşturabilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeyraTextMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications, key = { it.id.ifBlank { "${it.title}_${it.createdAt?.nanoseconds}" } }) { notif ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VeyraSurfaceElevated,
                            border = BorderStroke(1.dp, if (!notif.read) VeyraPrimary.copy(alpha = 0.55f) else VeyraOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (!notif.read && notif.id.isNotBlank()) {
                                        onMarkRead(notif.id)
                                    }
                                    if (!notif.mediaId.isNullOrBlank()) {
                                        onDismiss()
                                        onOpenMedia(notif.mediaId, MediaType.safeFrom(notif.mediaType))
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = VeyraPrimaryContainer) {
                                        Text(
                                            text = NotificationCategory.safeFrom(notif.category).labelTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VeyraPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (!notif.read) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(VeyraPrimary)
                                        )
                                    }
                                }
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, color = VeyraText)
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GithubUpdateDialog(
    releaseInfo: GithubReleaseInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val targetUrl = (releaseInfo.apkDownloadUrl ?: releaseInfo.releasePageUrl).takeIf {
        it.startsWith("https://github.com/") || it.startsWith("https://objects.githubusercontent.com/")
    } ?: releaseInfo.releasePageUrl

    AlertDialog(
        onDismissRequest = {
            if (!releaseInfo.isMandatory) onDismiss()
        },
        containerColor = VeyraSurface,
        titleContentColor = VeyraText,
        textContentColor = VeyraTextMuted,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = VeyraPrimary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (releaseInfo.isUpdateAvailable) {
                        "Yeni VEYRA Sürümü: v${releaseInfo.versionName}"
                    } else {
                        "VEYRA Güncel (${releaseInfo.tagName})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = VeyraText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (releaseInfo.isMandatory) VeyraError.copy(alpha = 0.2f) else VeyraPrimaryContainer
                    ) {
                        Text(
                            text = if (releaseInfo.isMandatory) "Zorunlu Güncelleme" else "İsteğe Bağlı",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (releaseInfo.isMandatory) VeyraError else VeyraPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = VeyraSurfaceElevated) {
                        Text(
                            text = "Mevcut: v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeyraTextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (releaseInfo.apkName != null) {
                    val sizeMb = releaseInfo.apkSizeBytes?.let {
                        String.format(Locale.US, "%.1f MB", it / (1024.0 * 1024.0))
                    }.orEmpty()
                    Surface(shape = RoundedCornerShape(10.dp), color = VeyraSurfaceElevated) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(
                                text = "APK Paketi: ${releaseInfo.apkName} ${if (sizeMb.isNotBlank()) "($sizeMb)" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = VeyraSuccess
                            )
                            if (!releaseInfo.expectedSha256.isNullOrBlank()) {
                                Text(
                                    text = "SHA-256: ${releaseInfo.expectedSha256.take(24)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeyraTextMuted
                                )
                            }
                        }
                    }
                }
                Text("Değişiklik Notları", style = MaterialTheme.typography.labelLarge, color = VeyraPrimary)
                Text(
                    text = releaseInfo.changelog,
                    style = MaterialTheme.typography.bodySmall,
                    color = VeyraText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (targetUrl.startsWith("https://github.com/") ||
                        targetUrl.startsWith("https://objects.githubusercontent.com/")
                    ) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                        }
                    }
                    if (!releaseInfo.isMandatory) onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground)
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (releaseInfo.isUpdateAvailable) "GitHub'dan İndir & Güncelle" else "GitHub Release'i Aç")
            }
        },
        dismissButton = {
            if (!releaseInfo.isMandatory) {
                TextButton(onClick = onDismiss) {
                    Text("Daha Sonra", color = VeyraTextMuted)
                }
            }
        }
    )
}
