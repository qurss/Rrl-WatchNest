package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LinkSupportStatus
import com.example.data.MediaUrlValidator
import com.example.data.UploadedVideo
import com.example.ui.components.WatchNestCard
import com.example.ui.components.watchNestTextFieldColors
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CHUNK_SIZE_BYTES = 2L * 1024L * 1024L
private const val MAX_FILE_BYTES = 2048L * 1024L * 1024L

@Composable
fun UploadScreen(
    myVideos: List<UploadedVideo>,
    ownerName: String,
    onRegisterVideo: suspend (
        title: String,
        sourceUrl: String,
        sourceType: String,
        mimeType: String,
        fileSizeBytes: Long,
        chunkCount: Long,
        uploadedChunks: Long,
        status: String
    ) -> Result<String>,
    onUpdateVideoProgress: suspend (videoId: String, uploadedChunks: Long, status: String) -> Result<Unit>,
    onDeleteVideo: (String) -> Unit,
    onStartRoomWithMedia: (title: String, url: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWatchNestColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var selectedMime by remember { mutableStateOf("video/mp4") }
    var selectedSize by remember { mutableLongStateOf(0L) }
    var isUploading by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var activeVideoId by remember { mutableStateOf<String?>(null) }
    var uploadedChunks by remember { mutableLongStateOf(0L) }

    var linkInput by remember { mutableStateOf("") }
    var linkTitleInput by remember { mutableStateOf("") }
    val linkCheck = remember(linkInput) { MediaUrlValidator.checkUrl(linkInput) }

    val totalChunks = remember(selectedSize) {
        if (selectedSize <= 0L) 1L else ((selectedSize + CHUNK_SIZE_BYTES - 1L) / CHUNK_SIZE_BYTES).coerceIn(1L, 2048L)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = "video.mp4"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            if (sizeBytes > MAX_FILE_BYTES) {
                onShowMessage("Dosya 2048 MB sınırını aşıyor.")
                return@rememberLauncherForActivityResult
            }
            selectedUri = uri
            selectedName = displayName
            selectedMime = context.contentResolver.getType(uri) ?: "video/mp4"
            selectedSize = sizeBytes
            uploadedChunks = 0L
            activeVideoId = null
            isUploading = false
            isPaused = false
        }
    }

    // Real chunk-reading staging loop (reads actual bytes in 2 MB slices from contentResolver)
    LaunchedEffect(isUploading, isPaused, activeVideoId) {
        if (!isUploading || isPaused) return@LaunchedEffect
        val uri = selectedUri ?: return@LaunchedEffect
        val vidId = activeVideoId ?: return@LaunchedEffect
        try {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream == null) {
                isUploading = false
                isPaused = true
                onUpdateVideoProgress(vidId, uploadedChunks, "PAUSED")
                onShowMessage("Dosya akışı açılamadı. Lütfen videoyu yeniden seçin.")
                return@LaunchedEffect
            }
            val buffer = ByteArray(64 * 1024)
            var currentChunk = uploadedChunks
            stream.use { input ->
                var bytesToSkip = currentChunk * CHUNK_SIZE_BYTES
                while (bytesToSkip > 0) {
                    val skipped = input.skip(bytesToSkip)
                    if (skipped <= 0) break
                    bytesToSkip -= skipped
                }
                while (currentChunk < totalChunks && isUploading && !isPaused) {
                    var readInChunk = 0L
                    while (readInChunk < CHUNK_SIZE_BYTES) {
                        val n = input.read(buffer, 0, minOf(buffer.size.toLong(), CHUNK_SIZE_BYTES - readInChunk).toInt())
                        if (n <= 0) break
                        readInChunk += n
                    }
                    currentChunk++
                    uploadedChunks = currentChunk
                    if (currentChunk == totalChunks || currentChunk % 4L == 0L) {
                        onUpdateVideoProgress(
                            vidId,
                            currentChunk,
                            if (currentChunk >= totalChunks) "READY" else "UPLOADING"
                        )
                    }
                    delay(80L)
                }
            }
            if (currentChunk >= totalChunks) {
                isUploading = false
                isPaused = false
                onUpdateVideoProgress(vidId, totalChunks, "READY")
                onShowMessage("Video doğrulandı ve kütüphaneye eklendi (cihaz içi oynatma hazır).")
            }
        } catch (e: Exception) {
            isUploading = false
            isPaused = true
            onUpdateVideoProgress(vidId, uploadedChunks, "PAUSED")
            onShowMessage("Okuma duraklatıldı: ${e.localizedMessage}")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Video Yükle ve Bağlantı Doğrula",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Büyük dosyalar 2 MB parçalar halinde devam ettirilebilir olarak işlenir (limit: 2048 MB).",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted
                )
            }
        }

        // Resumable Upload Card matching Screenshot 9
        item {
            WatchNestCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Devam Ettirilebilir Yükleme",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                val borderColor = colors.border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.background.copy(alpha = 0.4f))
                        .drawBehind {
                            drawRoundRect(
                                color = borderColor,
                                style = Stroke(
                                    width = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                                ),
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                            )
                        }
                        .clickable(enabled = !isUploading) {
                            videoPicker.launch(arrayOf("video/*"))
                        }
                        .padding(20.dp)
                        .testTag("pick_video_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            tint = if (selectedUri != null) colors.accent else colors.textMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (selectedUri == null) "Video dosyası seç" else selectedName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedUri == null) {
                                "MP4, WebM, OGG, MOV, M4V, MKV"
                            } else {
                                val mb = selectedSize / (1024.0 * 1024.0)
                                String.format("%.1f MB • %d parça (2 MB)", mb, totalChunks)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (selectedUri != null && (isUploading || isPaused || uploadedChunks > 0L)) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { (uploadedChunks.toFloat() / totalChunks.toFloat()).coerceIn(0f, 1f) },
                        color = colors.accent,
                        trackColor = colors.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$uploadedChunks / $totalChunks parça işlendi" + if (isPaused) " (Duraklatıldı)" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = colors.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val uri = selectedUri ?: return@Button
                            if (isUploading && !isPaused) {
                                isPaused = true
                                activeVideoId?.let { id ->
                                    scope.launch { onUpdateVideoProgress(id, uploadedChunks, "PAUSED") }
                                }
                            } else if (isPaused && activeVideoId != null) {
                                isPaused = false
                                isUploading = true
                            } else {
                                scope.launch {
                                    val res = onRegisterVideo(
                                        selectedName.substringBeforeLast("."),
                                        uri.toString(),
                                        "LOCAL_URI",
                                        selectedMime,
                                        selectedSize,
                                        totalChunks,
                                        0L,
                                        "UPLOADING"
                                    )
                                    res.onSuccess { id ->
                                        activeVideoId = id
                                        uploadedChunks = 0L
                                        isPaused = false
                                        isUploading = true
                                    }.onFailure {
                                        onShowMessage("Kayıt oluşturulamadı: ${it.localizedMessage}")
                                    }
                                }
                            }
                        },
                        enabled = selectedUri != null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("start_upload_button")
                    ) {
                        Icon(
                            imageVector = if (isUploading && !isPaused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                isUploading && !isPaused -> "Duraklat"
                                isPaused -> "Devam Et"
                                else -> "Yüklemeyi Başlat"
                            }
                        )
                    }
                    if (selectedUri != null) {
                        OutlinedButton(
                            onClick = {
                                val uri = selectedUri ?: return@OutlinedButton
                                onStartRoomWithMedia(
                                    selectedName.substringBeforeLast(".").ifBlank { "Yerel Video" },
                                    uri.toString()
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Oda Aç", color = colors.textPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Not: Sunucu tarafı uzak video depolama (Cloud Storage) bu ortamda otomatik kurulmadığı için seçtiğiniz videolar güvenli şekilde cihaz içi URI ile oynatılır ve meta verileri Firestore'da saklanır.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    lineHeight = 16.sp
                )
            }
        }

        // URL & Copyright Validator Card matching Screenshot 12
        item {
            WatchNestCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Bağlantı ile Video Ekle",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "YouTube, Vimeo, Dailymotion, Twitch gibi izin veren platformlardan veya doğrudan MP4 / HLS (.m3u8) bağlantılarından video ekleyip oda açabilirsin. DRM korumalı içerikler aşılmaz.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    placeholder = { Text("https://youtube.com/watch?v=... veya .mp4/.m3u8") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = watchNestTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_validator_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = linkTitleInput,
                    onValueChange = { linkTitleInput = it },
                    placeholder = { Text("Video başlığı (isteğe bağlı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = watchNestTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_title_input")
                )

                if (linkInput.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val badgeColor = when (linkCheck.status) {
                        LinkSupportStatus.DIRECT_PLAYABLE,
                        LinkSupportStatus.HLS_ADAPTIVE,
                        LinkSupportStatus.OFFICIAL_EMBED_SUPPORTED -> colors.success
                        LinkSupportStatus.DRM_RESTRICTED -> colors.danger
                        else -> colors.warning
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = badgeColor.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (linkCheck.status == LinkSupportStatus.DRM_RESTRICTED) {
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = linkCheck.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = badgeColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = linkCheck.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            linkCheck.alternativeSuggestion?.let { alt ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Alternatif: $alt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                            if (linkCheck.canOpenRoom) {
                                val resolvedTitle = linkTitleInput.trim().ifBlank {
                                    linkCheck.embedSpec?.let { "${it.platformLabel} Videosu" }
                                        ?: "Bağlantı İzleme Odası"
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onStartRoomWithMedia(resolvedTitle, linkInput.trim())
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accent,
                                            contentColor = colors.onAccent
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("open_room_from_link_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Oda Aç")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val mime = if (linkCheck.embedSpec != null) "video/embed" else "video/mp4"
                                            scope.launch {
                                                onRegisterVideo(
                                                    resolvedTitle,
                                                    linkInput.trim(),
                                                    linkCheck.sourceType,
                                                    mime,
                                                    0L,
                                                    1L,
                                                    1L,
                                                    "READY"
                                                ).onSuccess {
                                                    linkInput = ""
                                                    linkTitleInput = ""
                                                    onShowMessage("Video bağlantısı kütüphaneye eklendi.")
                                                }.onFailure {
                                                    onShowMessage("Kaydedilemedi: ${it.localizedMessage}")
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("save_link_to_library_button")
                                    ) {
                                        Text("Kütüphaneye Ekle", color = colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Uploaded Videos List matching Screenshot 12
        item {
            Text(
                text = "Yüklenen Videolar",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }

        if (myVideos.isEmpty()) {
            item {
                WatchNestCard {
                    Text(
                        text = "Henüz yüklenmiş bir video yok. Yukarıdan bir MP4 veya WebM dosyası seçerek hemen arkadaşlarınla izlemeye başlayabilirsin.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
            }
        } else {
            items(myVideos, key = { it.id }) { video ->
                WatchNestCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val subtitleText = if (MediaUrlValidator.isEmbedSourceType(video.sourceType) || video.fileSizeBytes == 0L) {
                                "${MediaUrlValidator.sourceTypeLabel(video.sourceType)} • ${video.uploadStatus}"
                            } else {
                                val mb = video.fileSizeBytes / (1024.0 * 1024.0)
                                String.format("%.1f MB • %d/%d parça • %s", mb, video.uploadedChunks, video.chunkCount, video.uploadStatus)
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = colors.textMuted
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onStartRoomWithMedia(video.title, video.sourceUrl) }
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Oynat", tint = colors.accent)
                            }
                            IconButton(onClick = { onDeleteVideo(video.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = colors.danger)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
