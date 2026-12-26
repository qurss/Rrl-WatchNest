package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "İzleyici",
    val initials: String = "İZ",
    val avatarStyle: String = "sunset",
    val bio: String = "",
    val online: Boolean = true,
    val discoverable: Boolean = true,
    val role: String = "USER",
    val banned: Boolean = false,
    val watchMinutes: Long = 0L,
    val roomsCreated: Long = 0L,
    val messagesSent: Long = 0L,
    val pollVotes: Long = 0L,
    val sceneNotes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val themeId: String = "forest",
    val accentId: String = "sky",
    val avatarStyle: String = "sunset",
    val autoQuality: Boolean = true,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceUrl: String = "",
    val thumbnailUrl: String = "",
    val sourceType: String = "DIRECT_MP4",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val rating: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceUrl: String = "",
    val thumbnailUrl: String = "",
    val sourceType: String = "DIRECT_MP4",
    val rating: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val itemTitles: List<String> = emptyList(),
    val itemUrls: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialRelation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUid: String = "",
    val displayName: String = "",
    val initials: String = "WN",
    val avatarStyle: String = "ocean",
    val relation: String = "FOLLOWING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val title: String = "",
    val body: String = "",
    val roomId: String = "",
    val roomCode: String = "",
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val controllerUid: String = "",
    val controllerName: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val sourceType: String = "DIRECT_MP4",
    val visibility: String = "PUBLIC",
    val inviteCode: String = "",
    val status: String = "ACTIVE",
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackRate: Double = 1.0,
    val viewerCount: Long = 1L,
    val qualityLabel: String = "Otomatik",
    val pinProtected: Boolean = false,
    val pinHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatarStyle: String = "sky",
    val text: String = "",
    val kind: String = "CHAT",
    val emoji: String = "",
    val replyToId: String = "",
    val replyToSender: String = "",
    val replyToText: String = "",
    val pinned: Boolean = false,
    val spoiler: Boolean = false,
    val voiceClipBase64: String = "",
    val voiceDurationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QueueItem(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val addedByUid: String = "",
    val addedByName: String = "",
    val title: String = "",
    val videoUrl: String = "",
    val sourceType: String = "DIRECT_MP4",
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduledEvent(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val sourceType: String = "DIRECT_MP4",
    val scheduledAtMs: Long = 0L,
    val visibility: String = "PUBLIC",
    val inviteCode: String = "",
    val rsvpUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val initials: String = "WN",
    val avatarStyle: String = "sky",
    val voiceConnected: Boolean = false,
    val muted: Boolean = true,
    val speaking: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SceneNote(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val timestampMs: Long = 0L,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPoll(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val creatorUid: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val counts: List<Long> = emptyList(),
    val voterUids: List<String> = emptyList(),
    val closed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UploadedVideo(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val title: String = "",
    val sourceUrl: String = "",
    val thumbnailUrl: String = "",
    val sourceType: String = "LOCAL_URI",
    val mimeType: String = "video/mp4",
    val fileSizeBytes: Long = 0L,
    val chunkCount: Long = 1L,
    val uploadedChunks: Long = 1L,
    val uploadStatus: String = "READY",
    val visibility: String = "PRIVATE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Report(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = "ROOM",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemConfig(
    @DocumentId val id: String = "global",
    val allowGuestView: Boolean = false,
    val drmEnforcement: Boolean = true,
    val uploadsEnabled: Boolean = true,
    val registrationsEnabled: Boolean = true,
    val maxUploadMb: Long = 2048L,
    val maintenanceMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object WatchNestAdmins {
    val BOOTSTRAPPED_EMAILS = setOf(
        "190906785az@gmail.com",
        "qurss991@gmail.com"
    )

    fun isBootstrappedAdmin(email: String, emailVerified: Boolean): Boolean =
        emailVerified && email.trim().lowercase(java.util.Locale.US) in BOOTSTRAPPED_EMAILS
}

fun buildInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val raw = when {
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}"
        parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2)
        parts.size == 1 -> parts[0].take(1)
        else -> "WN"
    }
    return raw.uppercase(java.util.Locale("tr", "TR")).take(4)
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
