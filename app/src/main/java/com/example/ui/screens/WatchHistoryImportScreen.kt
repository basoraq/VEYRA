package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.VeyraPosterImage
import com.example.ui.state.ImportUiState
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraError
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraPrimaryContainer
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import com.example.ui.theme.VeyraWarning

@Composable
fun WatchHistoryImportScreen(
    importState: ImportUiState,
    onBack: () -> Unit,
    onSearchManual: (String) -> Unit,
    onRecognizeBitmap: (Bitmap) -> Unit,
    onRecognizeText: (String) -> Unit,
    onParseExportFile: (fileName: String, content: String) -> Unit,
    onToggleCandidate: (Int) -> Unit,
    onConfirmSave: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val modes = listOf("Manuel", "Görsel", "Metin", "Dosya")
    var selectedMode by remember { mutableIntStateOf(0) }
    var manualQuery by remember { mutableStateOf("") }
    var rawTextInput by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onRecognizeBitmap(bitmap)
            }
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val name = uri.lastPathSegment ?: "export.csv"
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (content.isNotBlank()) {
                    onParseExportFile(name, content)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("import_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = VeyraText)
            }
            Column {
                Text("İzleme Geçmişi Ekle", style = MaterialTheme.typography.titleLarge, color = VeyraText)
                Text("Tanımlanan içerikler onayından sonra kaydedilir", style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
            }
        }

        TabRow(
            selectedTabIndex = selectedMode,
            containerColor = VeyraBackground,
            contentColor = VeyraPrimary
        ) {
            modes.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedMode == idx,
                    onClick = { selectedMode = idx },
                    text = {
                        Text(title, color = if (selectedMode == idx) VeyraPrimary else VeyraTextMuted)
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedMode) {
                0 -> {
                    OutlinedTextField(
                        value = manualQuery,
                        onValueChange = { manualQuery = it },
                        label = { Text("Film veya dizi adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSearchManual(manualQuery) },
                        enabled = manualQuery.isNotBlank() && !importState.isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Katalogda Ara")
                    }
                }
                1 -> {
                    Text(
                        text = "Film afişi, dizi ekran görüntüsü veya izleme listesi fotoğrafı seç; VEYRA AI yapımları otomatik tanısın.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeyraTextMuted
                    )
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !importState.isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("import_pick_image_button")
                    ) {
                        Icon(Icons.Rounded.ImageSearch, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Galeriden Afiş / Ekran Görüntüsü Seç")
                    }
                }
                2 -> {
                    OutlinedTextField(
                        value = rawTextInput,
                        onValueChange = { rawTextInput = it },
                        label = { Text("İzlediğin film ve dizi listesini veya notunu yapıştır") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onRecognizeText(rawTextInput) },
                        enabled = rawTextInput.isNotBlank() && !importState.isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Metinden İçerikleri Tanı")
                    }
                }
                3 -> {
                    Text(
                        text = "Netflix İzleme Geçmişi (.csv), Letterboxd / IMDb dışa aktarımları veya JSON/TXT dosyası yükle.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeyraTextMuted
                    )
                    OutlinedButton(
                        onClick = {
                            documentLauncher.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "application/json", "text/plain", "*/*")
                            )
                        },
                        enabled = !importState.isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("import_pick_file_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, tint = VeyraPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dışa Aktarım Dosyası Seç (CSV / JSON / TXT)", color = VeyraText)
                    }
                }
            }

            if (importState.isProcessing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = VeyraPrimary)
                    Text(importState.statusMessage ?: "İşleniyor...", style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                }
            } else if (importState.statusMessage != null) {
                Text(importState.statusMessage, style = MaterialTheme.typography.bodySmall, color = VeyraPrimary)
            }
            if (importState.errorMessage != null) {
                Text(importState.errorMessage, style = MaterialTheme.typography.bodySmall, color = VeyraError)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(importState.candidates) { idx, cand ->
                val item = cand.matchedItem
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VeyraSurface,
                    border = BorderStroke(1.dp, if (cand.isSelected) VeyraPrimary else VeyraOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleCandidate(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = cand.isSelected,
                            onCheckedChange = { onToggleCandidate(idx) }
                        )
                        VeyraPosterImage(
                            url = item?.posterUrl,
                            contentDescription = cand.queryTitle,
                            modifier = Modifier
                                .size(width = 48.dp, height = 68.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item?.title ?: cand.queryTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = VeyraText
                            )
                            Text(
                                text = "${item?.mediaType?.labelTr ?: "Film"} • ${item?.releaseYear?.takeIf { it > 0 } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VeyraTextMuted
                            )
                            if (cand.isDuplicate) {
                                Text(
                                    text = "Tekrarlanan içerik (zaten kütüphanende)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeyraWarning
                                )
                            }
                        }
                    }
                }
            }
        }

        val selectedCount = importState.candidates.count { it.isSelected }
        if (importState.candidates.isNotEmpty()) {
            Surface(
                color = VeyraSurface,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onConfirmSave,
                    enabled = selectedCount > 0 && !importState.isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(50.dp)
                        .testTag("confirm_import_button")
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Onayla ve $selectedCount İçeriği Kaydet")
                }
            }
        }
    }
}
