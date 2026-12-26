package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.FavoriteItem
import com.example.data.LocalPreferences
import com.example.data.MediaUrlValidator
import com.example.data.PreferencesStore
import com.example.data.PublicProfile
import com.example.data.Report
import com.example.data.ScheduledEvent
import com.example.data.SocialRelation
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.UploadedVideo
import com.example.data.UserPrivate
import com.example.data.WatchHistoryItem
import com.example.data.WatchList
import com.example.data.WatchNestAdmins
import com.example.data.WatchNestRepository
import com.example.data.WatchRoom
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchNestViewModel(
    val repository: WatchNestRepository,
    private val preferencesStore: PreferencesStore,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String,
    private val initialEmailVerified: Boolean
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Stream error [$tag]", root)
                emit(UiState.Error(root.message ?: "Veri yüklenemedi"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _localPrefs = MutableStateFlow(LocalPreferences())
    val localPrefs: StateFlow<LocalPreferences> = _localPrefs.asStateFlow()

    val myProfile: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyPublicProfile(currentUserId).toSafeUiState("myProfile")

    val myPrivate: StateFlow<UiState<UserPrivate?>> =
        repository.observeMyPrivate(currentUserId).toSafeUiState("myPrivate")

    val discoverableProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeDiscoverableProfiles(currentUserId).toSafeUiState("discoverableProfiles")

    val publicRooms: StateFlow<UiState<List<WatchRoom>>> =
        repository.observePublicRooms(currentUserId).toSafeUiState("publicRooms")

    val myHostedRooms: StateFlow<UiState<List<WatchRoom>>> =
        repository.observeMyHostedRooms(currentUserId).toSafeUiState("myHostedRooms")

    val publicScheduledEvents: StateFlow<UiState<List<ScheduledEvent>>> =
        repository.observePublicScheduledEvents(currentUserId).toSafeUiState("publicScheduledEvents")

    val myScheduledEvents: StateFlow<UiState<List<ScheduledEvent>>> =
        repository.observeMyScheduledEvents(currentUserId).toSafeUiState("myScheduledEvents")

    val history: StateFlow<UiState<List<WatchHistoryItem>>> =
        repository.observeHistory(currentUserId).toSafeUiState("history")

    val favorites: StateFlow<UiState<List<FavoriteItem>>> =
        repository.observeFavorites(currentUserId).toSafeUiState("favorites")

    val watchLists: StateFlow<UiState<List<WatchList>>> =
        repository.observeLists(currentUserId).toSafeUiState("watchLists")

    val socialRelations: StateFlow<UiState<List<SocialRelation>>> =
        repository.observeSocial(currentUserId).toSafeUiState("social")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toSafeUiState("notifications")

    val myVideos: StateFlow<UiState<List<UploadedVideo>>> =
        repository.observeMyVideos(currentUserId).toSafeUiState("myVideos")

    val publicVideos: StateFlow<UiState<List<UploadedVideo>>> =
        repository.observePublicVideos(currentUserId).toSafeUiState("publicVideos")

    val systemConfig: StateFlow<UiState<SystemConfig?>> =
        repository.observeSystemConfig(currentUserId).toSafeUiState("systemConfig")

    private val _adminRooms = MutableStateFlow<UiState<List<WatchRoom>>>(UiState.Loading)
    val adminRooms: StateFlow<UiState<List<WatchRoom>>> = _adminRooms.asStateFlow()

    private val _adminReports = MutableStateFlow<UiState<List<Report>>>(UiState.Loading)
    val adminReports: StateFlow<UiState<List<Report>>> = _adminReports.asStateFlow()

    private var adminStreamsStarted = false

    val isAdmin: StateFlow<Boolean> = myProfile
        .map { state ->
            val role = (state as? UiState.Success)?.data?.role
            val bootstrapped = WatchNestAdmins.isBootstrappedAdmin(initialEmail, initialEmailVerified)
            bootstrapped || role == "ADMIN"
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            WatchNestAdmins.isBootstrappedAdmin(initialEmail, initialEmailVerified)
        )

    val isModeratorOrAdmin: StateFlow<Boolean> = combine(isAdmin, myProfile) { admin, profState ->
        admin || (profState as? UiState.Success)?.data?.role == "MODERATOR"
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        WatchNestAdmins.isBootstrappedAdmin(initialEmail, initialEmailVerified)
    )

    init {
        viewModelScope.launch {
            preferencesStore.preferences.collect { prefs ->
                _localPrefs.value = prefs
            }
        }
        viewModelScope.launch {
            val prefs = _localPrefs.value
            val result = repository.ensureUserInitialized(
                uid = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                localPrefs = prefs
            )
            if (result.isFailure) {
                emitMessage("Profil senkronize edilemedi: ${result.exceptionOrNull()?.localizedMessage ?: "Bilinmeyen hata"}")
            }
        }
        // Sync cloud preferences down to local DataStore when loaded
        viewModelScope.launch {
            myPrivate.collect { state ->
                val priv = (state as? UiState.Success)?.data ?: return@collect
                val current = _localPrefs.value
                val updated = LocalPreferences(
                    themeId = priv.themeId,
                    accentId = priv.accentId,
                    avatarStyle = priv.avatarStyle,
                    autoQuality = priv.autoQuality,
                    autoPerformanceMode = current.autoPerformanceMode,
                    lowSpecOverride = current.lowSpecOverride
                )
                _localPrefs.value = updated
                preferencesStore.save(updated)
            }
        }
    }

    fun startAdminStreamsIfAllowed() {
        if (adminStreamsStarted) return
        adminStreamsStarted = true
        viewModelScope.launch {
            repository.observeReportsAdmin(currentUserId)
                .map<List<Report>, UiState<List<Report>>> { UiState.Success(it) }
                .catch { e ->
                    val fsError = generateSequence(e) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && e is CancellationException) throw e
                    emit(UiState.Error((fsError ?: e).message ?: "Şikâyetler yüklenemedi"))
                }
                .collect { _adminReports.value = it }
        }
        viewModelScope.launch {
            repository.observeAllRoomsAdmin(currentUserId)
                .map<List<WatchRoom>, UiState<List<WatchRoom>>> { UiState.Success(it) }
                .catch { e ->
                    val fsError = generateSequence(e) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && e is CancellationException) throw e
                    emit(UiState.Error((fsError ?: e).message ?: "Odalar yüklenemedi"))
                }
                .collect { _adminRooms.value = it }
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun currentDisplayName(): String {
        val prof = (myProfile.value as? UiState.Success)?.data
        return prof?.displayName?.ifBlank { initialDisplayName.ifBlank { "İzleyici" } }
            ?: initialDisplayName.ifBlank { "İzleyici" }
    }

    fun currentProfileOrDefault(): PublicProfile {
        val prof = (myProfile.value as? UiState.Success)?.data
        if (prof != null) return prof
        return PublicProfile(
            userId = currentUserId,
            displayName = currentDisplayName(),
            initials = com.example.data.buildInitials(currentDisplayName()),
            avatarStyle = _localPrefs.value.avatarStyle
        )
    }

    fun saveAppearanceAndProfile(
        displayName: String = currentDisplayName(),
        bio: String = (myProfile.value as? UiState.Success)?.data?.bio.orEmpty(),
        themeId: String = _localPrefs.value.themeId,
        accentId: String = _localPrefs.value.accentId,
        avatarStyle: String = _localPrefs.value.avatarStyle,
        autoQuality: Boolean = _localPrefs.value.autoQuality,
        notificationsEnabled: Boolean = (myPrivate.value as? UiState.Success)?.data?.notificationsEnabled ?: true
    ) {
        val current = _localPrefs.value
        val newPrefs = LocalPreferences(
            themeId = themeId,
            accentId = accentId,
            avatarStyle = avatarStyle,
            autoQuality = autoQuality,
            autoPerformanceMode = current.autoPerformanceMode,
            lowSpecOverride = current.lowSpecOverride
        )
        _localPrefs.value = newPrefs
        viewModelScope.launch {
            preferencesStore.save(newPrefs)
            val res = repository.updateProfilePreferences(
                displayName = displayName,
                bio = bio,
                themeId = themeId,
                accentId = accentId,
                avatarStyle = avatarStyle,
                autoQuality = autoQuality,
                notificationsEnabled = notificationsEnabled
            )
            if (res.isFailure) {
                emitMessage("Ayarlar kaydedilemedi: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun savePerformancePrefs(autoPerformanceMode: Boolean, lowSpecOverride: Boolean) {
        val current = _localPrefs.value
        val updated = current.copy(
            autoPerformanceMode = autoPerformanceMode,
            lowSpecOverride = lowSpecOverride
        )
        _localPrefs.value = updated
        viewModelScope.launch {
            preferencesStore.save(updated)
        }
    }

    fun createAndOpenRoom(
        title: String,
        description: String,
        videoUrl: String,
        visibility: String,
        durationMs: Long = 0L,
        initialPositionMs: Long = 0L,
        qualityLabel: String = "Otomatik",
        pin: String = "",
        onRoomReady: (String) -> Unit
    ) {
        val check = MediaUrlValidator.checkUrl(videoUrl)
        if (check.status == com.example.data.LinkSupportStatus.DRM_RESTRICTED) {
            emitMessage("DRM korumalı bağlantılar desteklenmiyor. Lütfen MP4/HLS veya kendi videonuzu kullanın.")
            return
        }
        if (check.status == com.example.data.LinkSupportStatus.INVALID) {
            emitMessage(check.explanation)
            return
        }
        viewModelScope.launch {
            val res = repository.createRoom(
                title = title,
                description = description,
                videoUrl = videoUrl,
                sourceType = check.sourceType,
                visibility = visibility,
                hostName = currentDisplayName(),
                durationMs = durationMs,
                initialPositionMs = initialPositionMs,
                qualityLabel = qualityLabel,
                pin = pin
            )
            res.onSuccess { room ->
                val pinNote = if (room.pinProtected) " (PIN korumalı)" else ""
                emitMessage("Oda oluşturuldu: ${room.inviteCode}$pinNote")
                onRoomReady(room.id)
            }.onFailure {
                emitMessage("Oda oluşturulamadı: ${it.localizedMessage}")
            }
        }
    }

    fun createScheduledEvent(
        title: String,
        description: String,
        videoUrl: String,
        scheduledAtMs: Long,
        visibility: String,
        onCreated: (ScheduledEvent) -> Unit = {}
    ) {
        val check = MediaUrlValidator.checkUrl(videoUrl)
        if (!check.canOpenRoom) {
            emitMessage(check.explanation)
            return
        }
        viewModelScope.launch {
            repository.createScheduledEvent(
                hostName = currentDisplayName(),
                title = title,
                description = description,
                videoUrl = videoUrl,
                sourceType = check.sourceType,
                scheduledAtMs = scheduledAtMs,
                visibility = visibility
            ).onSuccess { event ->
                emitMessage("Film gecesi planlandı: ${event.title}")
                onCreated(event)
            }.onFailure {
                emitMessage("Planlama hatası: ${it.localizedMessage}")
            }
        }
    }

    fun toggleEventRsvp(event: ScheduledEvent, onJoined: (ScheduledEvent) -> Unit = {}) {
        viewModelScope.launch {
            repository.toggleEventRsvp(event)
                .onSuccess { joined ->
                    if (joined) {
                        emitMessage("Hatırlatma listene eklendi.")
                        onJoined(event)
                    } else {
                        emitMessage("Hatırlatma kaldırıldı.")
                    }
                }
                .onFailure {
                    emitMessage("İşlem başarısız oldu.")
                }
        }
    }

    fun deleteScheduledEvent(eventId: String) {
        viewModelScope.launch {
            repository.deleteScheduledEvent(eventId)
                .onSuccess { emitMessage("Planlanan film gecesi silindi.") }
                .onFailure { emitMessage("Silinemedi.") }
        }
    }

    fun leaveRoomSafely(
        roomId: String,
        title: String?,
        videoUrl: String?,
        sourceType: String?,
        positionMs: Long,
        durationMs: Long
    ) {
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            if (!title.isNullOrBlank() && !videoUrl.isNullOrBlank() && !sourceType.isNullOrBlank()) {
                repository.saveWatchHistory(
                    title = title,
                    sourceUrl = videoUrl,
                    sourceType = sourceType,
                    positionMs = positionMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(0L)
                )
            }
            repository.leaveRoomPresence(roomId)
        }
    }

    fun joinRoomByCode(code: String, onRoomReady: (String) -> Unit) {
        if (code.trim().isBlank()) {
            emitMessage("Lütfen bir oda kodu girin (örn. WN-AB12CD).")
            return
        }
        viewModelScope.launch {
            repository.findRoomIdByInviteCode(code)
                .onSuccess { onRoomReady(it) }
                .onFailure { emitMessage(it.localizedMessage ?: "Oda bulunamadı.") }
        }
    }

    fun toggleFollow(target: PublicProfile, isCurrentlyFollowing: Boolean) {
        viewModelScope.launch {
            val res = if (isCurrentlyFollowing) {
                repository.removeSocialRelation(target.userId)
            } else {
                repository.setSocialRelation(target, "FOLLOWING")
            }
            if (res.isSuccess) {
                emitMessage(if (isCurrentlyFollowing) "Takip bırakıldı." else "${target.displayName} takip edildi.")
            } else {
                emitMessage("İşlem başarısız oldu.")
            }
        }
    }

    fun blockUser(target: PublicProfile) {
        viewModelScope.launch {
            val res = repository.setSocialRelation(target, "BLOCKED")
            if (res.isSuccess) emitMessage("${target.displayName} engellendi.")
            else emitMessage("Engelleme başarısız.")
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            val res = repository.removeSocialRelation(targetUid)
            if (res.isSuccess) emitMessage("Engel kaldırıldı.")
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
                .onSuccess { emitMessage("Video kütüphaneden kaldırıldı.") }
                .onFailure { emitMessage("Video silinemedi.") }
        }
    }

    fun deleteHistory(id: String) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun saveFavorite(title: String, sourceUrl: String, sourceType: String, rating: Long) {
        viewModelScope.launch {
            val res = repository.saveFavorite(title, sourceUrl, sourceType, rating)
            if (res.isSuccess) emitMessage("Favorilere kaydedildi ($rating/5 ★).")
        }
    }

    fun deleteFavorite(id: String) {
        viewModelScope.launch {
            repository.deleteFavorite(id)
        }
    }

    fun createList(name: String, description: String) {
        viewModelScope.launch {
            repository.createWatchList(name, description)
                .onSuccess { emitMessage("Liste oluşturuldu.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Liste oluşturulamadı.") }
        }
    }

    fun addItemToList(list: WatchList, title: String, url: String) {
        viewModelScope.launch {
            repository.addItemToList(list, title, url)
                .onSuccess { emitMessage("Listeye eklendi.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Eklenemedi.") }
        }
    }

    fun deleteList(listId: String) {
        viewModelScope.launch {
            repository.deleteWatchList(listId)
        }
    }

    fun markNotificationSeen(id: String) {
        viewModelScope.launch {
            repository.markNotificationSeen(id)
        }
    }

    fun submitReport(targetType: String, targetId: String, targetTitle: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(currentDisplayName(), targetType, targetId, targetTitle, reason)
                .onSuccess { emitMessage("Şikâyetiniz moderasyon ekibine iletildi.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Şikâyet gönderilemedi.") }
        }
    }

    fun inviteFriendToRoom(friendUid: String, room: WatchRoom) {
        viewModelScope.launch {
            repository.sendRoomInviteNotification(friendUid, currentDisplayName(), room)
                .onSuccess { emitMessage("Davet gönderildi.") }
                .onFailure { emitMessage("Davet gönderilemedi.") }
        }
    }

    // --- Admin Actions ---

    fun adminSetUserRole(targetUid: String, newRole: String, banned: Boolean) {
        viewModelScope.launch {
            repository.adminUpdateUser(targetUid, newRole, banned)
                .onSuccess { emitMessage("Kullanıcı yetkisi/durumu güncellendi.") }
                .onFailure { emitMessage("Yetki hatası: ${it.localizedMessage}") }
        }
    }

    fun adminCloseRoom(roomId: String) {
        viewModelScope.launch {
            repository.closeRoom(roomId)
                .onSuccess { emitMessage("Oda kapatıldı.") }
                .onFailure { emitMessage("Oda kapatılamadı.") }
        }
    }

    fun adminDeleteRoom(roomId: String) {
        viewModelScope.launch {
            repository.deleteRoom(roomId)
                .onSuccess { emitMessage("Oda silindi.") }
                .onFailure { emitMessage("Oda silinemedi.") }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            repository.updateReportStatus(reportId, status)
                .onSuccess { emitMessage("Şikâyet durumu: $status") }
                .onFailure { emitMessage("Güncellenemedi.") }
        }
    }

    fun adminSaveSystemConfig(config: SystemConfig) {
        viewModelScope.launch {
            repository.saveSystemConfig(config)
                .onSuccess { emitMessage("Güvenlik ayarları kaydedildi.") }
                .onFailure { emitMessage("Ayarlar kaydedilemedi.") }
        }
    }

    suspend fun setOfflineBeforeSignOut() {
        repository.setOnlineStatus(currentUserId, false)
    }

    companion object {
        private const val TAG = "WatchNestVM"
    }
}
