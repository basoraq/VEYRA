package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AgeRatingPreference
import com.example.data.model.PacingPreference
import com.example.data.model.PlatformCatalog
import com.example.data.model.RealismPreference
import com.example.data.model.TwistPreference
import com.example.data.model.UserProfile
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraSurfaceElevated
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    isEditingExisting: Boolean,
    onCancelEdit: (() -> Unit)? = null,
    onSavePreferences: (
        movieGenres: List<String>,
        seriesGenres: List<String>,
        twistPreference: TwistPreference,
        realismPreference: RealismPreference,
        pacingPreference: PacingPreference,
        favoriteActors: List<String>,
        favoriteDirectors: List<String>,
        ageRatingPreference: AgeRatingPreference,
        selectedPlatforms: List<String>
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    val movieGenres = remember(existingProfile) {
        mutableStateListOf<String>().apply {
            addAll(existingProfile?.movieGenres?.ifEmpty { listOf("Bilim Kurgu", "Gerilim") } ?: listOf("Bilim Kurgu", "Gerilim"))
        }
    }
    val seriesGenres = remember(existingProfile) {
        mutableStateListOf<String>().apply {
            addAll(existingProfile?.seriesGenres?.ifEmpty { listOf("Gizem", "Dram") } ?: listOf("Gizem", "Dram"))
        }
    }
    var twistPref by remember(existingProfile) {
        mutableStateOf(TwistPreference.safeFrom(existingProfile?.twistPreference))
    }
    var realismPref by remember(existingProfile) {
        mutableStateOf(RealismPreference.safeFrom(existingProfile?.realismPreference))
    }
    var pacingPref by remember(existingProfile) {
        mutableStateOf(PacingPreference.safeFrom(existingProfile?.pacingPreference))
    }
    val actors = remember(existingProfile) {
        mutableStateListOf<String>().apply {
            addAll(existingProfile?.favoriteActors.orEmpty())
        }
    }
    val directors = remember(existingProfile) {
        mutableStateListOf<String>().apply {
            addAll(existingProfile?.favoriteDirectors.orEmpty())
        }
    }
    var ageRating by remember(existingProfile) {
        mutableStateOf(AgeRatingPreference.safeFrom(existingProfile?.ageRatingPreference))
    }
    val platforms = remember(existingProfile) {
        mutableStateListOf<String>().apply {
            addAll(existingProfile?.selectedPlatforms?.ifEmpty { listOf("Netflix", "Prime Video") } ?: listOf("Netflix", "Prime Video"))
        }
    }

    var customActorInput by remember { mutableStateOf("") }
    var customDirectorInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .widthIn(max = 640.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (step > 0 || isEditingExisting) {
                IconButton(
                    onClick = {
                        if (step > 0) step-- else onCancelEdit?.invoke()
                    },
                    modifier = Modifier.testTag("onboarding_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Geri",
                        tint = VeyraText
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isEditingExisting) "Zevk Profilini Düzenle" else "VEYRA Kişiselleştirme",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeyraText
                )
                Text(
                    text = "Adım ${step + 1} / $totalSteps",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeyraPrimary
                )
            }
            Spacer(modifier = Modifier.width(48.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / totalSteps.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = VeyraPrimary,
            trackColor = VeyraSurfaceElevated
        )
        Spacer(modifier = Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            when (step) {
                0 -> {
                    Text(
                        text = "Hangi türleri izlemekten keyif alırsın?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText
                    )
                    Text(
                        text = "Sevdiğin film ve dizi türlerini seç; VEYRA keşif akışını ve AI analizlerini buna göre kursun.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeyraTextMuted
                    )

                    Text("Sevilen Film Türleri", style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformCatalog.MOVIE_GENRES.forEach { genre ->
                            val selected = genre in movieGenres
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) movieGenres.remove(genre) else movieGenres.add(genre)
                                },
                                label = { Text(genre) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VeyraPrimaryContainer,
                                    selectedLabelColor = VeyraText
                                )
                            )
                        }
                    }

                    Text("Sevilen Dizi Türleri", style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformCatalog.SERIES_GENRES.forEach { genre ->
                            val selected = genre in seriesGenres
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) seriesGenres.remove(genre) else seriesGenres.add(genre)
                                },
                                label = { Text(genre) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VeyraPrimaryContainer,
                                    selectedLabelColor = VeyraText
                                )
                            )
                        }
                    }
                }

                1 -> {
                    Text(
                        text = "Hikâye anlatım zevkin nasıl?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText
                    )

                    PreferenceRadioSection(
                        title = "Gizem ve Ters Köşe Tercihi",
                        options = TwistPreference.entries.map { it to (it.label to it.description) },
                        selected = twistPref,
                        onSelect = { twistPref = it }
                    )

                    PreferenceRadioSection(
                        title = "Gerçekçi veya Fantastik Hikâye",
                        options = RealismPreference.entries.map { it to (it.label to it.description) },
                        selected = realismPref,
                        onSelect = { realismPref = it }
                    )

                    PreferenceRadioSection(
                        title = "Senaryo Temposu",
                        options = PacingPreference.entries.map { it to (it.label to it.description) },
                        selected = pacingPref,
                        onSelect = { pacingPref = it }
                    )
                }

                2 -> {
                    Text(
                        text = "Sevdiğin oyuncular ve yönetmenler",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText
                    )
                    Text(
                        text = "Önerilen isimlerden seçebilir veya kendi favori isimlerini ekleyebilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeyraTextMuted
                    )

                    Text("Sevilen Oyuncular", style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customActorInput,
                            onValueChange = { customActorInput = it },
                            label = { Text("Oyuncu ekle") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val t = customActorInput.trim()
                                if (t.isNotBlank() && t !in actors) {
                                    actors.add(t)
                                    customActorInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Oyuncu Ekle")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (PlatformCatalog.SUGGESTED_ACTORS + actors).distinct().forEach { actor ->
                            val selected = actor in actors
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) actors.remove(actor) else actors.add(actor)
                                },
                                label = { Text(actor) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VeyraPrimaryContainer,
                                    selectedLabelColor = VeyraText
                                )
                            )
                        }
                    }

                    Text("Sevilen Yönetmenler", style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customDirectorInput,
                            onValueChange = { customDirectorInput = it },
                            label = { Text("Yönetmen ekle") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val t = customDirectorInput.trim()
                                if (t.isNotBlank() && t !in directors) {
                                    directors.add(t)
                                    customDirectorInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Yönetmen Ekle")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (PlatformCatalog.SUGGESTED_DIRECTORS + directors).distinct().forEach { dir ->
                            val selected = dir in directors
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) directors.remove(dir) else directors.add(dir)
                                },
                                label = { Text(dir) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VeyraPrimaryContainer,
                                    selectedLabelColor = VeyraText
                                )
                            )
                        }
                    }
                }

                3 -> {
                    Text(
                        text = "Yaş sınırı ve izleme platformların",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText
                    )

                    Text("İçerik Yaş Sınırı Tercihi", style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AgeRatingPreference.entries.forEach { option ->
                            val isSelected = ageRating == option
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) VeyraPrimaryContainer else VeyraSurface,
                                border = BorderStroke(1.dp, if (isSelected) VeyraPrimary else VeyraOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { ageRating = option }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(option.label, style = MaterialTheme.typography.bodyLarge, color = VeyraText)
                                    if (isSelected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = VeyraPrimary)
                                    }
                                }
                            }
                        }
                    }

                    Text("Kullandığın İzleme Platformları", style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlatformCatalog.ALL_PLATFORMS.forEach { plat ->
                            val selected = plat in platforms
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) platforms.remove(plat) else platforms.add(plat)
                                },
                                label = { Text(plat) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VeyraPrimaryContainer,
                                    selectedLabelColor = VeyraText
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Önceki")
                }
            }
            Button(
                onClick = {
                    if (step < totalSteps - 1) {
                        step++
                    } else {
                        onSavePreferences(
                            movieGenres.toList(),
                            seriesGenres.toList(),
                            twistPref,
                            realismPref,
                            pacingPref,
                            actors.toList(),
                            directors.toList(),
                            ageRating,
                            platforms.toList()
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VeyraPrimary,
                    contentColor = VeyraBackground
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .testTag("onboarding_next_or_finish_button")
            ) {
                Text(
                    text = if (step < totalSteps - 1) "Devam Et" else "Zevk Profilimi Kaydet",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun <T> PreferenceRadioSection(
    title: String,
    options: List<Pair<T, Pair<String, String>>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = VeyraPrimary)
        options.forEach { (value, meta) ->
            val isSelected = value == selected
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) VeyraPrimaryContainer else VeyraSurface,
                border = BorderStroke(1.dp, if (isSelected) VeyraPrimary else VeyraOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(value) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(meta.first, style = MaterialTheme.typography.titleSmall, color = VeyraText)
                        Text(meta.second, style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                    }
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = VeyraPrimary)
                    }
                }
            }
        }
    }
}
