package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.BuildConfig
import com.example.data.model.AgeRatingPreference
import com.example.data.model.CatalogSourceStatus
import com.example.data.model.PacingPreference
import com.example.data.model.RealismPreference
import com.example.data.model.TwistPreference
import com.example.data.model.UserProfile
import com.example.data.model.UserStats
import com.example.data.repository.NotificationHelper
import com.example.ui.state.UpdateUiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraError
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSuccess
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraTertiary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import com.example.ui.theme.VeyraWarning
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile?,
    stats: UserStats,
    catalogStatus: CatalogSourceStatus,
    updateState: UpdateUiState,
    unreadNotificationsCount: Int,
    onEditPreferences: () -> Unit,
    onOpenPlatformSelection: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenNotifications: () -> Unit,
    onUpdateNotifications: (enabled: Boolean, dailyPick: Boolean, newSeason: Boolean) -> Unit,
    onTriggerNotificationDigest: () -> Unit,
    onCheckGithubUpdates: () -> Unit,
    onSaveGithubRepo: (owner: String, repo: String) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var hasOsPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var pendingNotificationValues by remember { mutableStateOf<Triple<Boolean, Boolean, Boolean>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasOsPermission = granted
        val pending = pendingNotificationValues
        pendingNotificationValues = null
        if (granted && pending != null) {
            onUpdateNotifications(pending.first, pending.second, pending.third)
        } else if (!granted && pending != null) {
            onUpdateNotifications(false, pending.second, pending.third)
        }
    }

    var ownerInput by remember(updateState.repoOwner) { mutableStateOf(updateState.repoOwner) }
    var repoInput by remember(updateState.repoName) { mutableStateOf(updateState.repoName) }
    var showRepoEditor by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasOsPermission = NotificationHelper.hasNotificationPermission(context)
    }

    fun requestAndSaveNotifications(enabled: Boolean, dailyPick: Boolean, newSeason: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingNotificationValues = Triple(enabled, dailyPick, newSeason)
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onUpdateNotifications(enabled, dailyPick, newSeason)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
            .testTag("profile_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Profil & Ayarlar",
                style = MaterialTheme.typography.headlineMedium,
                color = VeyraText
            )
        }

        // Google User Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VeyraSurface,
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = profile?.displayName ?: "Kullanıcı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(VeyraPrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = VeyraPrimary, modifier = Modifier.size(30.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = profile?.displayName?.ifBlank { "VEYRA İzleyicisi" } ?: "VEYRA İzleyicisi",
                            style = MaterialTheme.typography.titleMedium,
                            color = VeyraText
                        )
                        if (!profile?.email.isNullOrBlank()) {
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = VeyraTextMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VeyraPrimaryContainer
                        ) {
                            Text(
                                text = "Google Hesabı • Bulut Senkronize",
                                style = MaterialTheme.typography.labelSmall,
                                color = VeyraPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Stats Shortcut Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VeyraSurface,
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.BarChart, null, tint = VeyraPrimary)
                            Text("Sinema İstatistiklerin", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                        }
                        OutlinedButton(
                            onClick = onOpenStats,
                            modifier = Modifier.testTag("profile_open_stats_button")
                        ) {
                            Text("Detaylar", color = VeyraPrimary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniStatChip("Film", "${stats.totalMoviesWatched}", Modifier.weight(1f))
                        MiniStatChip("Dizi", "${stats.totalSeriesWatched}", Modifier.weight(1f))
                        MiniStatChip("Bölüm", "${stats.totalEpisodesWatched}", Modifier.weight(1f))
                        MiniStatChip(
                            "Puan",
                            if (stats.ratedCount > 0) String.format(Locale.US, "%.1f", stats.averageRating) else "-",
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Personalization & Platforms Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VeyraSurface,
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Zevk Profili ve Platformlar", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                        OutlinedButton(
                            onClick = onEditPreferences,
                            modifier = Modifier.testTag("profile_edit_preferences_button")
                        ) {
                            Icon(Icons.Rounded.Edit, null, tint = VeyraPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Düzenle", color = VeyraPrimary)
                        }
                    }

                    val twist = TwistPreference.safeFrom(profile?.twistPreference).label
                    val realism = RealismPreference.safeFrom(profile?.realismPreference).label
                    val pacing = PacingPreference.safeFrom(profile?.pacingPreference).label
                    val age = AgeRatingPreference.safeFrom(profile?.ageRatingPreference).label

                    Text(
                        text = "Hikâye Tercihi: $twist • $realism • $pacing ($age)",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraTextMuted
                    )

                    val genres = ((profile?.movieGenres.orEmpty()) + (profile?.seriesGenres.orEmpty())).distinct()
                    if (genres.isNotEmpty()) {
                        Text("Favori Türler", style = MaterialTheme.typography.labelLarge, color = VeyraPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            genres.take(8).forEach { g ->
                                Surface(shape = RoundedCornerShape(8.dp), color = VeyraSurfaceElevated) {
                                    Text(g, style = MaterialTheme.typography.labelSmall, color = VeyraText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }

                    val platforms = profile?.selectedPlatforms.orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("İzleme Platformların", style = MaterialTheme.typography.labelLarge, color = VeyraPrimary)
                        OutlinedButton(
                            onClick = onOpenPlatformSelection,
                            modifier = Modifier.testTag("profile_manage_platforms_button")
                        ) {
                            Text("Platformları Yönet", color = VeyraPrimary)
                        }
                    }
                    if (platforms.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            platforms.forEach { plat ->
                                Surface(shape = RoundedCornerShape(8.dp), color = VeyraPrimaryContainer) {
                                    Text(plat, style = MaterialTheme.typography.labelSmall, color = VeyraText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Henüz platform seçmedin. İzlediğin servisleri seçerek önerilerini özelleştirebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeyraTextMuted
                        )
                    }
                }
            }
        }

        // Smart Notifications Settings
        item {
            val notifEnabled = profile?.notificationsEnabled ?: true
            val dailyEnabled = profile?.dailyPickNotifications ?: true
            val seasonEnabled = profile?.newSeasonNotifications ?: true

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VeyraSurface,
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = VeyraPrimary)
                            Text("Akıllı Bildirimler", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                        }
                        OutlinedButton(onClick = onOpenNotifications) {
                            Text("Kutu ($unreadNotificationsCount)", color = VeyraPrimary)
                        }
                    }

                    NotificationToggleRow(
                        title = "Bildirimleri Etkinleştir",
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasOsPermission) {
                            "Android bildirim izni henüz verilmedi — açmak için dokunun"
                        } else {
                            "Tür eşleşmesi ve izleme takibi uyarıları"
                        },
                        checked = notifEnabled,
                        onCheckedChange = { requestAndSaveNotifications(it, dailyEnabled, seasonEnabled) }
                    )
                    NotificationToggleRow(
                        title = "Günün Kişisel Önerisi",
                        subtitle = "Sana yüksek uyumlu günlük tek yapım önerisi",
                        checked = dailyEnabled && notifEnabled,
                        onCheckedChange = { requestAndSaveNotifications(notifEnabled, it, seasonEnabled) }
                    )
                    NotificationToggleRow(
                        title = "Yeni Sezon & Dizi Hatırlatıcısı",
                        subtitle = "İzlediğin dizilerde kaldığın bölüm ve sezon takibi",
                        checked = seasonEnabled && notifEnabled,
                        onCheckedChange = { requestAndSaveNotifications(notifEnabled, dailyEnabled, it) }
                    )

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onTriggerNotificationDigest()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trigger_digest_button")
                    ) {
                        Text("Anlık Akıllı Öneri Bildirimi Gönder", color = VeyraText)
                    }
                }
            }
        }

        // GitHub Releases & Update Checker Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VeyraSurface,
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.SystemUpdate, null, tint = VeyraPrimary)
                            Column {
                                Text("Uygulama Sürümü & GitHub", style = MaterialTheme.typography.titleMedium, color = VeyraText)
                                Text("Mevcut Sürüm: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = VeyraPrimary)
                            }
                        }
                        OutlinedButton(onClick = { showRepoEditor = !showRepoEditor }) {
                            Text(if (showRepoEditor) "Gizle" else "Depo", color = VeyraTextMuted)
                        }
                    }

                    Text(
                        text = "Kaynak Depo: ${updateState.repoOwner}/${updateState.repoName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeyraTextMuted
                    )

                    if (showRepoEditor) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ownerInput,
                                onValueChange = { ownerInput = it },
                                label = { Text("Owner") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = repoInput,
                                onValueChange = { repoInput = it },
                                label = { Text("Repo") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveGithubRepo(ownerInput, repoInput)
                                showRepoEditor = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Depoyu Kaydet ve Kontrol Et", color = VeyraPrimary)
                        }
                    }

                    val releaseInfo = updateState.releaseInfo
                    if (releaseInfo != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (releaseInfo.isUpdateAvailable) VeyraPrimaryContainer else VeyraSurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (releaseInfo.isUpdateAvailable) {
                                            "Yeni Sürüm Hazır: v${releaseInfo.versionName}"
                                        } else {
                                            "VEYRA Güncel (${releaseInfo.tagName})"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (releaseInfo.isUpdateAvailable) VeyraPrimary else VeyraSuccess
                                    )
                                    if (releaseInfo.publishedAt.isNotBlank()) {
                                        Text(
                                            text = "Yayınlanma: ${releaseInfo.publishedAt}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VeyraTextMuted
                                        )
                                    }
                                }
                                OutlinedButton(onClick = onOpenUpdateDialog) {
                                    Text("Detay", color = VeyraText)
                                }
                            }
                        }
                    }

                    if (updateState.errorMessage != null) {
                        Text(updateState.errorMessage, style = MaterialTheme.typography.bodySmall, color = VeyraWarning)
                    }

                    Button(
                        onClick = onCheckGithubUpdates,
                        enabled = !updateState.isChecking,
                        colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_github_updates_button")
                    ) {
                        if (updateState.isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VeyraBackground)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GitHub kontrol ediliyor...")
                        } else {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Güncellemeleri Denetle")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("VEYRA Sürüm Yol Haritası", style = MaterialTheme.typography.labelLarge, color = VeyraText)
                    RoadmapRow("V1.0.0", "Ana keşif, kütüphane, sezon/bölüm takibi, Gemini AI & 4 geçmiş aktarımı", active = true)
                    RoadmapRow("V1.1.0", "Kişisel istatistikler, gelişmiş filtreler ve akıllı bildirimler", active = true)
                    RoadmapRow("V1.2.0", "Yeni keşif algoritması ve daha hızlı öneri motoru", active = false)
                    RoadmapRow("V2.0.0", "Yapay zekâ destekli kişisel film asistanı geliştirmeleri", active = false)
                }
            }
        }

        // Catalog Connection Status
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VeyraSurface,
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_catalog_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Public, null, tint = VeyraTertiary)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Katalog Mimarisi: Çoklu Sağlayıcı (TMDB Ertelendi)",
                            style = MaterialTheme.typography.titleSmall,
                            color = VeyraText
                        )
                        Text(
                            text = "Etkin: ${catalogStatus.activeProviders.joinToString(" + ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeyraPrimary
                        )
                        if (catalogStatus.deferredProviders.isNotEmpty()) {
                            Text(
                                text = "Ertelenen: ${catalogStatus.deferredProviders.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VeyraWarning
                            )
                        }
                        Text(
                            text = "VEYRA yerel test verileri ve anahtarsız açık kataloglarla tam çalışır. İleride TMDB veya JustWatch API'leri eklenerek gerçek bölgesel yayın bağlantıları açılabilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeyraTextMuted
                        )
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, VeyraError.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = VeyraError)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Güvenli Çıkış Yap", color = VeyraError)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VeyraSurfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = VeyraPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = VeyraTextMuted)
        }
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = VeyraText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VeyraBackground,
                checkedTrackColor = VeyraPrimary
            )
        )
    }
}

@Composable
private fun RoadmapRow(
    version: String,
    description: String,
    active: Boolean
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (active) VeyraPrimaryContainer else VeyraSurfaceElevated
        ) {
            Text(
                text = version,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) VeyraPrimary else VeyraTextMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = if (active) VeyraText else VeyraTextMuted,
            modifier = Modifier.weight(1f)
        )
    }
}
