package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MediaUrlValidator
import com.example.data.ScheduledEvent
import com.example.data.WatchHistoryItem
import com.example.data.WatchRoom
import com.example.data.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.WatchNestCard
import com.example.ui.components.watchNestTextFieldColors
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun DiscoverScreen(
    rooms: List<WatchRoom>,
    myRooms: List<WatchRoom>,
    scheduledEvents: List<ScheduledEvent>,
    currentUserId: String,
    onlineCount: Int,
    history: List<WatchHistoryItem>,
    onCreateRoomClick: () -> Unit,
    onScheduleEventClick: () -> Unit,
    onToggleEventRsvp: (ScheduledEvent) -> Unit,
    onStartScheduledEvent: (ScheduledEvent) -> Unit,
    onDeleteScheduledEvent: (ScheduledEvent) -> Unit,
    onUploadClick: () -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    var inviteCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Banner matching Screenshot 11
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hero_watch_party_1798137225098),
                    contentDescription = "Arkadaşlarla film gecesi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xD90A1713),
                                    Color(0xCC0A1713),
                                    Color(0xEB07110E)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Text(
                        text = "Aynı anda oynat,\nbirlikte gül,\nsesli sohbet et",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = DisplayFontFamily,
                            fontSize = 31.sp,
                            lineHeight = 36.sp
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Kendi videolarını yükle, doğrudan bağlantıları veya HLS yayınlarını paylaş ve arkadaşlarınla gecikmesiz senkronizasyonla izle.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFDCE7E2)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onCreateRoomClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("hero_create_room_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Oda Oluştur", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it.uppercase() },
                            placeholder = {
                                Text(
                                    "WN-KOD",
                                    fontFamily = MonoFontFamily,
                                    color = Color(0xFFB5C7BF)
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xB3121E1A),
                                unfocusedContainerColor = Color(0xB3121E1A),
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = Color(0x55FFFFFF),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = colors.accent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("join_code_input")
                        )
                        Button(
                            onClick = { onJoinByCode(inviteCode) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF3A4441),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 54.dp)
                                .testTag("join_code_button")
                        ) {
                            Text("Katıl", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${rooms.size} aktif oda  •  ${onlineCount.coerceAtLeast(1)} çevrimiçi",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = Color(0xFFC5D5CE)
                    )
                }
            }
        }

        // Open Rooms Section Header
        item {
            Column {
                Text(
                    text = "Açık İzleme Odaları",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Kullanıcılar tarafından açılan canlı izleme odaları burada listelenir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }
        }

        val combinedRooms = (rooms + myRooms.filter { my -> rooms.none { it.id == my.id } && my.status == "ACTIVE" })

        if (combinedRooms.isEmpty()) {
            // Empty State matching Screenshot 10
            item {
                WatchNestCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Movie,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Henüz açılmış bir oda yok",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "İlk izleme odasını sen oluşturabilir veya kendi video dosyanı yükleyerek arkadaşlarınla paylaşabilirsin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onCreateRoomClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Oda Oluştur")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onUploadClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Video Yükle", color = colors.textPrimary)
                        }
                    }
                }
            }
        } else {
            items(combinedRooms, key = { it.id }) { room ->
                RoomCardItem(room = room, onClick = { onOpenRoom(room.id) })
            }
        }

        // Scheduled Movie Nights Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Event, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Text("Film Gecesi Planla", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                }
                OutlinedButton(
                    onClick = onScheduleEventClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("discover_schedule_event_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Planla", color = colors.accent)
                }
            }
        }

        if (scheduledEvents.isNotEmpty()) {
            items(scheduledEvents.take(5), key = { "ev_${it.id}" }) { event ->
                ScheduledEventCard(
                    event = event,
                    currentUserId = currentUserId,
                    onToggleRsvp = { onToggleEventRsvp(event) },
                    onStart = { onStartScheduledEvent(event) },
                    onDelete = { onDeleteScheduledEvent(event) }
                )
            }
        } else {
            item {
                WatchNestCard {
                    Text(
                        text = "Henüz planlanmış film gecesi yok. Yukarıdan \"Planla\" butonuna dokunup arkadaşlarına hatırlatmalı izleme etkinliği oluşturabilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            }
        }

        // Continue Watching matching Screenshot 8
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Kaldığın Yerden Devam Et",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }
        }

        if (history.isNotEmpty()) {
            items(history.take(3), key = { it.id }) { item ->
                ContinueWatchingCard(
                    title = item.title,
                    positionMs = item.positionMs,
                    durationMs = item.durationMs.coerceAtLeast(1L),
                    subtitle = item.sourceType,
                    onClick = { onResumeHistory(item) }
                )
            }
        } else {
            item {
                WatchNestCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Henüz izleme geçmişin yok",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Bir oda açıp izlemeye başladığında kaldığın saniye burada görünür.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun RoomCardItem(
    room: WatchRoom,
    onClick: () -> Unit
) {
    val colors = LocalWatchNestColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("room_card_${room.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(colors.surfaceElevated, colors.accent.copy(alpha = 0.25f))
                        )
                    )
                    .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (room.playing) colors.success else colors.warning)
                    )
                    Text(
                        text = if (room.playing) "CANLI • OYNATILIYOR" else "DURAKLATILDI",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (room.playing) colors.success else colors.warning,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ev Sahibi: ${room.hostName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = room.viewerCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (room.pinProtected) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "PIN korumalı",
                            tint = colors.warning,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "${room.inviteCode} • ${MediaUrlValidator.sourceTypeLabel(room.sourceType)}" +
                            if (room.pinProtected) " • PIN" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = if (room.pinProtected) colors.warning else colors.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduledEventCard(
    event: ScheduledEvent,
    currentUserId: String,
    onToggleRsvp: () -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalWatchNestColors.current
    val joined = currentUserId in event.rsvpUids
    val isHost = event.hostUid == currentUserId
    val formattedDate = remember(event.scheduledAtMs) {
        SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR")).format(Date(event.scheduledAtMs))
    }
    WatchNestCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = colors.accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(event.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    text = "Ev Sahibi: ${event.hostName} • ${event.rsvpUids.size} katılımcı • ${MediaUrlValidator.sourceTypeLabel(event.sourceType)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                if (event.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(event.description, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 2)
                }
            }
            if (isHost) {
                androidx.compose.material3.IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Etkinliği sil", tint = colors.danger, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onToggleRsvp,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = if (joined) colors.success else colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (joined) "Hatırlatılacak" else "Hatırlat", color = if (joined) colors.success else colors.textPrimary)
            }
            if (isHost) {
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Başlat")
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    title: String,
    positionMs: Long,
    durationMs: Long,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalWatchNestColors.current
    val progress = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(colors.surfaceElevated, colors.accent.copy(alpha = 0.2f))
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = title,
                        tint = colors.onAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xB307110E),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (positionMs > 0L) "Devam Et" else "Oynat",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { if (positionMs > 0L) progress else 0.0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = colors.accent,
                trackColor = colors.surfaceElevated
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = colors.textMuted
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
            }
        }
    }
}
