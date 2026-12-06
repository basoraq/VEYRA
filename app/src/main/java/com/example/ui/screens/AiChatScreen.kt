package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ActionStatus
import com.example.data.model.AiChatRecord
import com.example.data.model.ChatRole
import com.example.data.model.MediaType
import com.example.data.model.SuggestedLibraryAction
import com.example.ui.components.VeyraErrorState
import com.example.ui.components.VeyraLoadingState
import com.example.ui.state.AiStreamState
import com.example.ui.state.UiState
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
import org.json.JSONObject

@Composable
fun AiChatScreen(
    chatMessagesState: UiState<List<AiChatRecord>>,
    streamState: AiStreamState,
    onSendMessage: (String) -> Unit,
    onApproveAction: (AiChatRecord, SuggestedLibraryAction) -> Unit,
    onDismissAction: (AiChatRecord) -> Unit,
    onClearChat: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val starters = listOf(
        "Örnek katalogdan zevkime en uygun 2 film veya dizi öner.",
        "Bu akşam gizemli, ters köşeli ve sürükleyici bir dizi istiyorum.",
        "İzleme geçmişime ve seçtiğim türlere göre profilimi analiz et."
    )

    val messages = (chatMessagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size, streamState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = VeyraPrimary)
                Column {
                    Text("VEYRA AI", style = MaterialTheme.typography.headlineMedium, color = VeyraText)
                    Text("Tercihlerini ve aktif kataloğu analiz eden asistan", style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClearChat) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Sohbeti Temizle", tint = VeyraTextMuted)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(starters) { starter ->
                AssistChip(
                    onClick = { onSendMessage(starter) },
                    label = { Text(starter, maxLines = 1) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (chatMessagesState) {
                is UiState.Loading -> VeyraLoadingState("Sohbet geçmişi yükleniyor...")
                is UiState.Error -> VeyraErrorState(chatMessagesState.message, modifier = Modifier.padding(20.dp))
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = VeyraSurface,
                                    border = BorderStroke(1.dp, VeyraOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Merhaba! Ben VEYRA AI.", style = MaterialTheme.typography.titleMedium, color = VeyraPrimary)
                                        Text(
                                            "Ruh haline, izlediğin yapımlara ve sevdiğin yönetmenlere göre öneri sunabilirim. Ayrıca istersen onayını alarak izleme listene veya geçmişine içerik ekleyebilirim.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VeyraTextMuted
                                        )
                                    }
                                }
                            }
                        }

                        items(messages, key = { it.id.ifBlank { "${it.createdAt?.nanoseconds}_${it.text.hashCode()}" } }) { msg ->
                            val isUser = msg.role == ChatRole.USER.name
                            val parsedAction = remember(msg.suggestedActionJson) {
                                msg.suggestedActionJson?.let { raw ->
                                    runCatching {
                                        val obj = JSONObject(raw)
                                        SuggestedLibraryAction(
                                            actionType = obj.optString("actionType", "ADD_WATCHLIST"),
                                            title = obj.optString("title", ""),
                                            mediaType = MediaType.safeFrom(obj.optString("mediaType", "MOVIE")),
                                            reason = obj.optString("reason", "")
                                        )
                                    }.getOrNull()
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isUser) VeyraPrimaryContainer else VeyraSurface,
                                    border = BorderStroke(1.dp, if (isUser) VeyraPrimary.copy(alpha = 0.5f) else VeyraOutline),
                                    modifier = Modifier.widthIn(max = 330.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VeyraText,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }

                                if (parsedAction != null && msg.actionStatus == ActionStatus.PENDING.name) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = VeyraSurfaceElevated,
                                        border = BorderStroke(1.dp, VeyraPrimary),
                                        modifier = Modifier.widthIn(max = 330.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Onay Gerekiyor: ${parsedAction.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = VeyraPrimary
                                            )
                                            if (parsedAction.reason.isNotBlank()) {
                                                Text(parsedAction.reason, style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onApproveAction(msg, parsedAction) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = VeyraPrimary, contentColor = VeyraBackground),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Onayla")
                                                }
                                                OutlinedButton(
                                                    onClick = { onDismissAction(msg) },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("İptal", color = VeyraText)
                                                }
                                            }
                                        }
                                    }
                                } else if (parsedAction != null && msg.actionStatus == ActionStatus.APPROVED.name) {
                                    Text(
                                        text = "✓ ${parsedAction.title} kütüphaneye eklendi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VeyraSuccess,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        when (streamState) {
                            is AiStreamState.Loading -> {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VeyraPrimary)
                                        Text("VEYRA AI düşünüyor...", style = MaterialTheme.typography.bodySmall, color = VeyraTextMuted)
                                    }
                                }
                            }
                            is AiStreamState.Streaming -> {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = VeyraSurface,
                                        border = BorderStroke(1.dp, VeyraPrimary.copy(alpha = 0.4f)),
                                        modifier = Modifier.widthIn(max = 330.dp)
                                    ) {
                                        Text(
                                            text = streamState.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VeyraText,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }
                            is AiStreamState.Error -> {
                                item {
                                    Text(
                                        text = streamState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VeyraError,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }

        Surface(
            color = VeyraSurface,
            border = BorderStroke(1.dp, VeyraOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("VEYRA AI'ya doğal dille sor...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                IconButton(
                    onClick = {
                        val msg = input
                        input = ""
                        onSendMessage(msg)
                    },
                    enabled = input.isNotBlank() && streamState !is AiStreamState.Loading && streamState !is AiStreamState.Streaming,
                    modifier = Modifier.testTag("ai_chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder", tint = VeyraPrimary)
                }
            }
        }
    }
}
