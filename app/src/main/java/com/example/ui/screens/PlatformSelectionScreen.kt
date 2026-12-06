package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PlatformCatalog
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSuccess
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraTertiary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted

@Composable
fun PlatformSelectionScreen(
    selectedPlatforms: List<String>,
    onSavePlatforms: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedSet by remember(selectedPlatforms) {
        mutableStateOf(selectedPlatforms.toSet())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("platforms_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    tint = VeyraText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "İzleme Platformları",
                    style = MaterialTheme.typography.titleLarge,
                    color = VeyraText
                )
                Text(
                    text = "${selectedSet.size} platform seçili",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeyraPrimary
                )
            }
            OutlinedButton(
                onClick = { selectedSet = PlatformCatalog.ALL_PLATFORMS.toSet() },
                modifier = Modifier.testTag("platforms_select_all_button")
            ) {
                Text("Tümü", color = VeyraPrimary)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .testTag("platforms_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VeyraPrimaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, VeyraPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("platforms_verified_policy_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = VeyraSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Yalnızca Doğrulanmış & Yetkili Bağlantılar",
                                style = MaterialTheme.typography.titleSmall,
                                color = VeyraText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "VEYRA, doğrulanmamış veya resmî olmayan hiçbir izleme ya da indirme bağlantısını göstermez. Şu anda canlı yayıncı/Apple iTunes bağlantıları desteklenir; bölgesel abonelik kataloğu için TMDB/JustWatch sağlayıcıları daha sonra kolayca bağlanabilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VeyraTextMuted
                            )
                        }
                    }
                }
            }

            items(PlatformCatalog.ALL_PLATFORMS, key = { it }) { platform ->
                val isSelected = selectedSet.contains(platform)
                val supportsOffline = PlatformCatalog.platformSupportsOfflineDownload(platform)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) VeyraPrimaryContainer.copy(alpha = 0.5f) else VeyraSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) VeyraPrimary else VeyraOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedSet = if (isSelected) selectedSet - platform else selectedSet + platform
                        }
                        .testTag("platform_option_$platform")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(
                                    color = if (isSelected) VeyraPrimary.copy(alpha = 0.2f) else VeyraSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = null,
                                tint = if (isSelected) VeyraPrimary else VeyraTextMuted
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = platform,
                                style = MaterialTheme.typography.titleMedium,
                                color = VeyraText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = if (supportsOffline) VeyraTertiary else VeyraTextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (supportsOffline) {
                                        "Resmî uygulamada çevrimdışı indirme destekli"
                                    } else {
                                        "Resmî web/uygulama yayını"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VeyraTextMuted
                                )
                            }
                        }

                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Seçili" else "Seçili değil",
                            tint = if (isSelected) VeyraPrimary else VeyraTextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Surface(
            color = VeyraSurface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { selectedSet = emptySet() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("platforms_clear_button")
                ) {
                    Text("Temizle", color = VeyraTextMuted)
                }
                Button(
                    onClick = {
                        onSavePlatforms(selectedSet.toList())
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VeyraPrimary,
                        contentColor = VeyraBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_platforms_button")
                ) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Platformları Kaydet (${selectedSet.size})")
                }
            }
        }
    }
}
