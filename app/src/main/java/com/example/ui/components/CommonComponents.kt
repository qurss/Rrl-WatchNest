package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.AppNotification
import com.example.data.LocalWatchNestLowSpec
import com.example.data.MediaUrlValidator
import com.example.data.PinSecurity
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WatchNestCatalog

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DISCOVER("Keşfet", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    UPLOAD("Yükle", Icons.Filled.CloudUpload, Icons.Outlined.CloudUpload, "nav_upload"),
    SOCIAL("Sosyal", Icons.Filled.Group, Icons.Outlined.Group, "nav_social"),
    PROFILE("Profil", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun WatchNestTopBar(
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onCreateRoomClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    Surface(
        color = colors.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "WatchNest",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp
                ),
                color = colors.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .testTag("top_notifications_button")
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = if (unreadCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                            contentDescription = "Bildirimler",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp, end = 4.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(colors.danger),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = unreadCount.coerceAtMost(9).toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Button(
                    onClick = onCreateRoomClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("top_create_room_button")
                ) {
                    Text(
                        text = "Oda Oluştur",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun WatchNestBottomBar(
    currentTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    Surface(
        color = colors.background,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = colors.border.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) colors.accent else colors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.accent else colors.textMuted,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun WatchNestCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalWatchNestColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun GradientAvatar(
    initials: String,
    styleId: String,
    size: Dp = 44.dp,
    selectedRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    val lowSpec = LocalWatchNestLowSpec.current
    val style = WatchNestCatalog.avatarById(styleId)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (selectedRing) {
                    Modifier
                        .border(2.5.dp, colors.accent, CircleShape)
                        .padding(3.dp)
                } else Modifier
            )
            .clip(CircleShape)
            .then(
                if (lowSpec) {
                    Modifier.background(style.start)
                } else {
                    Modifier.background(Brush.linearGradient(listOf(style.start, style.end)))
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.take(2),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp
        )
    }
}

@Composable
fun watchNestTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalWatchNestColors.current.inputFill,
    unfocusedContainerColor = LocalWatchNestColors.current.inputFill,
    focusedBorderColor = LocalWatchNestColors.current.accent,
    unfocusedBorderColor = LocalWatchNestColors.current.border,
    focusedTextColor = LocalWatchNestColors.current.textPrimary,
    unfocusedTextColor = LocalWatchNestColors.current.textPrimary,
    focusedPlaceholderColor = LocalWatchNestColors.current.textMuted.copy(alpha = 0.75f),
    unfocusedPlaceholderColor = LocalWatchNestColors.current.textMuted.copy(alpha = 0.75f),
    cursorColor = LocalWatchNestColors.current.accent
)

@Composable
fun CreateRoomDialog(
    initialTitle: String = "",
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String, url: String, visibility: String, pin: String) -> Unit
) {
    val colors = LocalWatchNestColors.current
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf(initialUrl) }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var pinInput by remember { mutableStateOf("") }
    val check = remember(videoUrl) { MediaUrlValidator.checkUrl(videoUrl) }

    Dialog(onDismissRequest = onDismiss) {
        WatchNestCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Yeni İzleme Odası",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = colors.textMuted)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Oda Adı", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Cuma Film Gecesi") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_title_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Video veya Platform Bağlantısı", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                placeholder = { Text("https://youtube.com/watch?v=... veya .mp4/.m3u8") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_url_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (videoUrl.isBlank()) {
                    "YouTube, Vimeo, Dailymotion, Twitch, MP4, WebM veya HLS (.m3u8) bağlantısı yapıştırabilir ya da Yükle sekmesinden video ekleyebilirsin."
                } else {
                    check.title
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    videoUrl.isBlank() -> colors.textMuted
                    check.canPlayInExoPlayer || check.status == com.example.data.LinkSupportStatus.OFFICIAL_EMBED_SUPPORTED -> colors.success
                    check.status == com.example.data.LinkSupportStatus.DRM_RESTRICTED -> colors.danger
                    else -> colors.warning
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Açıklama (İsteğe Bağlı)", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("Birlikte izleyelim!") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Görünürlük", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("PUBLIC" to "Açık", "INVITE" to "Davetli", "PRIVATE" to "Özel").forEach { (id, label) ->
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
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Text("Oda PIN Şifresi (İsteğe Bağlı)", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { pinInput = PinSecurity.normalizePin(it) },
                placeholder = { Text("4–6 haneli sayı (boş bırakılabilir)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_pin_input")
            )
            Spacer(modifier = Modifier.height(16.dp))
            val pinValid = pinInput.isBlank() || PinSecurity.isValidPin(pinInput)
            Button(
                onClick = {
                    val finalTitle = title.trim().ifBlank { "Film Gecesi" }
                    onCreate(finalTitle, description, videoUrl, visibility, pinInput)
                },
                enabled = check.canOpenRoom && pinValid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("confirm_create_room_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Odayı Başlat", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onMarkSeen: (String) -> Unit,
    onJoinRoom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWatchNestColors.current
    Dialog(onDismissRequest = onDismiss) {
        WatchNestCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bildirimler", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = colors.textMuted)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Text(
                    "Şu anda yeni oda daveti veya bildiriminiz yok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.seen) colors.surfaceElevated.copy(alpha = 0.6f) else colors.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (item.seen) colors.border else colors.accent.copy(alpha = 0.6f),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.body, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                if (item.roomCode.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        item.roomCode,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                        color = colors.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (item.roomId.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                onMarkSeen(item.id)
                                                onJoinRoom(item.roomId)
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.accent,
                                                contentColor = colors.onAccent
                                            )
                                        ) { Text("Odaya Katıl") }
                                    }
                                    if (!item.seen) {
                                        OutlinedButton(onClick = { onMarkSeen(item.id) }) {
                                            Text("Okundu", color = colors.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val colors = LocalWatchNestColors.current
    var reason by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        WatchNestCard {
            Text("Şikâyet Bildir", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Hedef: $targetTitle",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                placeholder = { Text("Şikâyet gerekçesini kısaca açıklayın...") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = watchNestTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_reason_input")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text("Vazgeç", color = colors.textMuted)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSubmit(reason.trim())
                        onDismiss()
                    },
                    enabled = reason.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("report_submit_button")
                ) { Text("Gönder") }
            }
        }
    }
}

@Composable
fun SectionDivider() {
    HorizontalDivider(
        color = LocalWatchNestColors.current.border.copy(alpha = 0.6f),
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 14.dp)
    )
}
