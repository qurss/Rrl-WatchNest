package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.LinkSupportStatus
import com.example.data.LocalWatchNestLowSpec
import com.example.data.MediaUrlValidator
import com.example.data.PinSecurity
import com.example.data.QueueItem
import com.example.data.RoomMessage
import com.example.data.SubtitleBgPreset
import com.example.data.SubtitleSizePreset
import com.example.data.SubtitleStyleConfig
import com.example.data.formatDuration
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun SleepTimerDialog(
    remainingSeconds: Long,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWatchNestColors.current
    val options = listOf(0, 15, 30, 45, 60, 90)
    Dialog(onDismissRequest = onDismiss) {
        WatchNestCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null, tint = colors.accent)
                    Text("Uyku Zamanlayıcısı", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = colors.textMuted)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (remainingSeconds > 0L) {
                    "Kalan süre: ${formatDuration(remainingSeconds * 1000L)} — süre dolunca oynatma duraklatılır."
                } else {
                    "Seçtiğin süre sonunda oynatma otomatik olarak duraklatılır."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            options.chunked(3).forEach { rowOpts ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowOpts.forEach { mins ->
                        val label = if (mins == 0) "Kapalı" else "$mins dk"
                        val isCancel = mins == 0 && remainingSeconds <= 0L
                        OutlinedButton(
                            onClick = {
                                onSelectMinutes(mins)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sleep_timer_$mins")
                        ) {
                            Text(
                                text = label,
                                color = if (mins == 0 && !isCancel) colors.danger else colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoomPinDialog(
    roomTitle: String,
    pinHash: String,
    onVerified: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = LocalWatchNestColors.current
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onCancel) {
        WatchNestCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.accent)
                Text("PIN Korumalı Oda", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "\"$roomTitle\" odasına girmek için ev sahibinin belirlediği 4–6 haneli PIN kodunu girin.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    pinInput = PinSecurity.normalizePin(it)
                    errorText = null
                },
                placeholder = { Text("4–6 haneli PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("room_pin_input")
            )
            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorText.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.danger)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(onClick = onCancel) {
                    Text("Geri Dön", color = colors.textMuted)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (PinSecurity.verifyPin(pinInput, pinHash)) {
                            onVerified()
                        } else {
                            errorText = "PIN kodu hatalı. Tekrar deneyin."
                        }
                    },
                    enabled = pinInput.length in 4..6,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.testTag("room_pin_verify_button")
                ) {
                    Text("Giriş Yap")
                }
            }
        }
    }
}

@Composable
fun ScheduleEventDialog(
    onDismiss: () -> Unit,
    onSchedule: (title: String, description: String, url: String, scheduledAtMs: Long, visibility: String) -> Unit
) {
    val colors = LocalWatchNestColors.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var selectedOffsetMs by remember { mutableLongStateOf(60L * 60_000L) }
    val check = remember(videoUrl) { MediaUrlValidator.checkUrl(videoUrl) }
    val timePresets = listOf(
        15L * 60_000L to "15 dk sonra",
        60L * 60_000L to "1 saat",
        3L * 60L * 60_000L to "3 saat",
        24L * 60L * 60_000L to "Yarın"
    )

    Dialog(onDismissRequest = onDismiss) {
        WatchNestCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Event, contentDescription = null, tint = colors.accent)
                    Text("Film Gecesi Planla", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = colors.textMuted)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Etkinlik adı (örn. Pazar Bilim Kurgu)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_event_title_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                placeholder = { Text("YouTube, Vimeo veya MP4/HLS bağlantısı") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_event_url_input")
            )
            if (videoUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = check.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        check.canPlayInExoPlayer || check.status == LinkSupportStatus.OFFICIAL_EMBED_SUPPORTED -> colors.success
                        check.status == LinkSupportStatus.DRM_RESTRICTED -> colors.danger
                        else -> colors.warning
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("Kısa açıklama (isteğe bağlı)") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Başlangıç Zamanı", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timePresets.forEach { (offsetMs, label) ->
                    FilterChip(
                        selected = selectedOffsetMs == offsetMs,
                        onClick = { selectedOffsetMs = offsetMs },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.onAccent,
                            containerColor = colors.surfaceElevated,
                            labelColor = colors.textMuted
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PUBLIC" to "Herkese Açık", "PRIVATE" to "Özel").forEach { (id, label) ->
                    FilterChip(
                        selected = visibility == id,
                        onClick = { visibility = id },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.onAccent,
                            containerColor = colors.surfaceElevated,
                            labelColor = colors.textMuted
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    val finalTitle = title.trim().ifBlank { "Film Gecesi" }
                    onSchedule(
                        finalTitle,
                        description.trim(),
                        videoUrl.trim(),
                        System.currentTimeMillis() + selectedOffsetMs,
                        visibility
                    )
                    onDismiss()
                },
                enabled = check.canOpenRoom,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("confirm_schedule_event_button")
            ) {
                Text("Planla ve Hatırlat")
            }
        }
    }
}

@Composable
fun SubtitleOverlay(
    text: String,
    style: SubtitleStyleConfig,
    modifier: Modifier = Modifier
) {
    val lowSpec = LocalWatchNestLowSpec.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = style.size.sp.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge.copy(
                shadow = if (lowSpec || style.background.alpha > 0.4f) {
                    null
                } else {
                    Shadow(color = Color.Black, offset = Offset(1.5f, 1.5f), blurRadius = 4f)
                }
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = style.background.alpha))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SubtitleSettingsSection(
    loadedFileName: String,
    cueCount: Int,
    styleConfig: SubtitleStyleConfig,
    onPickFile: () -> Unit,
    onClearFile: () -> Unit,
    onStyleChange: (SubtitleStyleConfig) -> Unit
) {
    val colors = LocalWatchNestColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Subtitles, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Text("Harici Altyazı (.srt / .vtt)", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
            if (loadedFileName.isNotBlank()) {
                IconButton(onClick = onClearFile) {
                    Icon(Icons.Filled.Delete, contentDescription = "Altyazıyı kaldır", tint = colors.danger, modifier = Modifier.size(18.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onPickFile,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pick_subtitle_button")
            ) {
                Text(if (loadedFileName.isBlank()) "Dosya Seç (.srt/.vtt)" else "Değiştir", color = colors.accent)
            }
            if (loadedFileName.isNotBlank()) {
                Text(
                    text = "$loadedFileName ($cueCount satır)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.success,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text("Boyut", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubtitleSizePreset.entries.forEach { preset ->
                FilterChip(
                    selected = styleConfig.size == preset,
                    onClick = { onStyleChange(styleConfig.copy(size = preset)) },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accent,
                        selectedLabelColor = colors.onAccent,
                        containerColor = colors.surfaceElevated,
                        labelColor = colors.textMuted
                    )
                )
            }
        }
        Text("Arka Plan", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SubtitleBgPreset.entries.forEach { preset ->
                FilterChip(
                    selected = styleConfig.background == preset,
                    onClick = { onStyleChange(styleConfig.copy(background = preset)) },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accent,
                        selectedLabelColor = colors.onAccent,
                        containerColor = colors.surfaceElevated,
                        labelColor = colors.textMuted
                    )
                )
            }
        }
    }
}

@Composable
fun GestureFeedbackPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xCC0B1A16),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun QueueTab(
    queueItems: List<QueueItem>,
    canControl: Boolean,
    currentVideoUrl: String,
    onAddItem: (title: String, url: String, sourceType: String) -> Unit,
    onPlayItem: (QueueItem) -> Unit,
    onDeleteItem: (QueueItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    var titleInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    val check = remember(urlInput) { MediaUrlValidator.checkUrl(urlInput) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            WatchNestCard {
                Text("Ortak İzleme Sırasına Ekle", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    placeholder = { Text("Video adı (isteğe bağlı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = watchNestTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("YouTube, Vimeo, MP4 veya HLS bağlantısı") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = watchNestTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("queue_url_input")
                )
                if (urlInput.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = check.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (check.canOpenRoom) colors.success else colors.danger
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddItem(
                            titleInput.trim().ifBlank { MediaUrlValidator.sourceTypeLabel(check.sourceType) },
                            urlInput.trim(),
                            check.sourceType
                        )
                        titleInput = ""
                        urlInput = ""
                    },
                    enabled = check.canOpenRoom,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("queue_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sıraya Ekle")
                }
            }
        }

        if (queueItems.isEmpty()) {
            item {
                Text(
                    text = "İzleme sırası boş. Bir video bittiğinde otomatik geçiş için buraya bağlantı ekleyin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            items(queueItems, key = { it.id }) { item ->
                val isCurrent = item.videoUrl == currentVideoUrl
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) colors.accent.copy(alpha = 0.14f) else colors.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isCurrent) colors.accent else colors.border.copy(alpha = 0.6f),
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) colors.accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${MediaUrlValidator.sourceTypeLabel(item.sourceType)} • ${item.addedByName}" +
                                    if (isCurrent) " • Şu an çalıyor" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (canControl && !isCurrent) {
                            IconButton(onClick = { onPlayItem(item) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Oynat", tint = colors.accent)
                            }
                        }
                        IconButton(onClick = { onDeleteItem(item) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Sıradan çıkar", tint = colors.danger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EnhancedChatTab(
    messages: List<RoomMessage>,
    canPinMessages: Boolean,
    isRecordingVoice: Boolean,
    playingVoiceMsgId: String?,
    onSendChat: (text: String, replyTo: RoomMessage?, spoiler: Boolean) -> Unit,
    onSendStatus: (String) -> Unit,
    onTogglePin: (RoomMessage) -> Unit,
    onToggleVoiceRecord: () -> Unit,
    onToggleVoicePlay: (RoomMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    var input by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<RoomMessage?>(null) }
    var isSpoiler by remember { mutableStateOf(false) }
    var revealedSpoilers by remember { mutableStateOf(setOf<String>()) }
    val pinnedMessage = messages.lastOrNull { it.pinned }

    Column(modifier = modifier.fillMaxWidth()) {
        if (pinnedMessage != null) {
            Surface(
                color = colors.accent.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sabitlenmiş • ${pinnedMessage.senderName}", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        Text(
                            text = if (pinnedMessage.kind == "VOICE") "Sesli mesaj" else pinnedMessage.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (canPinMessages) {
                        IconButton(onClick = { onTogglePin(pinnedMessage) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Sabitlemeyi kaldır", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Quick status pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Hazırım ✅", "Mola ⏸️", "Geliyorum 🏃", "Ses İyi 🎧").forEach { statusText ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable { onSendStatus(statusText) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(statusText, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "Henüz mesaj yok. İlk mesajı veya sesli notu gönder!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val hiddenSpoiler = msg.spoiler && msg.id !in revealedSpoilers
                    val isStatus = msg.kind == "STATUS"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isStatus) colors.accent.copy(alpha = 0.1f) else colors.surface)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        GradientAvatar(
                            initials = msg.senderName.take(2).uppercase(),
                            styleId = msg.senderAvatarStyle,
                            size = 32.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelMedium, color = colors.accent)
                                if (msg.pinned) {
                                    Icon(Icons.Filled.PushPin, contentDescription = "Sabitlenmiş", tint = colors.accent, modifier = Modifier.size(12.dp))
                                }
                                if (msg.spoiler) {
                                    Text("SPOILER", style = MaterialTheme.typography.labelSmall, color = colors.warning, fontSize = 9.sp)
                                }
                            }

                            if (msg.replyToText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${msg.replyToSender}: ${msg.replyToText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            if (msg.kind == "VOICE" && msg.voiceClipBase64.isNotBlank()) {
                                val isPlayingThis = playingVoiceMsgId == msg.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceElevated,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleVoicePlay(msg) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlayingThis) "Durdur" else "Sesli mesajı oynat",
                                            tint = colors.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Sesli Mesaj • ${formatDuration(msg.voiceDurationMs)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            } else if (hiddenSpoiler) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.warning.copy(alpha = 0.16f),
                                    modifier = Modifier.clickable {
                                        revealedSpoilers = revealedSpoilers + msg.id
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = colors.warning, modifier = Modifier.size(14.dp))
                                        Text("Spoiler içerik — görmek için dokun", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                    }
                                }
                            } else {
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { replyTarget = msg }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Reply,
                                    contentDescription = "Yanıtla",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (canPinMessages) {
                                IconButton(onClick = { onTogglePin(msg) }) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = if (msg.pinned) "Sabitlemeyi kaldır" else "Sabitle",
                                        tint = if (msg.pinned) colors.accent else colors.textMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply preview bar
        if (replyTarget != null) {
            Surface(
                color = colors.surfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Yanıtlanan: ${replyTarget?.senderName} — ${(replyTarget?.text.orEmpty()).ifBlank { "Sesli mesaj" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { replyTarget = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Yanıtı iptal et", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Input row with Spoiler toggle + Push-to-Talk voice clip button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { isSpoiler = !isSpoiler },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSpoiler) colors.warning.copy(alpha = 0.22f) else colors.surfaceElevated)
            ) {
                Icon(
                    imageVector = if (isSpoiler) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (isSpoiler) "Spoiler açık" else "Spoiler kapalı",
                    tint = if (isSpoiler) colors.warning else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (isRecordingVoice) "Kayıt alınıyor (maks 10 sn)..." else if (isSpoiler) "Spoiler mesaj..." else "Mesaj yaz...") },
                enabled = !isRecordingVoice,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("room_chat_input")
            )
            IconButton(
                onClick = onToggleVoiceRecord,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isRecordingVoice) colors.danger else colors.surfaceElevated)
                    .testTag("room_voice_clip_button")
            ) {
                Icon(
                    imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isRecordingVoice) "Kaydı bitir ve gönder" else "Sesli mesaj kaydet",
                    tint = if (isRecordingVoice) Color.White else colors.accent
                )
            }
            IconButton(
                onClick = {
                    val text = input.trim()
                    if (text.isNotBlank()) {
                        onSendChat(text, replyTarget, isSpoiler)
                        input = ""
                        replyTarget = null
                        isSpoiler = false
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.accent)
                    .testTag("room_chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", tint = colors.onAccent)
            }
        }
    }
}
