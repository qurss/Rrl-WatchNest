package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

class WatchNestRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")

    private fun isBootstrappedAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return WatchNestAdmins.isBootstrappedAdmin(user.email.orEmpty(), user.isEmailVerified)
    }

    private fun <T> Flow<T>.logAndRethrowFirestore(
        op: OperationType,
        path: String,
        uid: String
    ): Flow<T> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val ex = fsError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }

    private suspend inline fun <T> safeWrite(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "WN-$suffix"
    }

    private fun safeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item_1" }

    // --- User Bootstrap & Presence ---

    suspend fun ensureUserInitialized(
        uid: String,
        displayName: String,
        email: String,
        localPrefs: LocalPreferences
    ): Result<Unit> = safeWrite(OperationType.WRITE, "publicProfiles/$uid") {
        val pubRef = db.collection("publicProfiles").document(uid)
        val privRef = db.collection("users").document(uid)
        val cleanName = displayName.trim().ifBlank { "WatchNest İzleyici" }.take(60)
        val initials = buildInitials(cleanName)
        val isAdminUser = isBootstrappedAdminEmail()

        val pubSnap = pubRef.get().await()
        if (!pubSnap.exists()) {
            pubRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "initials" to initials,
                    "avatarStyle" to localPrefs.avatarStyle,
                    "bio" to "",
                    "online" to true,
                    "discoverable" to true,
                    "role" to if (isAdminUser) "ADMIN" else "USER",
                    "banned" to false,
                    "watchMinutes" to 0L,
                    "roomsCreated" to 0L,
                    "messagesSent" to 0L,
                    "pollVotes" to 0L,
                    "sceneNotes" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            pubRef.update(
                mapOf(
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (isAdminUser && pubSnap.getString("role") != "ADMIN") {
                pubRef.update(
                    mapOf(
                        "role" to "ADMIN",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        val privSnap = privRef.get().await()
        if (!privSnap.exists()) {
            privRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to email.take(254),
                    "themeId" to localPrefs.themeId,
                    "accentId" to localPrefs.accentId,
                    "avatarStyle" to localPrefs.avatarStyle,
                    "autoQuality" to localPrefs.autoQuality,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun setOnlineStatus(uid: String, online: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "publicProfiles/$uid") {
            db.collection("publicProfiles").document(uid).update(
                mapOf(
                    "online" to online,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Observers ---

    fun observeMyPublicProfile(uid: String): Flow<PublicProfile?> =
        db.collection("publicProfiles").document(uid)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.GET, "publicProfiles/$uid", uid)

    fun observeDiscoverableProfiles(uid: String): Flow<List<PublicProfile>> =
        db.collection("publicProfiles")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { it.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.LIST, "publicProfiles", uid)

    fun observeMyPrivate(uid: String): Flow<UserPrivate?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.GET, "users/$uid", uid)

    fun observeHistory(uid: String): Flow<List<WatchHistoryItem>> =
        db.collection("users").document(uid).collection("history")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "users/$uid/history", uid)

    fun observeFavorites(uid: String): Flow<List<FavoriteItem>> =
        db.collection("users").document(uid).collection("favorites")
            .snapshots()
            .map { snap ->
                snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "users/$uid/favorites", uid)

    fun observeLists(uid: String): Flow<List<WatchList>> =
        db.collection("users").document(uid).collection("lists")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "users/$uid/lists", uid)

    fun observeSocial(uid: String): Flow<List<SocialRelation>> =
        db.collection("users").document(uid).collection("social")
            .snapshots()
            .map { snap ->
                snap.toObjects(SocialRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "users/$uid/social", uid)

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "users/$uid/notifications", uid)

    fun observePublicRooms(uid: String): Flow<List<WatchRoom>> =
        db.collection("rooms")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "ACTIVE" }
                    .sortedByDescending { it.viewerCount }
            }
            .logAndRethrowFirestore(OperationType.LIST, "rooms", uid)

    fun observeMyHostedRooms(uid: String): Flow<List<WatchRoom>> =
        db.collection("rooms")
            .whereEqualTo("hostUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "rooms", uid)

    fun observeAllRoomsAdmin(uid: String): Flow<List<WatchRoom>> =
        db.collection("rooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "rooms", uid)

    fun observeMyVideos(uid: String): Flow<List<UploadedVideo>> =
        db.collection("videos")
            .whereEqualTo("ownerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(UploadedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "videos", uid)

    fun observePublicVideos(uid: String): Flow<List<UploadedVideo>> =
        db.collection("videos")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(UploadedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "videos", uid)

    fun observeReportsAdmin(uid: String): Flow<List<Report>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(Report::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "reports", uid)

    fun observeSystemConfig(uid: String): Flow<SystemConfig?> =
        db.collection("systemConfig").document("global")
            .snapshots()
            .map { it.toObject(SystemConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.GET, "systemConfig/global", uid)

    // --- Live Room Streams ---

    fun observeRoom(roomId: String, uid: String): Flow<WatchRoom?> =
        db.collection("rooms").document(roomId)
            .snapshots()
            .map { it.toObject(WatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.GET, "rooms/$roomId", uid)

    fun observeMessages(roomId: String, uid: String): Flow<List<RoomMessage>> =
        db.collection("rooms").document(roomId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .snapshots()
            .map { it.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.LIST, "rooms/$roomId/messages", uid)

    fun observeParticipants(roomId: String, uid: String): Flow<List<RoomParticipant>> =
        db.collection("rooms").document(roomId).collection("participants")
            .snapshots()
            .map { it.toObjects(RoomParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.LIST, "rooms/$roomId/participants", uid)

    fun observeNotes(roomId: String, uid: String): Flow<List<SceneNote>> =
        db.collection("rooms").document(roomId).collection("notes")
            .orderBy("timestampMs", Query.Direction.ASCENDING)
            .snapshots()
            .map { it.toObjects(SceneNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.LIST, "rooms/$roomId/notes", uid)

    fun observePolls(roomId: String, uid: String): Flow<List<RoomPoll>> =
        db.collection("rooms").document(roomId).collection("polls")
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrowFirestore(OperationType.LIST, "rooms/$roomId/polls", uid)

    fun observeQueue(roomId: String, uid: String): Flow<List<QueueItem>> =
        db.collection("rooms").document(roomId).collection("queue")
            .orderBy("orderIndex", Query.Direction.ASCENDING)
            .snapshots()
            .map { it.toObjects(QueueItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore(OperationType.LIST, "rooms/$roomId/queue", uid)

    fun observePublicScheduledEvents(uid: String): Flow<List<ScheduledEvent>> =
        db.collection("scheduledEvents")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(ScheduledEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.scheduledAtMs }
            }
            .logAndRethrowFirestore(OperationType.LIST, "scheduledEvents", uid)

    fun observeMyScheduledEvents(uid: String): Flow<List<ScheduledEvent>> =
        db.collection("scheduledEvents")
            .whereEqualTo("hostUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ScheduledEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.scheduledAtMs }
            }
            .logAndRethrowFirestore(OperationType.LIST, "scheduledEvents", uid)

    // --- Profile & Preferences Mutations ---

    suspend fun updateProfilePreferences(
        displayName: String,
        bio: String,
        themeId: String,
        accentId: String,
        avatarStyle: String,
        autoQuality: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val cleanName = displayName.trim().ifBlank { "İzleyici" }.take(60)
        db.collection("publicProfiles").document(uid).update(
            mapOf(
                "displayName" to cleanName,
                "initials" to buildInitials(cleanName),
                "avatarStyle" to avatarStyle,
                "bio" to bio.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("users").document(uid).update(
            mapOf(
                "themeId" to themeId,
                "accentId" to accentId,
                "avatarStyle" to avatarStyle,
                "autoQuality" to autoQuality,
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Rooms Mutations ---

    suspend fun createRoom(
        title: String,
        description: String,
        videoUrl: String,
        sourceType: String,
        visibility: String,
        hostName: String,
        thumbnailUrl: String = "",
        durationMs: Long = 0L,
        initialPositionMs: Long = 0L,
        qualityLabel: String = "Otomatik",
        pin: String = ""
    ): Result<WatchRoom> = safeWrite(OperationType.CREATE, "rooms") {
        val uid = requireUserId()
        val roomRef = db.collection("rooms").document()
        val code = generateInviteCode()
        val cleanTitle = title.trim().ifBlank { "İzleme Odası" }.take(140)
        val cleanHost = hostName.trim().ifBlank { "Ev Sahibi" }.take(60)
        val safeVisibility = if (visibility in listOf("PUBLIC", "PRIVATE", "INVITE")) visibility else "PUBLIC"
        val safePos = initialPositionMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        val cleanPin = PinSecurity.normalizePin(pin)
        val isPinProtected = cleanPin.length in 4..6
        val pinHash = if (isPinProtected) PinSecurity.hashPin(cleanPin) else ""

        val payload = mapOf(
            "hostUid" to uid,
            "hostName" to cleanHost,
            "controllerUid" to uid,
            "controllerName" to cleanHost,
            "title" to cleanTitle,
            "description" to description.trim().take(400),
            "videoUrl" to videoUrl.trim().take(2000),
            "thumbnailUrl" to thumbnailUrl.trim().take(2000),
            "sourceType" to sourceType.take(40),
            "visibility" to safeVisibility,
            "inviteCode" to code,
            "status" to "ACTIVE",
            "playing" to false,
            "positionMs" to safePos,
            "durationMs" to safeDur,
            "playbackRate" to 1.0,
            "viewerCount" to 1L,
            "qualityLabel" to qualityLabel.take(24),
            "pinProtected" to isPinProtected,
            "pinHash" to pinHash,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        roomRef.set(payload).await()

        db.collection("inviteCodes").document(code).set(
            mapOf(
                "roomId" to roomRef.id,
                "hostUid" to uid,
                "visibility" to safeVisibility,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        runCatching {
            db.collection("publicProfiles").document(uid).update(
                mapOf(
                    "roomsCreated" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        WatchRoom(
            id = roomRef.id,
            hostUid = uid,
            hostName = cleanHost,
            controllerUid = uid,
            controllerName = cleanHost,
            title = cleanTitle,
            description = description.trim().take(400),
            videoUrl = videoUrl.trim().take(2000),
            thumbnailUrl = thumbnailUrl.trim().take(2000),
            sourceType = sourceType.take(40),
            visibility = safeVisibility,
            inviteCode = code,
            status = "ACTIVE",
            playing = false,
            positionMs = safePos,
            durationMs = safeDur,
            playbackRate = 1.0,
            viewerCount = 1L,
            qualityLabel = qualityLabel,
            pinProtected = isPinProtected,
            pinHash = pinHash
        )
    }

    suspend fun findRoomIdByInviteCode(rawCode: String): Result<String> =
        safeWrite(OperationType.GET, "inviteCodes") {
            val normalized = rawCode.trim().uppercase(Locale.US)
                .let { if (it.startsWith("WN-")) it else "WN-$it" }
                .replace(Regex("[^A-Z0-9\\-]"), "")
            require(normalized.length in 4..24) { "Geçersiz oda kodu formatı." }
            val snap = db.collection("inviteCodes").document(normalized).get().await()
            val roomId = snap.getString("roomId")
            require(!roomId.isNullOrBlank()) { "Bu koda ait oda bulunamadı: $normalized" }
            val roomSnap = db.collection("rooms").document(roomId).get().await()
            require(roomSnap.exists() && roomSnap.getString("status") == "ACTIVE") {
                "Bu oda kapatılmış veya artık mevcut değil."
            }
            roomId
        }

    suspend fun joinRoomPresence(roomId: String, profile: PublicProfile): Result<Unit> =
        safeWrite(OperationType.WRITE, "rooms/$roomId/participants") {
            val uid = requireUserId()
            val partRef = db.collection("rooms").document(roomId).collection("participants").document(uid)
            val existed = partRef.get().await().exists()
            partRef.set(
                mapOf(
                    "roomId" to roomId,
                    "userId" to uid,
                    "displayName" to profile.displayName.take(60),
                    "initials" to profile.initials.take(4),
                    "avatarStyle" to profile.avatarStyle.take(32),
                    "voiceConnected" to false,
                    "muted" to true,
                    "speaking" to false,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!existed) {
                db.collection("rooms").document(roomId).update(
                    mapOf(
                        "viewerCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun leaveRoomPresence(roomId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "rooms/$roomId/participants") {
            val uid = requireUserId()
            val partRef = db.collection("rooms").document(roomId).collection("participants").document(uid)
            val snap = partRef.get().await()
            if (snap.exists()) {
                partRef.delete().await()
                val roomSnap = db.collection("rooms").document(roomId).get().await()
                val count = (roomSnap.getLong("viewerCount") ?: 1L).coerceAtLeast(1L)
                if (roomSnap.getString("status") == "ACTIVE") {
                    db.collection("rooms").document(roomId).update(
                        mapOf(
                            "viewerCount" to (count - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }

    suspend fun updateVoiceState(
        roomId: String,
        connected: Boolean,
        muted: Boolean,
        speaking: Boolean
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "rooms/$roomId/participants") {
        val uid = requireUserId()
        db.collection("rooms").document(roomId).collection("participants").document(uid).update(
            mapOf(
                "voiceConnected" to connected,
                "muted" to muted,
                "speaking" to speaking,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateRoomPlayback(
        roomId: String,
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
        playbackRate: Double = 1.0,
        qualityLabel: String = "Otomatik"
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "rooms/$roomId") {
        requireUserId()
        db.collection("rooms").document(roomId).update(
            mapOf(
                "playing" to playing,
                "positionMs" to positionMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "playbackRate" to playbackRate.coerceIn(0.25, 4.0),
                "qualityLabel" to qualityLabel.take(24),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun transferRoomControl(
        roomId: String,
        newControllerUid: String,
        newControllerName: String
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "rooms/$roomId") {
        requireUserId()
        db.collection("rooms").document(roomId).update(
            mapOf(
                "controllerUid" to newControllerUid,
                "controllerName" to newControllerName.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun closeRoom(roomId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "rooms/$roomId") {
            requireUserId()
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "status" to "CLOSED",
                    "playing" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteRoom(roomId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "rooms/$roomId") {
            requireUserId()
            db.collection("rooms").document(roomId).delete().await()
        }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        senderAvatarStyle: String,
        text: String,
        kind: String = "CHAT",
        emoji: String = "",
        replyToId: String = "",
        replyToSender: String = "",
        replyToText: String = "",
        spoiler: Boolean = false,
        voiceClipBase64: String = "",
        voiceDurationMs: Long = 0L
    ): Result<Unit> = safeWrite(OperationType.CREATE, "rooms/$roomId/messages") {
        val uid = requireUserId()
        val msgRef = db.collection("rooms").document(roomId).collection("messages").document()
        val payload = mapOf(
            "roomId" to roomId,
            "senderUid" to uid,
            "senderName" to senderName.take(60),
            "senderAvatarStyle" to senderAvatarStyle.take(32),
            "text" to text.trim().take(600),
            "kind" to kind,
            "emoji" to emoji.take(16),
            "replyToId" to replyToId.take(128),
            "replyToSender" to replyToSender.take(60),
            "replyToText" to replyToText.take(240),
            "pinned" to false,
            "spoiler" to spoiler,
            "voiceClipBase64" to voiceClipBase64.take(80_000),
            "voiceDurationMs" to voiceDurationMs.coerceIn(0L, 15_000L),
            "createdAt" to FieldValue.serverTimestamp()
        )
        msgRef.set(payload).await()
        if (kind == "CHAT" || kind == "VOICE") {
            db.collection("publicProfiles").document(uid).update(
                mapOf(
                    "messagesSent" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun togglePinMessage(roomId: String, msgId: String, pinned: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "rooms/$roomId/messages/$msgId") {
            requireUserId()
            db.collection("rooms").document(roomId).collection("messages").document(msgId).update(
                mapOf("pinned" to pinned)
            ).await()
        }

    suspend fun addQueueItem(
        roomId: String,
        addedByName: String,
        title: String,
        videoUrl: String,
        sourceType: String,
        orderIndex: Long
    ): Result<Unit> = safeWrite(OperationType.CREATE, "rooms/$roomId/queue") {
        val uid = requireUserId()
        val cleanTitle = title.trim().ifBlank { "Sıradaki Video" }.take(160)
        val cleanUrl = videoUrl.trim().take(2000)
        require(cleanUrl.isNotBlank()) { "Video bağlantısı boş olamaz." }
        db.collection("rooms").document(roomId).collection("queue").document().set(
            mapOf(
                "roomId" to roomId,
                "addedByUid" to uid,
                "addedByName" to addedByName.take(60),
                "title" to cleanTitle,
                "videoUrl" to cleanUrl,
                "sourceType" to sourceType.take(40),
                "orderIndex" to orderIndex.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun removeQueueItem(roomId: String, itemId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "rooms/$roomId/queue/$itemId") {
            requireUserId()
            db.collection("rooms").document(roomId).collection("queue").document(itemId).delete().await()
        }

    suspend fun switchRoomMedia(
        roomId: String,
        title: String,
        videoUrl: String,
        sourceType: String
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "rooms/$roomId") {
        requireUserId()
        db.collection("rooms").document(roomId).update(
            mapOf(
                "title" to title.trim().ifBlank { "İzleme Odası" }.take(140),
                "videoUrl" to videoUrl.trim().take(2000),
                "sourceType" to sourceType.take(40),
                "positionMs" to 0L,
                "durationMs" to 0L,
                "playing" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createScheduledEvent(
        hostName: String,
        title: String,
        description: String,
        videoUrl: String,
        sourceType: String,
        scheduledAtMs: Long,
        visibility: String
    ): Result<ScheduledEvent> = safeWrite(OperationType.CREATE, "scheduledEvents") {
        val uid = requireUserId()
        val ref = db.collection("scheduledEvents").document()
        val code = generateInviteCode()
        val cleanTitle = title.trim().ifBlank { "Film Gecesi" }.take(140)
        val safeVis = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"
        val cleanHost = hostName.trim().ifBlank { "Ev Sahibi" }.take(60)
        val cleanUrl = videoUrl.trim().take(2000)
        ref.set(
            mapOf(
                "hostUid" to uid,
                "hostName" to cleanHost,
                "title" to cleanTitle,
                "description" to description.trim().take(400),
                "videoUrl" to cleanUrl,
                "sourceType" to sourceType.take(40),
                "scheduledAtMs" to scheduledAtMs.coerceAtLeast(System.currentTimeMillis() + 60_000L),
                "visibility" to safeVis,
                "inviteCode" to code,
                "rsvpUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ScheduledEvent(
            id = ref.id,
            hostUid = uid,
            hostName = cleanHost,
            title = cleanTitle,
            description = description.trim().take(400),
            videoUrl = cleanUrl,
            sourceType = sourceType.take(40),
            scheduledAtMs = scheduledAtMs.coerceAtLeast(System.currentTimeMillis() + 60_000L),
            visibility = safeVis,
            inviteCode = code,
            rsvpUids = listOf(uid)
        )
    }

    suspend fun toggleEventRsvp(event: ScheduledEvent): Result<Boolean> =
        safeWrite(OperationType.UPDATE, "scheduledEvents/${event.id}") {
            val uid = requireUserId()
            val joined = uid !in event.rsvpUids
            val nextList = if (joined) {
                (event.rsvpUids + uid).distinct().take(500)
            } else {
                event.rsvpUids.filterNot { it == uid }
            }
            db.collection("scheduledEvents").document(event.id).update(
                mapOf(
                    "rsvpUids" to nextList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            joined
        }

    suspend fun deleteScheduledEvent(eventId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "scheduledEvents/$eventId") {
            requireUserId()
            db.collection("scheduledEvents").document(eventId).delete().await()
        }

    suspend fun addSceneNote(
        roomId: String,
        authorName: String,
        timestampMs: Long,
        text: String
    ): Result<Unit> = safeWrite(OperationType.CREATE, "rooms/$roomId/notes") {
        val uid = requireUserId()
        val noteText = text.trim().take(280)
        require(noteText.isNotBlank()) { "Not boş olamaz." }
        db.collection("rooms").document(roomId).collection("notes").document().set(
            mapOf(
                "roomId" to roomId,
                "authorUid" to uid,
                "authorName" to authorName.take(60),
                "timestampMs" to timestampMs.coerceAtLeast(0L),
                "text" to noteText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("publicProfiles").document(uid).update(
            mapOf(
                "sceneNotes" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createPoll(
        roomId: String,
        question: String,
        options: List<String>
    ): Result<Unit> = safeWrite(OperationType.CREATE, "rooms/$roomId/polls") {
        val uid = requireUserId()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotBlank() }.take(6)
        require(question.trim().isNotBlank() && cleanOpts.size >= 2) {
            "Soru ve en az 2 seçenek gereklidir."
        }
        db.collection("rooms").document(roomId).collection("polls").document().set(
            mapOf(
                "roomId" to roomId,
                "creatorUid" to uid,
                "question" to question.trim().take(200),
                "options" to cleanOpts,
                "counts" to cleanOpts.map { 0L },
                "voterUids" to emptyList<String>(),
                "closed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun votePoll(roomId: String, poll: RoomPoll, optionIndex: Int): Result<Unit> =
        safeWrite(OperationType.UPDATE, "rooms/$roomId/polls/${poll.id}") {
            val uid = requireUserId()
            if (poll.closed || uid in poll.voterUids || optionIndex !in poll.counts.indices) return@safeWrite
            val newCounts = poll.counts.toMutableList().also { it[optionIndex] = it[optionIndex] + 1L }
            val newVoters = (poll.voterUids + uid).distinct().take(200)
            db.collection("rooms").document(roomId).collection("polls").document(poll.id).update(
                mapOf(
                    "counts" to newCounts,
                    "voterUids" to newVoters,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("publicProfiles").document(uid).update(
                mapOf(
                    "pollVotes" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Videos / History / Favorites / Lists / Social ---

    suspend fun saveUploadedVideo(
        ownerName: String,
        title: String,
        sourceUrl: String,
        sourceType: String,
        mimeType: String,
        fileSizeBytes: Long,
        chunkCount: Long,
        uploadedChunks: Long,
        uploadStatus: String,
        visibility: String
    ): Result<String> = safeWrite(OperationType.CREATE, "videos") {
        val uid = requireUserId()
        val ref = db.collection("videos").document()
        ref.set(
            mapOf(
                "ownerUid" to uid,
                "ownerName" to ownerName.take(60),
                "title" to title.trim().ifBlank { "Yüklenen Video" }.take(160),
                "sourceUrl" to sourceUrl.trim().take(2000),
                "thumbnailUrl" to "",
                "sourceType" to sourceType.take(40),
                "mimeType" to mimeType.take(80),
                "fileSizeBytes" to fileSizeBytes.coerceIn(0L, 2_147_483_648L),
                "chunkCount" to chunkCount.coerceIn(1L, 2048L),
                "uploadedChunks" to uploadedChunks.coerceIn(0L, chunkCount.coerceAtLeast(1L)),
                "uploadStatus" to uploadStatus,
                "visibility" to if (visibility == "PUBLIC") "PUBLIC" else "PRIVATE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun updateVideoProgress(videoId: String, uploadedChunks: Long, status: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "uploadedChunks" to uploadedChunks,
                    "uploadStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteVideo(videoId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
        }

    suspend fun saveWatchHistory(
        title: String,
        sourceUrl: String,
        sourceType: String,
        positionMs: Long,
        durationMs: Long,
        rating: Long = 0L,
        thumbnailUrl: String = ""
    ): Result<Unit> = safeWrite(OperationType.WRITE, "users/history") {
        val uid = requireUserId()
        val id = safeDocId(title.lowercase(Locale.US) + "_" + sourceUrl.hashCode().toString())
        val ref = db.collection("users").document(uid).collection("history").document(id)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "title" to title.take(160),
                    "sourceUrl" to sourceUrl.take(2000),
                    "thumbnailUrl" to thumbnailUrl.take(2000),
                    "sourceType" to sourceType.take(40),
                    "positionMs" to positionMs.coerceAtLeast(0L),
                    "durationMs" to durationMs.coerceAtLeast(0L),
                    "rating" to rating.coerceIn(0L, 5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(160),
                    "sourceUrl" to sourceUrl.take(2000),
                    "thumbnailUrl" to thumbnailUrl.take(2000),
                    "sourceType" to sourceType.take(40),
                    "positionMs" to positionMs.coerceAtLeast(0L),
                    "durationMs" to durationMs.coerceAtLeast(0L),
                    "rating" to rating.coerceIn(0L, 5L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun addWatchMinutes(minutes: Long): Result<Unit> =
        safeWrite(OperationType.UPDATE, "publicProfiles") {
            val uid = requireUserId()
            if (minutes <= 0L) return@safeWrite
            db.collection("publicProfiles").document(uid).update(
                mapOf(
                    "watchMinutes" to FieldValue.increment(minutes),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteHistoryItem(itemId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/history/$itemId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("history").document(itemId).delete().await()
        }

    suspend fun saveFavorite(
        title: String,
        sourceUrl: String,
        sourceType: String,
        rating: Long,
        thumbnailUrl: String = ""
    ): Result<Unit> = safeWrite(OperationType.WRITE, "users/favorites") {
        val uid = requireUserId()
        val id = safeDocId(title.lowercase(Locale.US) + "_" + sourceUrl.hashCode().toString())
        val ref = db.collection("users").document(uid).collection("favorites").document(id)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "rating" to rating.coerceIn(0L, 5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(160),
                    "sourceUrl" to sourceUrl.take(2000),
                    "thumbnailUrl" to thumbnailUrl.take(2000),
                    "sourceType" to sourceType.take(40),
                    "rating" to rating.coerceIn(0L, 5L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteFavorite(itemId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/favorites/$itemId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("favorites").document(itemId).delete().await()
        }

    suspend fun createWatchList(name: String, description: String): Result<Unit> =
        safeWrite(OperationType.CREATE, "users/lists") {
            val uid = requireUserId()
            require(name.trim().isNotBlank()) { "Liste adı boş olamaz." }
            db.collection("users").document(uid).collection("lists").document().set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(80),
                    "description" to description.trim().take(240),
                    "itemTitles" to emptyList<String>(),
                    "itemUrls" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun addItemToList(list: WatchList, title: String, url: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/lists/${list.id}") {
            val uid = requireUserId()
            if (list.itemTitles.size >= 50) throw IllegalStateException("Liste en fazla 50 öğe alabilir.")
            db.collection("users").document(uid).collection("lists").document(list.id).update(
                mapOf(
                    "itemTitles" to (list.itemTitles + title.trim().take(120)),
                    "itemUrls" to (list.itemUrls + url.trim().take(500)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteWatchList(listId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/lists/$listId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("lists").document(listId).delete().await()
        }

    suspend fun setSocialRelation(target: PublicProfile, relation: String): Result<Unit> =
        safeWrite(OperationType.WRITE, "users/social/${target.userId}") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("social").document(target.userId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to target.displayName.take(60),
                        "initials" to target.initials.take(4),
                        "avatarStyle" to target.avatarStyle.take(32),
                        "relation" to relation,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "targetUid" to target.userId,
                        "displayName" to target.displayName.take(60),
                        "initials" to target.initials.take(4),
                        "avatarStyle" to target.avatarStyle.take(32),
                        "relation" to relation,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun removeSocialRelation(targetUid: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/social/$targetUid") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("social").document(targetUid).delete().await()
        }

    suspend fun sendRoomInviteNotification(
        recipientUid: String,
        fromName: String,
        room: WatchRoom
    ): Result<Unit> = safeWrite(OperationType.CREATE, "users/$recipientUid/notifications") {
        val uid = requireUserId()
        db.collection("users").document(recipientUid).collection("notifications").document().set(
            mapOf(
                "recipientUid" to recipientUid,
                "fromUid" to uid,
                "fromName" to fromName.take(60),
                "title" to "Oda Daveti: ${room.title}".take(120),
                "body" to "$fromName seni ${room.inviteCode} kodlu izleme odasına davet etti.".take(400),
                "roomId" to room.id,
                "roomCode" to room.inviteCode,
                "seen" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markNotificationSeen(notifId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/notifications/$notifId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notifications").document(notifId).update(
                mapOf("seen" to true)
            ).await()
        }

    // --- Reports & Admin Actions ---

    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String
    ): Result<Unit> = safeWrite(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        require(reason.trim().length >= 3) { "Lütfen en az 3 karakterlik bir gerekçe yazın." }
        db.collection("reports").document().set(
            mapOf(
                "reporterUid" to uid,
                "reporterName" to reporterName.take(60),
                "targetType" to targetType,
                "targetId" to targetId.take(128),
                "targetTitle" to targetTitle.take(160),
                "reason" to reason.trim().take(500),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "reports/$reportId") {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminUpdateUser(targetUid: String, role: String, banned: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "publicProfiles/$targetUid") {
            requireUserId()
            db.collection("publicProfiles").document(targetUid).update(
                mapOf(
                    "role" to role,
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveSystemConfig(config: SystemConfig): Result<Unit> =
        safeWrite(OperationType.WRITE, "systemConfig/global") {
            requireUserId()
            db.collection("systemConfig").document("global").set(
                mapOf(
                    "allowGuestView" to config.allowGuestView,
                    "drmEnforcement" to config.drmEnforcement,
                    "uploadsEnabled" to config.uploadsEnabled,
                    "registrationsEnabled" to config.registrationsEnabled,
                    "maxUploadMb" to config.maxUploadMb.coerceIn(10L, 4096L),
                    "maintenanceMessage" to config.maintenanceMessage.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
}
