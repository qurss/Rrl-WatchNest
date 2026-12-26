package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile
import com.example.data.Report
import com.example.data.SystemConfig
import com.example.data.WatchRoom
import com.example.ui.components.GradientAvatar
import com.example.ui.components.WatchNestCard
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    isFullAdmin: Boolean,
    currentUserId: String,
    users: List<PublicProfile>,
    rooms: List<WatchRoom>,
    reports: List<Report>,
    roomsError: String? = null,
    reportsError: String? = null,
    systemConfig: SystemConfig,
    onStartAdminStreams: () -> Unit,
    onUpdateUserRoleBan: (uid: String, role: String, banned: Boolean) -> Unit,
    onCloseRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onResolveReport: (reportId: String, status: String) -> Unit,
    onSaveSystemConfig: (SystemConfig) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    LaunchedEffect(Unit) { onStartAdminStreams() }

    val colors = LocalWatchNestColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var draftConfig by remember(systemConfig) { mutableStateOf(systemConfig) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = colors.textPrimary)
            }
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Yönetici Paneli", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        }

        // Admin Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Özet", "Kullanıcı", "Odalar", "Şikâyet", "Güvenlik").forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accent,
                        selectedLabelColor = colors.onAccent,
                        containerColor = colors.surface,
                        labelColor = colors.textMuted
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 2
                        ) {
                            listOf(
                                users.size.toString() to "Toplam Kullanıcı",
                                rooms.count { it.status == "ACTIVE" }.toString() to "Aktif Oda",
                                reports.count { it.status == "OPEN" }.toString() to "Açık Şikâyet",
                                users.count { it.banned }.toString() to "Engelli Kullanıcı"
                            ).forEach { (valText, label) ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(valText, style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily), color = colors.accent)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        WatchNestCard {
                            Text("Yönetim Yetkisi Durumu", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                if (isFullAdmin) "Tam yetkili global yönetici olarak giriş yaptınız."
                                else "Moderatör olarak şikâyetleri yönetebilirsiniz. Rol ve güvenlik ayarları global yöneticiye aittir.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                }

                1 -> {
                    items(users, key = { it.userId }) { u ->
                        WatchNestCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GradientAvatar(initials = u.initials, styleId = u.avatarStyle, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        "${u.role} • ${if (u.banned) "Engelli" else "Aktif"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (u.banned) colors.danger else colors.accent
                                    )
                                }
                            }
                            if (isFullAdmin && u.role != "ADMIN" && u.userId != currentUserId) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val nextRole = if (u.role == "MODERATOR") "USER" else "MODERATOR"
                                        onUpdateUserRoleBan(u.userId, nextRole, u.banned)
                                    }) {
                                        Text(if (u.role == "MODERATOR") "Moderatörlüğü Al" else "Moderatör Ata", color = colors.accent, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = { onUpdateUserRoleBan(u.userId, u.role, !u.banned) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (u.banned) colors.success else colors.danger,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(if (u.banned) Icons.Filled.CheckCircle else Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (u.banned) "Engeli Kaldır" else "Engelle", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (roomsError != null) {
                        item {
                            WatchNestCard { Text("Odalar yüklenemedi: $roomsError", color = colors.danger) }
                        }
                    } else if (rooms.isEmpty()) {
                        item {
                            WatchNestCard { Text("Sistemde oda bulunmuyor.", color = colors.textMuted) }
                        }
                    } else {
                        items(rooms, key = { it.id }) { r ->
                            WatchNestCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(
                                            "${r.inviteCode} • ${r.status} • Ev Sahibi: ${r.hostName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = colors.textMuted
                                        )
                                    }
                                    Row {
                                        if (r.status == "ACTIVE") {
                                            IconButton(onClick = { onCloseRoom(r.id) }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Odayı Kapat", tint = colors.warning)
                                            }
                                        }
                                        if (isFullAdmin) {
                                            IconButton(onClick = { onDeleteRoom(r.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Odayı Sil", tint = colors.danger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    if (reportsError != null) {
                        item {
                            WatchNestCard { Text("Şikâyetler yüklenemedi: $reportsError", color = colors.danger) }
                        }
                    } else if (reports.isEmpty()) {
                        item {
                            WatchNestCard { Text("İncelenecek şikâyet yok.", color = colors.textMuted) }
                        }
                    } else {
                        items(reports, key = { it.id }) { rep ->
                            WatchNestCard {
                                Text("${rep.targetType}: ${rep.targetTitle}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(rep.reason, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Bildiren: ${rep.reporterName} • Durum: ${rep.status}", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onResolveReport(rep.id, "RESOLVED") },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.success, contentColor = Color.White)
                                    ) { Text("Çözüldü") }
                                    OutlinedButton(onClick = { onResolveReport(rep.id, "DISMISSED") }) {
                                        Text("Reddet", color = colors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        WatchNestCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = colors.accent)
                                Text("Sistem & Güvenlik Ayarları", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            ConfigSwitchRow("DRM ve Telif Koruması", "Korumalı platform bağlantılarını otomatik engelle", draftConfig.drmEnforcement, isFullAdmin) {
                                draftConfig = draftConfig.copy(drmEnforcement = it)
                            }
                            ConfigSwitchRow("Video Yükleme Açık", "Kullanıcıların yeni video eklemesine izin ver", draftConfig.uploadsEnabled, isFullAdmin) {
                                draftConfig = draftConfig.copy(uploadsEnabled = it)
                            }
                            ConfigSwitchRow("Yeni Kayıtlar Açık", "Yeni hesap oluşturulmasını etkinleştir", draftConfig.registrationsEnabled, isFullAdmin) {
                                draftConfig = draftConfig.copy(registrationsEnabled = it)
                            }
                            ConfigSwitchRow("Misafir Önizleme", "Giriş yapmamış kullanıcılara oda önizlemesi izni", draftConfig.allowGuestView, isFullAdmin) {
                                draftConfig = draftConfig.copy(allowGuestView = it)
                            }
                            if (isFullAdmin) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { onSaveSystemConfig(draftConfig) },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Ayarları Kaydet", fontWeight = FontWeight.Bold)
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
private fun ConfigSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalWatchNestColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent
            )
        )
    }
}
