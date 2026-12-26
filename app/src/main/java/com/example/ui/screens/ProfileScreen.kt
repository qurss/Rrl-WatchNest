package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import android.widget.Toast
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ApkShareHelper
import com.example.data.DevicePerformanceProfile
import com.example.data.LocalPreferences
import com.example.data.PublicProfile
import com.example.data.SharePackageFormat
import com.example.data.resolveEffectiveLowSpec
import kotlinx.coroutines.launch
import com.example.ui.components.GradientAvatar
import com.example.ui.components.SectionDivider
import com.example.ui.components.WatchNestCard
import com.example.ui.components.watchNestTextFieldColors
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WatchNestCatalog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: PublicProfile,
    email: String,
    prefs: LocalPreferences,
    deviceProfile: DevicePerformanceProfile,
    isModeratorOrAdmin: Boolean,
    notificationsEnabled: Boolean,
    onUpdateAppearance: (
        displayName: String,
        themeId: String,
        accentId: String,
        avatarStyle: String,
        autoQuality: Boolean,
        notificationsEnabled: Boolean
    ) -> Unit,
    onUpdatePerformance: (autoPerformanceMode: Boolean, lowSpecOverride: Boolean) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    val context = LocalContext.current
    val shareScope = rememberCoroutineScope()
    val appVersion = remember(context) { ApkShareHelper.getAppVersionName(context) }
    var sharingFormat by remember { mutableStateOf<SharePackageFormat?>(null) }
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Hesap ve Kişiselleştirme",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Profilini, avatarını, temanı ve oturumunu yönet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted
                )
            }
        }

        // Signed-in Profile Card
        item {
            WatchNestCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GradientAvatar(
                        initials = profile.initials,
                        styleId = prefs.avatarStyle,
                        size = 58.dp,
                        selectedRing = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        if (email.isNotBlank()) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = when (profile.role) {
                                    "ADMIN" -> "Global Yönetici"
                                    "MODERATOR" -> "Moderatör"
                                    else -> "WatchNest Üyesi"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Görünen Ad", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = watchNestTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_name_input")
                    )
                    Button(
                        onClick = {
                            onUpdateAppearance(
                                nameInput.trim().ifBlank { profile.displayName },
                                prefs.themeId,
                                prefs.accentId,
                                prefs.avatarStyle,
                                prefs.autoQuality,
                                notificationsEnabled
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Text("Uygula")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isModeratorOrAdmin) {
                        Button(
                            onClick = onOpenAdminPanel,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceElevated,
                                contentColor = colors.accent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .testTag("open_admin_panel_button")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yönetici Paneli")
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Çıkış Yap", color = colors.danger)
                    }
                }
            }
        }

        // Theme, Accent, Avatar & Auto-Quality Card matching Screenshots 1 & 7
        item {
            WatchNestCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Text("Tema, Renk ve Avatar", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(16.dp))

                Text("Tema Seçimi", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2
                ) {
                    WatchNestCatalog.themes.forEach { preset ->
                        val selected = prefs.themeId == preset.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(preset.surface)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) colors.accent else preset.border,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onUpdateAppearance(
                                        profile.displayName,
                                        preset.id,
                                        prefs.accentId,
                                        prefs.avatarStyle,
                                        prefs.autoQuality,
                                        notificationsEnabled
                                    )
                                }
                                .padding(12.dp)
                                .testTag("theme_${preset.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(preset.background)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = preset.onBackground
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text("Vurgu Rengi", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WatchNestCatalog.accents.forEach { accent ->
                        val selected = prefs.accentId == accent.id
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .border(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) accent.primary else colors.border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onUpdateAppearance(
                                        profile.displayName,
                                        prefs.themeId,
                                        accent.id,
                                        prefs.avatarStyle,
                                        prefs.autoQuality,
                                        notificationsEnabled
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("accent_${accent.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(accent.primary)
                            )
                            Text(
                                text = accent.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) accent.primary else colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text("Avatar Stili", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WatchNestCatalog.avatarStyles.forEach { style ->
                        val selected = prefs.avatarStyle == style.id
                        GradientAvatar(
                            initials = profile.initials,
                            styleId = style.id,
                            size = 56.dp,
                            selectedRing = selected,
                            modifier = Modifier
                                .clickable {
                                    onUpdateAppearance(
                                        profile.displayName,
                                        prefs.themeId,
                                        prefs.accentId,
                                        style.id,
                                        prefs.autoQuality,
                                        notificationsEnabled
                                    )
                                }
                                .testTag("avatar_${style.id}")
                        )
                    }
                }

                SectionDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateAppearance(
                                profile.displayName,
                                prefs.themeId,
                                prefs.accentId,
                                prefs.avatarStyle,
                                !prefs.autoQuality,
                                notificationsEnabled
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Otomatik Kalite Seçimi",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "HLS yayınlarda bağlantı hızına göre 144p–4K geçişi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                    Checkbox(
                        checked = prefs.autoQuality,
                        onCheckedChange = { checked ->
                            onUpdateAppearance(
                                profile.displayName,
                                prefs.themeId,
                                prefs.accentId,
                                prefs.avatarStyle,
                                checked,
                                notificationsEnabled
                            )
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accent,
                            checkmarkColor = colors.onAccent,
                            uncheckedColor = colors.textMuted
                        ),
                        modifier = Modifier.testTag("auto_quality_checkbox")
                    )
                }
            }
        }

        // Performance & Auto Low-Spec Optimization Card
        item {
            val effectiveLowSpec = resolveEffectiveLowSpec(
                autoPerformanceMode = prefs.autoPerformanceMode,
                lowSpecOverride = prefs.lowSpecOverride,
                profile = deviceProfile
            )
            WatchNestCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Text("Performans ve Düşük Sistem Modu", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = deviceProfile.summaryText,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = if (deviceProfile.recommendsLowSpec) colors.warning else colors.success
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (effectiveLowSpec) {
                        "Aktif: Düşük Sistem Modu (animasyonlar hafifletildi, bellek tamponu küçültüldü, varsayılan kalite 720p, daha az arka plan yenilemesi)."
                    } else {
                        "Aktif: Standart Mod (tam animasyon, gradyanlar ve 4K'ya kadar uyarlamalı kalite)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdatePerformance(!prefs.autoPerformanceMode, prefs.lowSpecOverride)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Otomatik Optimizasyon", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "Cihazın RAM ve çekirdek gücüne göre düşük sistem modunu kendiliğinden aç/kapat",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Switch(
                        checked = prefs.autoPerformanceMode,
                        onCheckedChange = { checked ->
                            onUpdatePerformance(checked, if (checked) deviceProfile.recommendsLowSpec else effectiveLowSpec)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.accent
                        ),
                        modifier = Modifier.testTag("auto_performance_switch")
                    )
                }

                SectionDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdatePerformance(false, !effectiveLowSpec)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Düşük Sistem Modu (Manuel)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            if (prefs.autoPerformanceMode) "Değiştirdiğinde otomatik mod kapanıp seçimin uygulanır" else "Pil ve RAM tasarrufu için hafifletilmiş arayüz & oynatıcı",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Switch(
                        checked = effectiveLowSpec,
                        onCheckedChange = { checked ->
                            onUpdatePerformance(false, checked)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.warning
                        ),
                        modifier = Modifier.testTag("low_spec_manual_switch")
                    )
                }
            }
        }

        // Stats and Badges Card matching Screenshot 4
        item {
            WatchNestCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Text("İstatistikler ve Rozetler", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Gerçek izleme ve oda aktivitenle otomatik güncellenir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    modifier = Modifier
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable {
                            onUpdateAppearance(
                                profile.displayName,
                                prefs.themeId,
                                prefs.accentId,
                                prefs.avatarStyle,
                                prefs.autoQuality,
                                !notificationsEnabled
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (notificationsEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            tint = if (notificationsEnabled) colors.success else colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (notificationsEnabled) "Bildirimler Açık" else "Bildirimler Kapalı",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val stats = listOf(
                    "${profile.watchMinutes} dk" to "İzleme Süresi",
                    profile.roomsCreated.toString() to "Açılan Oda",
                    profile.messagesSent.toString() to "Gönderilen Mesaj",
                    profile.pollVotes.toString() to "Anket Oyu",
                    profile.sceneNotes.toString() to "Sahne Notu"
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2
                ) {
                    stats.forEach { (value, label) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                val badges = listOf(
                    Triple("İlk Adım", "${profile.watchMinutes.coerceAtMost(1)} / 1 dk", "İlk odanı aç veya 1 dakika izle.") to (profile.watchMinutes >= 1 || profile.roomsCreated >= 1),
                    Triple("Sinema Tutkunu", "${profile.watchMinutes.coerceAtMost(30)} / 30 dk", "Toplam 30 dakika birlikte izle.") to (profile.watchMinutes >= 30),
                    Triple("Ev Sahibi", "${profile.roomsCreated.coerceAtMost(3)} / 3 oda", "Arkadaşların için 3 izleme odası aç.") to (profile.roomsCreated >= 3),
                    Triple("Sohbet Ustası", "${profile.messagesSent.coerceAtMost(10)} / 10 mesaj", "Canlı odalarda 10 mesaj gönder.") to (profile.messagesSent >= 10)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2
                ) {
                    badges.forEach { (info, unlocked) ->
                        val (title, progress, desc) = info
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (unlocked) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    if (unlocked) colors.accent else colors.border.copy(alpha = 0.6f),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = if (unlocked) colors.accent else colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = progress,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (unlocked) colors.accent else colors.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Share Installed App Card (Quick Share / WhatsApp / Telegram)
        item {
            WatchNestCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Text("Uygulamayı Paylaş", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "WatchNest v$appVersion paketini Quick Share, WhatsApp veya Bluetooth ile arkadaşlarına gönder. ZIP seçeneği .apk engelleyen uygulamalar içindir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (sharingFormat != null) return@Button
                            sharingFormat = SharePackageFormat.APK
                            shareScope.launch {
                                ApkShareHelper.prepareAndShare(context, SharePackageFormat.APK)
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            it.localizedMessage ?: "APK paylaşılamadı.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                sharingFormat = null
                            }
                        },
                        enabled = sharingFormat == null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_app_apk_button")
                    ) {
                        if (sharingFormat == SharePackageFormat.APK) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("APK Paylaş")
                    }
                    OutlinedButton(
                        onClick = {
                            if (sharingFormat != null) return@OutlinedButton
                            sharingFormat = SharePackageFormat.ZIP
                            shareScope.launch {
                                ApkShareHelper.prepareAndShare(context, SharePackageFormat.ZIP)
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            it.localizedMessage ?: "ZIP hazırlanamadı.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                sharingFormat = null
                            }
                        },
                        enabled = sharingFormat == null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_app_zip_button")
                    ) {
                        if (sharingFormat == SharePackageFormat.ZIP) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                Icons.Filled.FolderZip,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ZIP Paylaş", color = colors.textPrimary)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
