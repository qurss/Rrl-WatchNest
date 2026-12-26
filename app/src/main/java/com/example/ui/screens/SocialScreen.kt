package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FavoriteItem
import com.example.data.PublicProfile
import com.example.data.SocialRelation
import com.example.data.WatchHistoryItem
import com.example.data.WatchList
import com.example.data.formatDuration
import com.example.ui.components.GradientAvatar
import com.example.ui.components.WatchNestCard
import com.example.ui.components.watchNestTextFieldColors
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun SocialScreen(
    currentUserId: String,
    profiles: List<PublicProfile>,
    relations: List<SocialRelation>,
    history: List<WatchHistoryItem>,
    favorites: List<FavoriteItem>,
    watchLists: List<WatchList>,
    onToggleFollow: (PublicProfile, Boolean) -> Unit,
    onBlockUser: (PublicProfile) -> Unit,
    onUnblockUser: (String) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onSaveFavorite: (title: String, url: String, type: String, rating: Long) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onCreateList: (name: String, desc: String) -> Unit,
    onAddItemToList: (WatchList, String, String) -> Unit,
    onDeleteList: (String) -> Unit,
    onPlayUrl: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var newListName by remember { mutableStateOf("") }
    var newListDesc by remember { mutableStateOf("") }

    val blockedIds = remember(relations) { relations.filter { it.relation == "BLOCKED" }.map { it.targetUid }.toSet() }
    val followingIds = remember(relations) { relations.filter { it.relation == "FOLLOWING" }.map { it.targetUid }.toSet() }

    val onlineOthers = remember(profiles, searchQuery, blockedIds, currentUserId) {
        profiles.filter {
            it.userId != currentUserId &&
                it.userId !in blockedIds &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val blockedRelations = remember(relations) { relations.filter { it.relation == "BLOCKED" } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Sosyal ve Kütüphane",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Çevrimiçi arkadaşların, izleme geçmişin, favorilerin, listelerin ve puanların.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted
                )
            }
        }

        // Segmented Pill Bar matching Screenshots 5 & 6
        item {
            val tabs = listOf(
                Triple(0, "Kişiler", Icons.Filled.Group),
                Triple(1, "Geçmiş", Icons.Filled.History),
                Triple(2, "Favoriler", Icons.Filled.FavoriteBorder),
                Triple(3, "Listeler", Icons.Filled.PlaylistAdd)
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEach { (idx, label, icon) ->
                        val active = selectedTab == idx
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accent else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("social_tab_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) colors.onAccent else colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.onAccent else colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    WatchNestCard {
                        Text(
                            text = "Kullanıcılar (${onlineOthers.size} • ${onlineOthers.count { it.online }} çevrimiçi)",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Kullanıcı ara...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = watchNestTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_search_input")
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (onlineOthers.isEmpty()) {
                            Text(
                                text = "Şu an senden başka çevrimiçi kullanıcı görünmüyor. Bu bağlantıyı bir arkadaşına göndererek canlı eşleşmeyi deneyebilirsin.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textMuted,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                onlineOthers.forEach { user ->
                                    val isFollowing = user.userId in followingIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.surfaceElevated)
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box {
                                            GradientAvatar(
                                                initials = user.initials,
                                                styleId = user.avatarStyle,
                                                size = 42.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(11.dp)
                                                    .clip(CircleShape)
                                                    .background(if (user.online) colors.success else colors.textMuted)
                                                    .border(1.5.dp, colors.surfaceElevated, CircleShape)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (user.online) "Çevrimiçi" else "Çevrimdışı",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (user.online) colors.success else colors.textMuted
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleFollow(user, isFollowing) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = if (isFollowing) "Takipte" else "Takip Et",
                                                color = if (isFollowing) colors.accent else colors.textPrimary,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                        IconButton(onClick = { onBlockUser(user) }) {
                                            Icon(
                                                Icons.Filled.Block,
                                                contentDescription = "Engelle",
                                                tint = colors.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    WatchNestCard {
                        Text(
                            text = "Engellenenler (${blockedRelations.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (blockedRelations.isEmpty()) {
                            Text(
                                text = "Engellenen kullanıcı yok.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                blockedRelations.forEach { rel ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            rel.displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colors.textPrimary
                                        )
                                        OutlinedButton(onClick = { onUnblockUser(rel.targetUid) }) {
                                            Text("Engeli Kaldır", color = colors.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (history.isEmpty()) {
                    item {
                        WatchNestCard {
                            Text(
                                "Henüz izleme geçmişin yok. Bir oda açarak izlemeye başladığında kaldığın saniye burada kaydedilir.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    items(history, key = { it.id }) { item ->
                        WatchNestCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "${formatDuration(item.positionMs)} / ${formatDuration(item.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = colors.textMuted
                                    )
                                }
                                IconButton(onClick = {
                                    onSaveFavorite(item.title, item.sourceUrl, item.sourceType, item.rating.coerceAtLeast(5L))
                                }) {
                                    Icon(Icons.Filled.FavoriteBorder, contentDescription = "Favorile", tint = colors.accent)
                                }
                                IconButton(onClick = { onResumeHistory(item) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Devam Et", tint = colors.success)
                                }
                                IconButton(onClick = { onDeleteHistory(item.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = colors.danger)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (favorites.isEmpty()) {
                    item {
                        WatchNestCard {
                            Text(
                                "Henüz favori eklenmedi. İzleme odalarında veya geçmişinde kalp simgesine dokunarak favorilerine ekleyebilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    items(favorites, key = { it.id }) { fav ->
                        WatchNestCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        (1..5).forEach { star ->
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = "$star yıldız",
                                                tint = if (star <= fav.rating) Color(0xFFF5A623) else colors.border,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable {
                                                        onSaveFavorite(fav.title, fav.sourceUrl, fav.sourceType, star.toLong())
                                                    }
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onPlayUrl(fav.title, fav.sourceUrl) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "İzle", tint = colors.accent)
                                }
                                IconButton(onClick = { onDeleteFavorite(fav.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = colors.danger)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    WatchNestCard {
                        Text("Yeni İzleme Listesi", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newListName,
                            onValueChange = { newListName = it },
                            placeholder = { Text("Liste adı (örn. Hafta Sonu Filmleri)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = watchNestTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newListDesc,
                            onValueChange = { newListDesc = it },
                            placeholder = { Text("Kısa açıklama") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = watchNestTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (newListName.isNotBlank()) {
                                    onCreateList(newListName, newListDesc)
                                    newListName = ""
                                    newListDesc = ""
                                }
                            },
                            enabled = newListName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Liste Oluştur")
                        }
                    }
                }
                items(watchLists, key = { it.id }) { list ->
                    WatchNestCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(list.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                if (list.description.isNotBlank()) {
                                    Text(list.description, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                            }
                            IconButton(onClick = { onDeleteList(list.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = colors.danger)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (list.itemTitles.isEmpty()) {
                            Text(
                                "Bu listede henüz video yok.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        } else {
                            list.itemTitles.forEachIndexed { idx, t ->
                                val u = list.itemUrls.getOrNull(idx).orEmpty()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = u.isNotBlank()) { onPlayUrl(t, u) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(t, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (history.isNotEmpty()) {
                            val latest = history.first()
                            OutlinedButton(
                                onClick = { onAddItemToList(list, latest.title, latest.sourceUrl) }
                            ) {
                                Text("Son İzleneni Ekle", color = colors.accent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
