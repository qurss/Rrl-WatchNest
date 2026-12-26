package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.LocalWatchNestLowSpec
import com.example.data.MediaUrlValidator
import com.example.data.PublicProfile
import com.example.data.QueueItem
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.RoomPoll
import com.example.data.SceneNote
import com.example.data.SubtitleCue
import com.example.data.SubtitleParser
import com.example.data.SubtitleStyleConfig
import com.example.data.VoiceClipHelper
import com.example.data.WatchNestRepository
import com.example.data.WatchRoom
import com.example.data.findActivity
import com.example.data.formatDuration
import com.example.ui.components.EnhancedChatTab
import com.example.ui.components.GestureFeedbackPill
import com.example.ui.components.GradientAvatar
import com.example.ui.components.OfficialEmbedPlayer
import com.example.ui.components.QueueTab
import com.example.ui.components.ReportDialog
import com.example.ui.components.RoomPinDialog
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SubtitleOverlay
import com.example.ui.components.SubtitleSettingsSection
import com.example.ui.components.WatchNestCard
import com.example.ui.components.rememberEmbedPlayerController
import com.example.ui.components.watchNestTextFieldColors
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

private fun <T> Flow<T>.safeRoomFlow(
    tag: String,
    fallback: T,
    onError: (String) -> Unit
): Flow<T> = catch { error ->
    val fsError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (fsError == null && error is CancellationException) throw error
    val root = fsError ?: error
    Log.w("WatchRoomScreen", "Listener error [$tag]", root)
    onError(root.localizedMessage ?: "Bağlantı hatası oluştu.")
    emit(fallback)
}

private data class QualityOption(val label: String, val maxWidth: Int, val maxHeight: Int)

private val qualityOptions = listOf(
    QualityOption("Otomatik", Int.MAX_VALUE, Int.MAX_VALUE),
    QualityOption("4K", 3840, 2160),
    QualityOption("1440p", 2560, 1440),
    QualityOption("1080p", 1920, 1080),
    QualityOption("720p", 1280, 720),
    QualityOption("480p", 854, 480),
    QualityOption("360p", 640, 360),
    QualityOption("240p", 426, 240),
    QualityOption("144p", 256, 144)
)

@OptIn(UnstableApi::class)
@Composable
fun WatchRoomScreen(
    roomId: String,
    currentUser: PublicProfile,
    autoQualityDefault: Boolean,
    isModeratorOrAdmin: Boolean,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onToggleLowSpec: () -> Unit,
    repository: WatchNestRepository,
    onBack: () -> Unit,
    onLeaveRoom: (
        roomId: String,
        title: String?,
        videoUrl: String?,
        sourceType: String?,
        positionMs: Long,
        durationMs: Long
    ) -> Unit,
    onShowMessage: (String) -> Unit,
    onSaveFavorite: (title: String, url: String, type: String, rating: Long) -> Unit,
    onBlockUser: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    val lowSpec = LocalWatchNestLowSpec.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uid = currentUser.userId

    var isFullscreen by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showFullscreenControls by remember { mutableStateOf(true) }

    BackHandler {
        when {
            isLocked -> onShowMessage("Ekran kilitli — çıkmak için önce kilidi açın.")
            isFullscreen -> isFullscreen = false
            else -> onBack()
        }
    }

    var syncError by remember { mutableStateOf<String?>(null) }

    val room by remember(roomId, uid) {
        repository.observeRoom(roomId, uid).safeRoomFlow("room", null) { syncError = it }
    }.collectAsStateWithLifecycle(initialValue = null)
    val latestRoom by rememberUpdatedState(room)
    val latestOnLeaveRoom by rememberUpdatedState(onLeaveRoom)

    val messages by remember(roomId, uid) {
        repository.observeMessages(roomId, uid).safeRoomFlow("messages", emptyList()) { syncError = it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val queueItems by remember(roomId, uid) {
        repository.observeQueue(roomId, uid).safeRoomFlow("queue", emptyList()) { syncError = it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val participants by remember(roomId, uid) {
        repository.observeParticipants(roomId, uid).safeRoomFlow("participants", emptyList()) { syncError = it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val notes by remember(roomId, uid) {
        repository.observeNotes(roomId, uid).safeRoomFlow("notes", emptyList()) { syncError = it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val polls by remember(roomId, uid) {
        repository.observePolls(roomId, uid).safeRoomFlow("polls", emptyList()) { syncError = it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val latestQueueItems by rememberUpdatedState(queueItems)

    // Real connectivity tracking for auto-reconnect banner
    var isConnected by remember { mutableStateOf(checkInternet(context)) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { isConnected = true }
            override fun onLost(network: Network) { isConnected = false }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }

    // Room presence join (clean leave is triggered alongside ExoPlayer dispose via ViewModel NonCancellable scope)
    DisposableEffect(roomId, uid) {
        scope.launch { repository.joinRoomPresence(roomId, currentUser) }
        onDispose { }
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var selectedQuality by remember(lowSpec, autoQualityDefault) {
        mutableStateOf(
            when {
                lowSpec -> qualityOptions[4] // 720p default in low-spec mode
                autoQualityDefault -> qualityOptions.first()
                else -> qualityOptions[3] // 1080p
            }
        )
    }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var pinVerified by remember(roomId) { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlayingLocal by remember { mutableStateOf(false) }
    var playbackRate by remember { mutableFloatStateOf(1.0f) }
    var floatingEmoji by remember { mutableStateOf<String?>(null) }
    var gestureFeedback by remember { mutableStateOf<String?>(null) }
    var gestureFeedbackToken by remember { mutableIntStateOf(0) }
    var lastLoadedUrl by remember { mutableStateOf("") }
    var availableTracks by remember { mutableStateOf<Tracks>(Tracks.EMPTY) }
    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    var sleepRemainingSec by remember { mutableLongStateOf(0L) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // External subtitles (.srt / .vtt) state
    var externalCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var externalSubFileName by remember { mutableStateOf("") }
    var subtitleStyle by remember { mutableStateOf(SubtitleStyleConfig()) }
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val fileName = runCatching {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                }.getOrNull() ?: "altyazi"
                SubtitleParser.loadFromUri(context, uri)
                    .onSuccess { cues ->
                        if (cues.isEmpty()) {
                            onShowMessage("Dosyada geçerli altyazı satırı bulunamadı (.srt veya .vtt).")
                        } else {
                            externalCues = cues
                            externalSubFileName = fileName
                            onShowMessage("$fileName yüklendi (${cues.size} satır).")
                        }
                    }
                    .onFailure {
                        onShowMessage(it.localizedMessage ?: "Altyazı dosyası okunamadı.")
                    }
            }
        }
    }

    // Gesture feedback auto-hide
    LaunchedEffect(gestureFeedbackToken) {
        if (gestureFeedback != null) {
            delay(950L)
            gestureFeedback = null
        }
    }

    // Auto-landscape & immersive system bars in fullscreen
    DisposableEffect(isFullscreen, isInPipMode) {
        val activity = context.findActivity()
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            if (isFullscreen && !isInPipMode) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                showFullscreenControls = true
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val act = context.findActivity()
            if (act != null && !isInPipMode) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Push-to-talk short voice clip helper
    val voiceClipHelper = remember(context) { VoiceClipHelper(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var playingVoiceMsgId by remember { mutableStateOf<String?>(null) }
    var pendingVoiceClipRecord by remember { mutableStateOf(false) }

    DisposableEffect(voiceClipHelper) {
        onDispose { voiceClipHelper.releaseAll() }
    }

    fun finishAndSendVoiceClip() {
        if (!isRecordingVoice) return
        isRecordingVoice = false
        voiceClipHelper.stopRecording()
            .onSuccess { clip ->
                scope.launch {
                    repository.sendRoomMessage(
                        roomId = roomId,
                        senderName = currentUser.displayName,
                        senderAvatarStyle = currentUser.avatarStyle,
                        text = "Sesli mesaj",
                        kind = "VOICE",
                        voiceClipBase64 = clip.base64,
                        voiceDurationMs = clip.durationMs
                    ).onFailure {
                        onShowMessage(it.localizedMessage ?: "Sesli mesaj gönderilemedi.")
                    }
                }
            }
            .onFailure {
                onShowMessage(it.localizedMessage ?: "Ses kaydı başarısız oldu.")
            }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            delay(VoiceClipHelper.MAX_DURATION_MS.toLong() + 150L)
            if (isRecordingVoice) finishAndSendVoiceClip()
        }
    }

    // Voice chat state with real RECORD_AUDIO permission & mic level sampling
    var voiceConnected by remember { mutableStateOf(false) }
    var micMuted by remember { mutableStateOf(true) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingVoiceClipRecord) {
            pendingVoiceClipRecord = false
            if (granted) {
                voiceClipHelper.startRecording()
                    .onSuccess { isRecordingVoice = true }
                    .onFailure { onShowMessage(it.localizedMessage ?: "Kayıt başlatılamadı.") }
            } else {
                onShowMessage("Sesli mesaj göndermek için mikrofon izni gerekli.")
            }
        } else if (granted) {
            voiceConnected = true
            micMuted = false
            scope.launch { repository.updateVoiceState(roomId, connected = true, muted = false, speaking = false) }
            onShowMessage("Sesli sohbet mikrofonu aktif edildi.")
        } else {
            onShowMessage("Mikrofon izni verilmedi; yalnızca dinleyici modunda kalabilirsiniz.")
        }
    }

    // Real mic level monitor while connected & unmuted
    @SuppressLint("MissingPermission")
    LaunchedEffect(voiceConnected, micMuted) {
        if (!voiceConnected || micMuted) {
            micLevel = 0f
            return@LaunchedEffect
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val bufSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSize
                )
            }.getOrNull() ?: return@withContext
            val buffer = ShortArray(bufSize / 2)
            var lastSpeaking = false
            try {
                recorder.startRecording()
                while (isActive && voiceConnected && !micMuted) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) {
                            sum += buffer[i].toDouble() * buffer[i].toDouble()
                        }
                        val rms = sqrt(sum / read).toFloat()
                        val normalized = (rms / 8000f).coerceIn(0f, 1f)
                        micLevel = normalized
                        val speakingNow = normalized > 0.14f
                        if (speakingNow != lastSpeaking) {
                            lastSpeaking = speakingNow
                            repository.updateVoiceState(roomId, true, false, speakingNow)
                        }
                    }
                    delay(120L)
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
    }

    // ExoPlayer lifecycle (used for direct MP4/WebM/HLS/local videos)
    val trackSelector = remember(context) {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowVideoNonSeamlessAdaptiveness(true)
                    .setAllowInvalidateSelectionsOnRendererCapabilitiesChange(true)
            )
        }
    }
    val initialLowSpec = remember { lowSpec }
    val exoPlayer = remember(context, trackSelector) {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (initialLowSpec) 10_000 else 15_000,
                if (initialLowSpec) 20_000 else 50_000,
                if (initialLowSpec) 1_500 else 2_500,
                if (initialLowSpec) 3_000 else 5_000
            )
            .build()
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()
            .apply {
                setAudioAttributes(audioAttributes, true)
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                playWhenReady = false
            }
    }
    val embedController = rememberEmbedPlayerController()
    val currentRoom = room
    val isHost = currentRoom?.hostUid == uid
    val isController = currentRoom?.controllerUid == uid || isHost
    val embedSpec = remember(currentRoom?.videoUrl) {
        currentRoom?.videoUrl?.let { MediaUrlValidator.resolveEmbedSpec(it) }
    }
    val isEmbedMode = embedSpec != null
    val latestIsEmbed by rememberUpdatedState(isEmbedMode)
    val latestIsController by rememberUpdatedState(isController)
    val latestCurrentPos by rememberUpdatedState(currentPosMs)
    val latestDuration by rememberUpdatedState(durationMs)
    val latestIsPip by rememberUpdatedState(isInPipMode)
    val latestIsFullscreen by rememberUpdatedState(isFullscreen)

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlayingLocal = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoWidth = videoSize.width
                videoHeight = videoSize.height
            }

            override fun onTracksChanged(tracks: Tracks) {
                availableTracks = tracks
                val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
                val hasVideoTrack = videoGroups.isNotEmpty()
                val hasSupportedVideo = videoGroups.any { it.isSupported }
                if (hasVideoTrack && !hasSupportedVideo) {
                    playerError = "Bu videonun görüntü kodeği cihazınızda desteklenmiyor (yalnızca ses oynatılabiliyor). MP4 (H.264/AAC) formatında deneyin veya harici oynatıcıda açın."
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !latestIsEmbed && latestIsController) {
                    val queue = latestQueueItems
                    if (queue.isNotEmpty()) {
                        val currentUrl = latestRoom?.videoUrl.orEmpty()
                        val idx = queue.indexOfFirst { it.videoUrl == currentUrl }
                        val nextItem = when {
                            idx in 0 until queue.lastIndex -> queue[idx + 1]
                            idx == -1 -> queue.first()
                            else -> null
                        }
                        if (nextItem != null) {
                            scope.launch {
                                repository.switchRoomMedia(
                                    roomId = roomId,
                                    title = nextItem.title,
                                    videoUrl = nextItem.videoUrl,
                                    sourceType = nextItem.sourceType
                                ).onSuccess {
                                    onShowMessage("Sıradaki video başladı: ${nextItem.title}")
                                }
                            }
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = "Oynatma hatası: ${error.localizedMessage ?: error.errorCodeName}"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val r = latestRoom
            val lastPos = if (latestIsEmbed) {
                latestCurrentPos.coerceAtLeast(0L)
            } else {
                exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            val rawDur = if (latestIsEmbed) {
                latestDuration
            } else {
                exoPlayer.duration
            }
            val lastDur = if (rawDur == C.TIME_UNSET || rawDur < 0L) latestDuration.coerceAtLeast(0L) else rawDur
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            latestOnLeaveRoom(
                roomId,
                r?.title,
                r?.videoUrl,
                r?.sourceType,
                lastPos,
                lastDur
            )
        }
    }

    // Pause/resume ExoPlayer cleanly across activity lifecycle transitions (skip pause in PiP)
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val activity = context.findActivity()
                    val inPipNow = latestIsPip ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity?.isInPictureInPictureMode == true)
                    if (!latestIsEmbed && !inPipNow) exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!latestIsEmbed && latestRoom?.playing == true && playerError == null) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Apply media URL & quality parameters

    LaunchedEffect(currentRoom?.videoUrl, embedSpec) {
        val url = currentRoom?.videoUrl ?: return@LaunchedEffect
        if (url.isNotBlank() && url != lastLoadedUrl) {
            lastLoadedUrl = url
            playerError = null
            videoWidth = 0
            videoHeight = 0
            availableTracks = Tracks.EMPTY
            if (embedSpec != null) {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                currentPosMs = currentRoom.positionMs.coerceAtLeast(0L)
                durationMs = currentRoom.durationMs.coerceAtLeast(0L)
            } else {
                val startPos = currentRoom.positionMs.coerceAtLeast(0L)
                exoPlayer.setMediaItem(MediaItem.fromUri(url), startPos)
                exoPlayer.prepare()
                if (currentRoom.playing) exoPlayer.play()
            }
        }
    }

    // Portrait-safe video quality constraint: Otomatik clears constraints; fixed caps allow both landscape and portrait tracks
    LaunchedEffect(selectedQuality, trackSelector) {
        val builder = trackSelector.buildUponParameters()
        if (selectedQuality.label == "Otomatik") {
            builder.clearVideoSizeConstraints()
        } else {
            val maxDim = maxOf(selectedQuality.maxWidth, selectedQuality.maxHeight)
            builder.setMaxVideoSize(maxDim, maxDim)
        }
        trackSelector.setParameters(builder)
    }

    // Watchdog: surface an actionable message if audio plays while video frame stays 0x0
    LaunchedEffect(isEmbedMode, isPlayingLocal, videoWidth, playerError, availableTracks, lastLoadedUrl) {
        if (!isEmbedMode && isPlayingLocal && playerError == null && videoWidth == 0) {
            val hasVideoGroup = availableTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }
            if (hasVideoGroup) {
                delay(3500L)
                if (!isEmbedMode && isPlayingLocal && videoWidth == 0 && playerError == null) {
                    playerError = "Ses oynatılıyor ancak görüntü oluşturulamadı. Kodek uyumsuzluğu olabilir; tekrar deneyin veya harici oynatıcıda açın."
                }
            }
        }
    }

    // Auto-retry playback when connectivity is restored after a player error
    LaunchedEffect(isConnected, isEmbedMode) {
        if (isConnected) {
            syncError = null
            if (!isEmbedMode && playerError != null && lastLoadedUrl.isNotBlank()) {
                playerError = null
                videoWidth = 0
                videoHeight = 0
                exoPlayer.setMediaItem(MediaItem.fromUri(lastLoadedUrl), currentPosMs.coerceAtLeast(0L))
                exoPlayer.prepare()
                if (latestRoom?.playing == true) exoPlayer.play()
            }
        }
    }

    // Real-time room sync from Firestore -> non-controller player
    LaunchedEffect(currentRoom?.playing, currentRoom?.positionMs, currentRoom?.playbackRate, isController, embedSpec) {
        val r = currentRoom ?: return@LaunchedEffect
        if (!isController) {
            if (embedSpec != null) {
                if (embedSpec.supportsJsSync) {
                    if (abs(currentPosMs - r.positionMs) > 2500L) {
                        embedController.seekTo(r.positionMs)
                        currentPosMs = r.positionMs
                    }
                    embedController.setPlaybackRate(r.playbackRate.toFloat())
                    if (r.playing && !isPlayingLocal) embedController.play()
                    if (!r.playing && isPlayingLocal) embedController.pause()
                }
            } else {
                if (abs(exoPlayer.currentPosition - r.positionMs) > 2500L) {
                    exoPlayer.seekTo(r.positionMs)
                }
                if (exoPlayer.playbackParameters.speed != r.playbackRate.toFloat()) {
                    exoPlayer.setPlaybackSpeed(r.playbackRate.toFloat())
                }
                if (r.playing && !exoPlayer.isPlaying) exoPlayer.play()
                if (!r.playing && exoPlayer.isPlaying) exoPlayer.pause()
            }
        }
    }

    // Poll ExoPlayer position for UI slider + periodic history/watchMinutes persistence
    LaunchedEffect(exoPlayer, currentRoom?.id, isEmbedMode, lowSpec) {
        var tickCount = 0
        val intervalMs = if (lowSpec) 1000L else 500L
        val minuteTicks = if (lowSpec) 60 else 120
        while (isActive) {
            if (!isEmbedMode) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L && d != C.TIME_UNSET) durationMs = d
            }
            tickCount++
            val playingNow = if (isEmbedMode) isPlayingLocal else exoPlayer.isPlaying
            if (tickCount % minuteTicks == 0 && playingNow) {
                repository.addWatchMinutes(1L)
                currentRoom?.let { r ->
                    repository.saveWatchHistory(
                        title = r.title,
                        sourceUrl = r.videoUrl,
                        sourceType = r.sourceType,
                        positionMs = currentPosMs,
                        durationMs = durationMs
                    )
                }
            }
            delay(intervalMs)
        }
    }

    // Sleep timer countdown -> auto-pause when reaching 0
    LaunchedEffect(sleepRemainingSec > 0L) {
        while (isActive && sleepRemainingSec > 0L) {
            delay(1000L)
            sleepRemainingSec = (sleepRemainingSec - 1L).coerceAtLeast(0L)
            if (sleepRemainingSec == 0L) {
                if (isEmbedMode) {
                    embedController.pause()
                    isPlayingLocal = false
                } else {
                    exoPlayer.pause()
                }
                if (isController) {
                    currentRoom?.let { r ->
                        repository.updateRoomPlayback(
                            roomId = r.id,
                            playing = false,
                            positionMs = currentPosMs.coerceAtLeast(0L),
                            durationMs = durationMs.coerceAtLeast(r.durationMs),
                            playbackRate = playbackRate.toDouble(),
                            qualityLabel = selectedQuality.label
                        )
                    }
                }
                onShowMessage("Uyku zamanlayıcısı doldu — oynatma duraklatıldı.")
            }
        }
    }

    // Show floating emoji when latest message is a REACTION
    val latestReaction = messages.lastOrNull { it.kind == "REACTION" }
    LaunchedEffect(latestReaction?.id) {
        if (latestReaction != null && latestReaction.emoji.isNotBlank()) {
            floatingEmoji = latestReaction.emoji
            delay(1800L)
            floatingEmoji = null
        }
    }

    fun pushPlaybackSync(playing: Boolean, position: Long, rate: Float = playbackRate) {
        val r = currentRoom ?: return
        if (!isController) return
        scope.launch {
            repository.updateRoomPlayback(
                roomId = r.id,
                playing = playing,
                positionMs = position.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(r.durationMs),
                playbackRate = rate.toDouble(),
                qualityLabel = selectedQuality.label
            )
        }
    }

    val activeSubtitleCue = remember(externalCues, currentPosMs) {
        if (externalCues.isEmpty()) null else SubtitleParser.findActiveCue(externalCues, currentPosMs)
    }
    val needsPinGate = currentRoom?.pinProtected == true && !isHost && !pinVerified
    val showUiChrome = !isInPipMode && !isFullscreen && !isLocked
    val showBottomControls = !isInPipMode && !isLocked && (!isFullscreen || showFullscreenControls)

    fun flashGestureFeedback(text: String) {
        gestureFeedback = text
        gestureFeedbackToken++
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isInPipMode || isFullscreen) Color.Black else colors.background)
    ) {
        // Offline / Reconnecting Banner
        if (!isInPipMode && !isLocked) {
            AnimatedVisibility(visible = !isConnected || syncError != null || currentRoom?.status == "CLOSED") {
                val bannerColor = if (currentRoom?.status == "CLOSED") colors.danger else colors.warning
                val bannerText = when {
                    currentRoom?.status == "CLOSED" -> "Bu izleme odası kapatıldı."
                    !isConnected -> "Bağlantı koptu — yeniden bağlanınca senkronizasyon devam edecek."
                    else -> "Senkronizasyon uyarısı: ${syncError.orEmpty()}"
                }
                Surface(color = bannerColor.copy(alpha = 0.2f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = bannerColor, modifier = Modifier.size(16.dp))
                        Text(
                            bannerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerColor
                        )
                    }
                }
            }
        }

        // Top Bar
        if (showUiChrome) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("room_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = colors.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (currentRoom?.pinProtected == true) {
                            Icon(Icons.Filled.Lock, contentDescription = "PIN korumalı", tint = colors.accent, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = currentRoom?.title ?: "Oda yükleniyor...",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${currentRoom?.inviteCode.orEmpty()} • ${participants.size.coerceAtLeast(1)} izleyici • ${currentRoom?.controllerName.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleLowSpec,
                    modifier = Modifier.testTag("room_low_spec_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = if (lowSpec) "Düşük sistem modu açık (kapatmak için dokun)" else "Düşük sistem modunu aç",
                        tint = if (lowSpec) colors.warning else colors.textMuted
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isEmbedMode) {
                    IconButton(
                        onClick = onEnterPip,
                        modifier = Modifier.testTag("room_pip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureInPictureAlt,
                            contentDescription = "Resim içinde resim",
                            tint = colors.textPrimary
                        )
                    }
                }
                IconButton(onClick = {
                    currentRoom?.let { r ->
                        onSaveFavorite(r.title, r.videoUrl, r.sourceType, 5L)
                    }
                }) {
                    Icon(Icons.Filled.FavoriteBorder, contentDescription = "Favorilere ekle", tint = colors.accent)
                }
                IconButton(onClick = {
                    val code = currentRoom?.inviteCode ?: return@IconButton
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "WatchNest'te benimle izle! Oda kodu: $code\nBağlantı: watchnest://room/$code"
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Odayı Paylaş"))
                }) {
                    Icon(Icons.Filled.Share, contentDescription = "Paylaş", tint = colors.textPrimary)
                }
                IconButton(onClick = { showReportDialog = true }) {
                    Icon(Icons.Filled.Flag, contentDescription = "Şikâyet Et", tint = colors.danger)
                }
            }
        }

        // Video Player Container with touch gestures (double-tap ±10s, left brightness, right volume)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isInPipMode || isFullscreen || isLocked) {
                        Modifier.weight(1f)
                    } else {
                        Modifier.aspectRatio(16f / 9f)
                    }
                )
                .background(Color.Black)
                .pointerInput(isEmbedMode, isLocked, isInPipMode, isController) {
                    if (!isEmbedMode && !isLocked && !isInPipMode) {
                        detectTapGestures(
                            onTap = {
                                if (latestIsFullscreen) {
                                    showFullscreenControls = !showFullscreenControls
                                }
                            },
                            onDoubleTap = { offset ->
                                if (!isController) {
                                    onShowMessage("Kontrol ${latestRoom?.controllerName.orEmpty()} adlı kullanıcıda.")
                                    return@detectTapGestures
                                }
                                val isLeft = offset.x < size.width / 2f
                                val delta = if (isLeft) -10_000L else 10_000L
                                val maxDur = if (latestDuration > 0L) latestDuration else Long.MAX_VALUE
                                val next = (exoPlayer.currentPosition + delta).coerceIn(0L, maxDur)
                                exoPlayer.seekTo(next)
                                currentPosMs = next
                                pushPlaybackSync(isPlayingLocal, next)
                                flashGestureFeedback(if (isLeft) "-10 sn" else "+10 sn")
                            }
                        )
                    }
                }
                .pointerInput(isEmbedMode, isLocked, isInPipMode) {
                    if (!isEmbedMode && !isLocked && !isInPipMode) {
                        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        var isLeftDrag = true
                        var volumeFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                        var brightnessFloat = 0.5f

                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                isLeftDrag = startOffset.x < size.width / 2f
                                if (isLeftDrag) {
                                    val act = context.findActivity()
                                    val cur = act?.window?.attributes?.screenBrightness ?: -1f
                                    brightnessFloat = if (cur in 0f..1f) cur else 0.5f
                                } else {
                                    volumeFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val heightPx = size.height.coerceAtLeast(1).toFloat()
                                val deltaFrac = -dragAmount / heightPx
                                if (isLeftDrag) {
                                    val act = context.findActivity() ?: return@detectVerticalDragGestures
                                    brightnessFloat = (brightnessFloat + deltaFrac * 1.4f).coerceIn(0.05f, 1.0f)
                                    val lp = act.window.attributes
                                    lp.screenBrightness = brightnessFloat
                                    act.window.attributes = lp
                                    flashGestureFeedback("Parlaklık %${(brightnessFloat * 100f).roundToInt()}")
                                } else {
                                    volumeFloat = (volumeFloat + deltaFrac * maxVolume * 1.3f)
                                        .coerceIn(0f, maxVolume.toFloat())
                                    val targetVol = volumeFloat.roundToInt()
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                    flashGestureFeedback("Ses %${(targetVol * 100f / maxVolume).roundToInt()}")
                                }
                            }
                        )
                    }
                }
        ) {
            if (embedSpec != null) {
                OfficialEmbedPlayer(
                    spec = embedSpec,
                    controller = embedController,
                    initialPositionMs = currentRoom?.positionMs ?: 0L,
                    onStateUpdate = { playing, posMs, durMs, userTriggered ->
                        isPlayingLocal = playing
                        currentPosMs = posMs
                        if (durMs > 0L) durationMs = durMs
                        if (userTriggered && isController) {
                            pushPlaybackSync(playing, posMs)
                        }
                    },
                    onError = { msg -> playerError = msg },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(
                            R.layout.view_exo_texture_player,
                            null,
                            false
                        ) as PlayerView).apply {
                            player = exoPlayer
                            useController = false
                            setKeepContentOnPlayerReset(true)
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { pv ->
                        if (pv.player !== exoPlayer) pv.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // External subtitle overlay (active in normal, fullscreen, lock, and PiP)
            if (activeSubtitleCue != null) {
                SubtitleOverlay(
                    text = activeSubtitleCue.text,
                    style = subtitleStyle,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            if (!isInPipMode) {
                // Embed platform badge + open externally button
                if (embedSpec != null && !isLocked) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xCC0A1713)
                        ) {
                            Text(
                                text = "${embedSpec.platformLabel} • Resmi Oynatıcı",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xCC0A1713),
                            modifier = Modifier.clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(embedSpec.canonicalWatchUrl))
                                    )
                                }.onFailure {
                                    onShowMessage("Bağlantı harici uygulamada açılamadı.")
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Resmi uygulamada aç",
                                    tint = colors.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Aç",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Touch Gesture feedback pill (±10s / brightness / volume)
                if (gestureFeedback != null && !isLocked) {
                    GestureFeedbackPill(
                        label = gestureFeedback.orEmpty(),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 12.dp)
                    )
                }

                // Floating Emoji Reaction Overlay (skip fade animation in low-spec mode)
                if (lowSpec) {
                    if (floatingEmoji != null && !isLocked) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xAA000000),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = floatingEmoji.orEmpty(),
                                fontSize = 36.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    this@Column.AnimatedVisibility(
                        visible = floatingEmoji != null && !isLocked,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(450)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xAA000000)
                        ) {
                            Text(
                                text = floatingEmoji.orEmpty(),
                                fontSize = 36.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Player Error Fallback
                if (playerError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xDD0B1A16))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = playerError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.danger
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (embedSpec != null) {
                                    Button(onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, android.net.Uri.parse(embedSpec.canonicalWatchUrl))
                                            )
                                        }
                                    }) { Text("${embedSpec.platformLabel}'da Aç") }
                                } else {
                                    Button(onClick = {
                                        playerError = null
                                        videoWidth = 0
                                        videoHeight = 0
                                        if (lastLoadedUrl.isNotBlank()) {
                                            exoPlayer.setMediaItem(
                                                MediaItem.fromUri(lastLoadedUrl),
                                                currentPosMs.coerceAtLeast(0L)
                                            )
                                        }
                                        exoPlayer.prepare()
                                        exoPlayer.play()
                                    }) { Text("Tekrar Dene") }
                                    if (lastLoadedUrl.startsWith("https://") || lastLoadedUrl.startsWith("http://")) {
                                        OutlinedButton(onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(lastLoadedUrl))
                                                )
                                            }.onFailure {
                                                onShowMessage("Bağlantı harici oynatıcıda açılamadı.")
                                            }
                                        }) { Text("Harici Aç") }
                                    }
                                }
                            }
                        }
                    }
                }

                // Screen lock overlay control (only unlock pill visible)
                if (isLocked) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xBB0A1713),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                            .clickable { isLocked = false }
                            .testTag("room_unlock_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = "Ekran kilidini aç",
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Kilidi Aç",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    // Bottom-end corner actions (lock + fullscreen)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { isLocked = true },
                            modifier = Modifier.testTag("room_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Ekranı kilitle",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("room_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "Tam ekran",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Custom Synced Controls Bar
        if (showBottomControls) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Slider(
                    value = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                    enabled = !isEmbedMode || embedSpec?.supportsJsSync == true,
                    onValueChange = { fraction ->
                        if (isController && durationMs > 0L) {
                            currentPosMs = (fraction * durationMs).toLong()
                        }
                    },
                    onValueChangeFinished = {
                        if (isController) {
                            if (isEmbedMode) {
                                embedController.seekTo(currentPosMs)
                            } else {
                                exoPlayer.seekTo(currentPosMs)
                            }
                            pushPlaybackSync(isPlayingLocal, currentPosMs)
                        } else {
                            onShowMessage("Oynatma kontrolü şu an ${currentRoom?.controllerName.orEmpty()} adlı kullanıcıda.")
                        }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEmbedMode && embedSpec?.supportsJsSync != true) {
                            "${embedSpec?.platformLabel.orEmpty()} Oynatıcısı"
                        } else {
                            "${formatDuration(currentPosMs)} / ${formatDuration(durationMs)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = colors.textMuted
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            if (!isController) {
                                onShowMessage("Kontrol ${currentRoom?.controllerName.orEmpty()} adlı kullanıcıda.")
                                return@IconButton
                            }
                            if (isEmbedMode) {
                                if (embedSpec?.supportsJsSync != true) {
                                    onShowMessage("Bu platformda sarma işlemini doğrudan oynatıcı içinden yapabilirsiniz.")
                                    return@IconButton
                                }
                                val next = (currentPosMs - 10_000L).coerceAtLeast(0L)
                                currentPosMs = next
                                embedController.seekTo(next)
                                pushPlaybackSync(isPlayingLocal, next)
                            } else {
                                val next = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(next)
                                pushPlaybackSync(isPlayingLocal, next)
                            }
                        }) {
                            Icon(Icons.Filled.Replay10, contentDescription = "10 sn geri", tint = colors.textPrimary)
                        }
                        IconButton(
                            onClick = {
                                if (!isController) {
                                    onShowMessage("Kontrol ${currentRoom?.controllerName.orEmpty()} adlı kullanıcıda.")
                                    return@IconButton
                                }
                                if (isEmbedMode) {
                                    if (embedSpec?.supportsJsSync != true) {
                                        onShowMessage("Bu platformda oynatma kontrolünü doğrudan oynatıcı içinden kullanabilirsiniz.")
                                        return@IconButton
                                    }
                                    if (isPlayingLocal) {
                                        embedController.pause()
                                        isPlayingLocal = false
                                        pushPlaybackSync(false, currentPosMs)
                                    } else {
                                        embedController.play()
                                        isPlayingLocal = true
                                        pushPlaybackSync(true, currentPosMs)
                                    }
                                } else {
                                    if (exoPlayer.isPlaying) {
                                        exoPlayer.pause()
                                        pushPlaybackSync(false, exoPlayer.currentPosition)
                                    } else {
                                        exoPlayer.play()
                                        pushPlaybackSync(true, exoPlayer.currentPosition)
                                    }
                                }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent)
                                .testTag("room_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlayingLocal) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlayingLocal) "Duraklat" else "Oynat",
                                tint = colors.onAccent
                            )
                        }
                        IconButton(onClick = {
                            if (!isController) {
                                onShowMessage("Kontrol ${currentRoom?.controllerName.orEmpty()} adlı kullanıcıda.")
                                return@IconButton
                            }
                            if (isEmbedMode) {
                                if (embedSpec?.supportsJsSync != true) {
                                    onShowMessage("Bu platformda sarma işlemini doğrudan oynatıcı içinden yapabilirsiniz.")
                                    return@IconButton
                                }
                                val next = (currentPosMs + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                                currentPosMs = next
                                embedController.seekTo(next)
                                pushPlaybackSync(isPlayingLocal, next)
                            } else {
                                val next = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(next)
                                pushPlaybackSync(isPlayingLocal, next)
                            }
                        }) {
                            Icon(Icons.Filled.Forward10, contentDescription = "10 sn ileri", tint = colors.textPrimary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showSleepDialog = true },
                            modifier = Modifier.testTag("room_sleep_timer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Bedtime,
                                    contentDescription = if (sleepRemainingSec > 0L) "Uyku zamanlayıcısı aktif" else "Uyku zamanlayıcısı",
                                    tint = if (sleepRemainingSec > 0L) colors.accent else colors.textPrimary
                                )
                                if (sleepRemainingSec > 0L) {
                                    Text(
                                        text = "${(sleepRemainingSec / 60L) + 1}",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onAccent,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                        IconButton(onClick = {
                            if (isEmbedMode) {
                                onShowMessage("Kalite ve hız ayarlarını ${embedSpec?.platformLabel.orEmpty()} oynatıcısı menüsünden değiştirebilirsiniz.")
                            } else {
                                showQualityDialog = true
                            }
                        }) {
                            Icon(Icons.Filled.HighQuality, contentDescription = "Kalite", tint = colors.accent)
                        }
                        IconButton(onClick = { showTracksDialog = true }) {
                            Icon(
                                Icons.Filled.Subtitles,
                                contentDescription = "Altyazı ve Ses",
                                tint = if (externalCues.isNotEmpty()) colors.accent else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        if (showUiChrome) {
            // Emoji Reaction Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("😂", "🔥", "❤️", "👏", "😮", "🍿").forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .clickable {
                                scope.launch {
                                    repository.sendRoomMessage(
                                        roomId = roomId,
                                        senderName = currentUser.displayName,
                                        senderAvatarStyle = currentUser.avatarStyle,
                                        text = emoji,
                                        kind = "REACTION",
                                        emoji = emoji
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }

            // 5 Scrollable Room Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Sohbet", "Sıra", "İzleyiciler", "Not & Anket", "Sesli").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.onAccent,
                            containerColor = colors.surface,
                            labelColor = colors.textMuted
                        )
                    )
                }
            }

            // Active Tab Content
            when (activeTab) {
                0 -> EnhancedChatTab(
                    messages = messages.filter { it.kind != "REACTION" },
                    canPinMessages = isHost || isModeratorOrAdmin,
                    isRecordingVoice = isRecordingVoice,
                    playingVoiceMsgId = playingVoiceMsgId,
                    onSendChat = { text, replyTo, spoiler ->
                        scope.launch {
                            repository.sendRoomMessage(
                                roomId = roomId,
                                senderName = currentUser.displayName,
                                senderAvatarStyle = currentUser.avatarStyle,
                                text = text,
                                kind = "CHAT",
                                replyToId = replyTo?.id.orEmpty(),
                                replyToSender = replyTo?.senderName.orEmpty(),
                                replyToText = if (replyTo?.kind == "VOICE") "Sesli mesaj" else replyTo?.text.orEmpty(),
                                spoiler = spoiler
                            )
                        }
                    },
                    onSendStatus = { statusText ->
                        scope.launch {
                            repository.sendRoomMessage(
                                roomId = roomId,
                                senderName = currentUser.displayName,
                                senderAvatarStyle = currentUser.avatarStyle,
                                text = statusText,
                                kind = "STATUS"
                            )
                        }
                    },
                    onTogglePin = { msg ->
                        scope.launch {
                            repository.togglePinMessage(roomId, msg.id, !msg.pinned)
                                .onFailure { onShowMessage(it.localizedMessage ?: "Sabitleme güncellenemedi.") }
                        }
                    },
                    onToggleVoiceRecord = {
                        if (isRecordingVoice) {
                            finishAndSendVoiceClip()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                voiceClipHelper.startRecording()
                                    .onSuccess { isRecordingVoice = true }
                                    .onFailure { onShowMessage(it.localizedMessage ?: "Kayıt başlatılamadı.") }
                            } else {
                                pendingVoiceClipRecord = true
                                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onToggleVoicePlay = { msg ->
                        if (playingVoiceMsgId == msg.id) {
                            voiceClipHelper.stopPlayback()
                            playingVoiceMsgId = null
                        } else {
                            playingVoiceMsgId = msg.id
                            voiceClipHelper.playBase64Clip(msg.voiceClipBase64) {
                                playingVoiceMsgId = null
                            }.onFailure {
                                playingVoiceMsgId = null
                                onShowMessage("Sesli mesaj oynatılamadı.")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                1 -> QueueTab(
                    queueItems = queueItems,
                    canControl = isController,
                    currentVideoUrl = currentRoom?.videoUrl.orEmpty(),
                    onAddItem = { title, url, sourceType ->
                        val nextOrder = (queueItems.maxOfOrNull { it.orderIndex } ?: 0L) + 1L
                        scope.launch {
                            repository.addQueueItem(
                                roomId = roomId,
                                addedByName = currentUser.displayName,
                                title = title,
                                videoUrl = url,
                                sourceType = sourceType,
                                orderIndex = nextOrder
                            ).onSuccess { onShowMessage("İzleme sırasına eklendi.") }
                                .onFailure { onShowMessage(it.localizedMessage ?: "Sıraya eklenemedi.") }
                        }
                    },
                    onPlayItem = { item ->
                        scope.launch {
                            repository.switchRoomMedia(roomId, item.title, item.videoUrl, item.sourceType)
                                .onSuccess { onShowMessage("Oynatılıyor: ${item.title}") }
                                .onFailure { onShowMessage(it.localizedMessage ?: "Video değiştirilemedi.") }
                        }
                    },
                    onDeleteItem = { item ->
                        scope.launch {
                            repository.removeQueueItem(roomId, item.id)
                                .onFailure { onShowMessage(it.localizedMessage ?: "Sıradan çıkarılamadı.") }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                2 -> ParticipantsTab(
                    participants = participants,
                    room = currentRoom,
                    isHost = isHost,
                    currentUid = uid,
                    onTransferControl = { target ->
                        scope.launch {
                            repository.transferRoomControl(roomId, target.userId, target.displayName)
                                .onSuccess { onShowMessage("Oynatma kontrolü ${target.displayName} adlı kullanıcıya devredildi.") }
                        }
                    },
                    onBlockParticipant = { target ->
                        onBlockUser(
                            PublicProfile(
                                userId = target.userId,
                                displayName = target.displayName,
                                initials = target.initials,
                                avatarStyle = target.avatarStyle
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                3 -> NotesAndPollsTab(
                    notes = notes,
                    polls = polls,
                    currentUid = uid,
                    currentPosMs = currentPosMs,
                    onSeekTo = { ms ->
                        if (isEmbedMode) {
                            if (embedSpec?.supportsJsSync == true) {
                                currentPosMs = ms
                                embedController.seekTo(ms)
                                if (isController) pushPlaybackSync(isPlayingLocal, ms)
                            }
                        } else {
                            exoPlayer.seekTo(ms)
                            if (isController) pushPlaybackSync(isPlayingLocal, ms)
                        }
                    },
                    onAddNote = { text ->
                        scope.launch {
                            repository.addSceneNote(roomId, currentUser.displayName, currentPosMs, text)
                                .onSuccess { onShowMessage("Sahne notu eklendi (${formatDuration(currentPosMs)}).") }
                        }
                    },
                    onCreatePoll = { q, opts ->
                        scope.launch {
                            repository.createPoll(roomId, q, opts)
                                .onSuccess { onShowMessage("Anket başlatıldı.") }
                                .onFailure { onShowMessage(it.localizedMessage ?: "Anket oluşturulamadı.") }
                        }
                    },
                    onVotePoll = { poll, idx ->
                        scope.launch {
                            repository.votePoll(roomId, poll, idx)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                4 -> VoiceChatTab(
                    participants = participants,
                    voiceConnected = voiceConnected,
                    micMuted = micMuted,
                    micLevel = micLevel,
                    onToggleConnect = {
                        if (!voiceConnected) {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                voiceConnected = true
                                micMuted = false
                                scope.launch { repository.updateVoiceState(roomId, true, false, false) }
                            } else {
                                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            voiceConnected = false
                            micMuted = true
                            scope.launch { repository.updateVoiceState(roomId, false, true, false) }
                        }
                    },
                    onToggleMute = {
                        micMuted = !micMuted
                        scope.launch { repository.updateVoiceState(roomId, voiceConnected, micMuted, false) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // PIN Gate for protected rooms (non-host)
    if (needsPinGate && currentRoom != null) {
        RoomPinDialog(
            roomTitle = currentRoom.title,
            pinHash = currentRoom.pinHash,
            onVerified = { pinVerified = true },
            onCancel = onBack
        )
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        SleepTimerDialog(
            remainingSeconds = sleepRemainingSec,
            onSelectMinutes = { mins ->
                sleepRemainingSec = mins * 60L
                onShowMessage(
                    if (mins == 0) "Uyku zamanlayıcısı kapatıldı."
                    else "Uyku zamanlayıcısı $mins dakika olarak ayarlandı."
                )
            },
            onDismiss = { showSleepDialog = false }
        )
    }

    // Quality Picker Dialog (144p–4K + Otomatik)
    if (showQualityDialog) {
        Dialog(onDismissRequest = { showQualityDialog = false }) {
            WatchNestCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Video Kalitesi & Hız", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    IconButton(onClick = { showQualityDialog = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = colors.textMuted)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(qualityOptions) { opt ->
                        val active = opt.label == selectedQuality.label
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    selectedQuality = opt
                                    showQualityDialog = false
                                    if (isController) pushPlaybackSync(isPlayingLocal, currentPosMs)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt.label, color = if (active) colors.accent else colors.textPrimary, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            if (active) Text("Seçili", color = colors.accent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Oynatma Hızı", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        FilterChip(
                            selected = playbackRate == speed,
                            onClick = {
                                playbackRate = speed
                                exoPlayer.setPlaybackSpeed(speed)
                                if (isController) pushPlaybackSync(isPlayingLocal, currentPosMs, speed)
                            },
                            label = { Text("${speed}x") }
                        )
                    }
                }
            }
        }
    }

    // Subtitles & Audio Tracks Dialog (+ external .srt/.vtt loader)
    if (showTracksDialog) {
        Dialog(onDismissRequest = { showTracksDialog = false }) {
            WatchNestCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Altyazı ve Ses Parçaları", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    IconButton(onClick = { showTracksDialog = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = colors.textMuted)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                SubtitleSettingsSection(
                    loadedFileName = externalSubFileName,
                    cueCount = externalCues.size,
                    styleConfig = subtitleStyle,
                    onPickFile = {
                        subtitlePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onClearFile = {
                        externalCues = emptyList()
                        externalSubFileName = ""
                    },
                    onStyleChange = { subtitleStyle = it }
                )
                if (!isEmbedMode) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val audioGroups = availableTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                    val textGroups = availableTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }

                    Text("Ses Parçası", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    if (audioGroups.isEmpty()) {
                        Text("Bu yayında yalnızca varsayılan ses parçası bulunuyor.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    } else {
                        audioGroups.forEach { group ->
                            for (i in 0 until group.length) {
                                val fmt = group.getTrackFormat(i)
                                val label = fmt.label ?: fmt.language?.uppercase() ?: "Ses ${i + 1}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                                                .build()
                                            showTracksDialog = false
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = colors.textPrimary)
                                    if (group.isTrackSelected(i)) Text("Aktif", color = colors.accent)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Gömülü Altyazı", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    Text(
                        "Gömülü Altyazıyı Kapat",
                        color = colors.danger,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                                showTracksDialog = false
                            }
                            .padding(vertical = 8.dp)
                    )
                    if (textGroups.isEmpty()) {
                        Text("Bu yayında gömülü altyazı parçası tespit edilmedi.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    } else {
                        textGroups.forEach { group ->
                            for (i in 0 until group.length) {
                                val fmt = group.getTrackFormat(i)
                                val label = fmt.label ?: fmt.language?.uppercase() ?: "Altyazı ${i + 1}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                                                .build()
                                            showTracksDialog = false
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = colors.textPrimary)
                                    if (group.isTrackSelected(i)) Text("Aktif", color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog && currentRoom != null) {
        ReportDialog(
            targetTitle = currentRoom.title,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                scope.launch {
                    repository.submitReport(
                        reporterName = currentUser.displayName,
                        targetType = "ROOM",
                        targetId = currentRoom.id,
                        targetTitle = currentRoom.title,
                        reason = reason
                    ).onSuccess { onShowMessage("Şikâyet gönderildi.") }
                }
            }
        )
    }
}

@Composable
private fun ParticipantsTab(
    participants: List<RoomParticipant>,
    room: WatchRoom?,
    isHost: Boolean,
    currentUid: String,
    onTransferControl: (RoomParticipant) -> Unit,
    onBlockParticipant: (RoomParticipant) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(participants, key = { it.id }) { p ->
            val roleBadge = when {
                p.userId == room?.hostUid -> "Ev Sahibi"
                p.userId == room?.controllerUid -> "Kontrol Sahibi"
                else -> "İzleyici"
            }
            WatchNestCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientAvatar(initials = p.initials, styleId = p.avatarStyle, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.displayName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(roleBadge, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    }
                    if (isHost && p.userId != room?.controllerUid) {
                        OutlinedButton(onClick = { onTransferControl(p) }) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.accent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Devret", color = colors.accent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (p.userId != currentUid) {
                        IconButton(onClick = { onBlockParticipant(p) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Engelle", tint = colors.danger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesAndPollsTab(
    notes: List<SceneNote>,
    polls: List<RoomPoll>,
    currentUid: String,
    currentPosMs: Long,
    onSeekTo: (Long) -> Unit,
    onAddNote: (String) -> Unit,
    onCreatePoll: (String, List<String>) -> Unit,
    onVotePoll: (RoomPoll, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    var noteText by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOpt1 by remember { mutableStateOf("") }
    var pollOpt2 by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WatchNestCard {
                Text("Sahne Notu (${formatDuration(currentPosMs)})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text("Bu saniyeye not bırak...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = watchNestTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (noteText.isNotBlank()) {
                                onAddNote(noteText)
                                noteText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Text("Ekle") }
                }
            }
        }
        items(notes, key = { it.id }) { note ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeekTo(note.timestampMs) }
                    .padding(horizontal = 2.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        formatDuration(note.timestampMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = colors.accent
                    )
                    Column {
                        Text(note.authorName, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(note.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            }
        }
        item {
            WatchNestCard {
                Text("Hızlı Anket Oluştur", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = pollQuestion, onValueChange = { pollQuestion = it }, placeholder = { Text("Soru (örn. Sonraki film?)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = watchNestTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = pollOpt1, onValueChange = { pollOpt1 = it }, placeholder = { Text("1. Seçenek") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = watchNestTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = pollOpt2, onValueChange = { pollOpt2 = it }, placeholder = { Text("2. Seçenek") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = watchNestTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onCreatePoll(pollQuestion, listOf(pollOpt1, pollOpt2))
                        pollQuestion = ""
                        pollOpt1 = ""
                        pollOpt2 = ""
                    },
                    enabled = pollQuestion.isNotBlank() && pollOpt1.isNotBlank() && pollOpt2.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Anketi Başlat")
                }
            }
        }
        items(polls, key = { it.id }) { poll ->
            val totalVotes = poll.counts.sum().coerceAtLeast(1L)
            val alreadyVoted = currentUid in poll.voterUids
            WatchNestCard {
                Text(poll.question, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                poll.options.forEachIndexed { idx, opt ->
                    val count = poll.counts.getOrNull(idx) ?: 0L
                    val ratio = (count.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !alreadyVoted && !poll.closed) { onVotePoll(poll, idx) }
                            .padding(vertical = 6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(opt, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("$count oy", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = colors.accent)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = colors.accent,
                            trackColor = colors.surfaceElevated,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceChatTab(
    participants: List<RoomParticipant>,
    voiceConnected: Boolean,
    micMuted: Boolean,
    micLevel: Float,
    onToggleConnect: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WatchNestCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.accent)
                    Text("Sesli Sohbet", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Not: Bu sekmede mikrofon seviyesi ve konuşmacı durumu Firestore üzerinden senkronize edilir. Kısa bas-konuş sesli mesajları Sohbet sekmesindeki mikrofon butonuyla gönderebilirsiniz. Çok kullanıcılı canlı ses akışı için harici WebRTC sunucusu gerekir.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (voiceConnected && !micMuted) {
                    LinearProgressIndicator(
                        progress = { micLevel },
                        color = colors.success,
                        trackColor = colors.surfaceElevated,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onToggleConnect,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (voiceConnected) colors.danger else colors.accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (voiceConnected) "Sesten Ayrıl" else "Sesliye Bağlan")
                    }
                    if (voiceConnected) {
                        OutlinedButton(onClick = onToggleMute, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(
                                imageVector = if (micMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = if (micMuted) colors.danger else colors.success
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (micMuted) "Sesi Aç" else "Sustur", color = colors.textPrimary)
                        }
                    }
                }
            }
        }
        items(participants.filter { it.voiceConnected }, key = { it.id }) { p ->
            WatchNestCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientAvatar(
                        initials = p.initials,
                        styleId = p.avatarStyle,
                        size = 40.dp,
                        selectedRing = p.speaking
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.displayName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            when {
                                p.speaking -> "Konuşuyor..."
                                p.muted -> "Mikrofon kapalı"
                                else -> "Bağlı"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.speaking) colors.success else colors.textMuted
                        )
                    }
                    Icon(
                        imageVector = if (p.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = null,
                        tint = if (p.muted) colors.danger else colors.success
                    )
                }
            }
        }
    }
}

private fun checkInternet(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
