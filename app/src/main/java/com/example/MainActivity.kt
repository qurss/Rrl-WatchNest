package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DevicePerformanceDetector
import com.example.data.PreferencesStore
import com.example.data.ScheduledEvent
import com.example.data.SystemConfig
import com.example.data.UiState
import com.example.data.WatchNestRepository
import com.example.data.WatchNightReminderScheduler
import com.example.data.resolveEffectiveLowSpec
import com.example.data.signOutUser
import com.example.ui.WatchNestViewModel
import com.example.ui.components.CreateRoomDialog
import com.example.ui.components.MainTab
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.ScheduleEventDialog
import com.example.ui.components.WatchNestBottomBar
import com.example.ui.components.WatchNestTopBar
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.screens.WatchRoomScreen
import com.example.ui.theme.LocalWatchNestColors
import com.example.ui.theme.WatchNestTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val inPipModeFlow = MutableStateFlow(false)
    private val pendingRoomCodeFlow = MutableStateFlow<String?>(null)
    private var pipAllowed: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractDeepLinkCode(intent)
        setContent {
            val isInPipMode by inPipModeFlow.collectAsStateWithLifecycle()
            val pendingRoomCode by pendingRoomCodeFlow.collectAsStateWithLifecycle()
            WatchNestRoot(
                isInPipMode = isInPipMode,
                pendingRoomCode = pendingRoomCode,
                onConsumeDeepLink = { pendingRoomCodeFlow.value = null },
                onSetPipAllowed = { pipAllowed = it },
                onRequestPip = { tryEnterPip() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkCode(intent)
    }

    private fun extractDeepLinkCode(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme?.equals("watchnest", ignoreCase = true) == true &&
            data.host?.equals("room", ignoreCase = true) == true
        ) {
            val code = data.lastPathSegment?.trim().orEmpty()
            if (code.isNotBlank()) {
                pendingRoomCodeFlow.value = code
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipAllowed) {
            tryEnterPip()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipModeFlow.value = isInPictureInPictureMode
    }

    private fun tryEnterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class Room(val roomId: String) : OverlayRoute
    data object Admin : OverlayRoute
}

@Composable
private fun WatchNestRoot(
    isInPipMode: Boolean,
    pendingRoomCode: String?,
    onConsumeDeepLink: () -> Unit,
    onSetPipAllowed: (Boolean) -> Unit,
    onRequestPip: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val context = LocalContext.current
    val deviceProfile = remember(context) { DevicePerformanceDetector.detect(context) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        onSetPipAllowed(false)
        val prefsStore = remember(context) { PreferencesStore(context) }
        val localPrefs by prefsStore.preferences.collectAsStateWithLifecycle(
            initialValue = com.example.data.LocalPreferences()
        )
        val lowSpec = resolveEffectiveLowSpec(
            localPrefs.autoPerformanceMode,
            localPrefs.lowSpecOverride,
            deviceProfile
        )
        WatchNestTheme(
            themeId = localPrefs.themeId,
            accentId = localPrefs.accentId,
            lowSpecMode = lowSpec
        ) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                modifier = Modifier.statusBarsPadding()
            )
        }
    } else {
        key(user.uid) {
            val vm: WatchNestViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        WatchNestViewModel(
                            repository = WatchNestRepository(db),
                            preferencesStore = PreferencesStore(app),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName ?: "WatchNest İzleyici",
                            initialEmail = user.email.orEmpty(),
                            initialEmailVerified = user.isEmailVerified
                        )
                    }
                }
            )
            AuthenticatedApp(
                viewModel = vm,
                userEmail = user.email.orEmpty(),
                deviceProfile = deviceProfile,
                isInPipMode = isInPipMode,
                pendingRoomCode = pendingRoomCode,
                onConsumeDeepLink = onConsumeDeepLink,
                onSetPipAllowed = onSetPipAllowed,
                onRequestPip = onRequestPip,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    viewModel: WatchNestViewModel,
    userEmail: String,
    deviceProfile: com.example.data.DevicePerformanceProfile,
    isInPipMode: Boolean,
    pendingRoomCode: String?,
    onConsumeDeepLink: () -> Unit,
    onSetPipAllowed: (Boolean) -> Unit,
    onRequestPip: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val myPrivateState by viewModel.myPrivate.collectAsStateWithLifecycle()
    val profilesState by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRooms.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myHostedRooms.collectAsStateWithLifecycle()
    val publicEventsState by viewModel.publicScheduledEvents.collectAsStateWithLifecycle()
    val myEventsState by viewModel.myScheduledEvents.collectAsStateWithLifecycle()
    val historyState by viewModel.history.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favorites.collectAsStateWithLifecycle()
    val listsState by viewModel.watchLists.collectAsStateWithLifecycle()
    val socialState by viewModel.socialRelations.collectAsStateWithLifecycle()
    val notifState by viewModel.notifications.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideos.collectAsStateWithLifecycle()
    val adminRoomsState by viewModel.adminRooms.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReports.collectAsStateWithLifecycle()
    val systemConfigState by viewModel.systemConfig.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isModOrAdmin by viewModel.isModeratorOrAdmin.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.DISCOVER) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var createInitialTitle by remember { mutableStateOf("") }
    var createInitialUrl by remember { mutableStateOf("") }
    var showNotifications by remember { mutableStateOf(false) }
    var pendingReminderEvent by remember { mutableStateOf<ScheduledEvent?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val ev = pendingReminderEvent
        pendingReminderEvent = null
        if (granted && ev != null) {
            WatchNightReminderScheduler.scheduleReminder(context, ev)
            viewModel.emitMessage("Bildirim hatırlatıcısı kuruldu.")
        } else if (!granted) {
            viewModel.emitMessage("Bildirim izni verilmedi; etkinlik yine de planlı listede görünür.")
        }
    }

    fun scheduleLocalReminder(event: ScheduledEvent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingReminderEvent = event
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            WatchNightReminderScheduler.scheduleReminder(context, event)
        }
    }

    // Handle watchnest://room/<CODE> deep links automatically once authenticated
    LaunchedEffect(pendingRoomCode) {
        val code = pendingRoomCode ?: return@LaunchedEffect
        onConsumeDeepLink()
        viewModel.joinRoomByCode(code) { roomId ->
            overlay = OverlayRoute.Room(roomId)
        }
    }

    LaunchedEffect(overlay) {
        onSetPipAllowed(overlay is OverlayRoute.Room)
    }

    val myProfile = (myProfileState as? UiState.Success)?.data ?: viewModel.currentProfileOrDefault()
    val notificationsEnabled = (myPrivateState as? UiState.Success)?.data?.notificationsEnabled ?: true
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val publicRooms = (publicRoomsState as? UiState.Success)?.data.orEmpty()
    val myRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()
    val publicEvents = (publicEventsState as? UiState.Success)?.data.orEmpty()
    val myEvents = (myEventsState as? UiState.Success)?.data.orEmpty()
    val allEvents = (publicEvents + myEvents.filter { my -> publicEvents.none { it.id == my.id } })
        .sortedBy { it.scheduledAtMs }
    val history = (historyState as? UiState.Success)?.data.orEmpty()
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()
    val watchLists = (listsState as? UiState.Success)?.data.orEmpty()
    val social = (socialState as? UiState.Success)?.data.orEmpty()
    val notifications = (notifState as? UiState.Success)?.data.orEmpty()
    val myVideos = (myVideosState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.seen }

    val effectiveLowSpec = resolveEffectiveLowSpec(
        autoPerformanceMode = localPrefs.autoPerformanceMode,
        lowSpecOverride = localPrefs.lowSpecOverride,
        profile = deviceProfile
    )

    WatchNestTheme(
        themeId = localPrefs.themeId,
        accentId = localPrefs.accentId,
        lowSpecMode = effectiveLowSpec
    ) {
        val colors = LocalWatchNestColors.current

        Scaffold(
            containerColor = colors.background,
            snackbarHost = {
                if (!isInPipMode) {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = colors.surfaceElevated,
                            contentColor = colors.textPrimary,
                            actionColor = colors.accent
                        )
                    }
                }
            },
            topBar = {
                if (!isInPipMode && overlay is OverlayRoute.None) {
                    WatchNestTopBar(
                        unreadCount = unreadCount,
                        onNotificationsClick = { showNotifications = true },
                        onCreateRoomClick = {
                            createInitialTitle = ""
                            createInitialUrl = ""
                            showCreateDialog = true
                        },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
            },
            bottomBar = {
                if (!isInPipMode && overlay is OverlayRoute.None) {
                    WatchNestBottomBar(
                        currentTab = currentTab,
                        onSelect = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .then(if (isInPipMode) Modifier else Modifier.padding(innerPadding))
            ) {
                if (myProfile.banned && !isAdmin) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Hesabınız Engellendi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.danger,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Yönetici tarafından erişiminiz kısıtlandığı için odalara ve özelliklere devam edemezsiniz.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.setOfflineBeforeSignOut() },
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.danger,
                                contentColor = androidx.compose.ui.graphics.Color.White
                            )
                        ) {
                            Text("Çıkış Yap")
                        }
                    }
                } else when (val route = overlay) {
                    is OverlayRoute.Room -> {
                        WatchRoomScreen(
                            roomId = route.roomId,
                            currentUser = myProfile,
                            autoQualityDefault = localPrefs.autoQuality,
                            isModeratorOrAdmin = isModOrAdmin,
                            isInPipMode = isInPipMode,
                            onEnterPip = onRequestPip,
                            onToggleLowSpec = {
                                viewModel.savePerformancePrefs(
                                    autoPerformanceMode = false,
                                    lowSpecOverride = !effectiveLowSpec
                                )
                                viewModel.emitMessage(
                                    if (!effectiveLowSpec) "Düşük sistem modu açıldı." else "Standart performans moduna geçildi."
                                )
                            },
                            repository = viewModel.repository,
                            onBack = { overlay = OverlayRoute.None },
                            onLeaveRoom = { rId, title, url, type, pos, dur ->
                                viewModel.leaveRoomSafely(rId, title, url, type, pos, dur)
                            },
                            onShowMessage = { viewModel.emitMessage(it) },
                            onSaveFavorite = { title, url, type, rating ->
                                viewModel.saveFavorite(title, url, type, rating)
                            },
                            onBlockUser = { target -> viewModel.blockUser(target) }
                        )
                    }

                    OverlayRoute.Admin -> {
                        AdminScreen(
                            isFullAdmin = isAdmin,
                            currentUserId = viewModel.currentUserId,
                            users = profiles,
                            rooms = (adminRoomsState as? UiState.Success)?.data ?: publicRooms,
                            reports = (adminReportsState as? UiState.Success)?.data.orEmpty(),
                            roomsError = (adminRoomsState as? UiState.Error)?.message,
                            reportsError = (adminReportsState as? UiState.Error)?.message,
                            systemConfig = (systemConfigState as? UiState.Success)?.data ?: SystemConfig(),
                            onStartAdminStreams = { viewModel.startAdminStreamsIfAllowed() },
                            onUpdateUserRoleBan = { targetUid, role, banned ->
                                viewModel.adminSetUserRole(targetUid, role, banned)
                            },
                            onCloseRoom = { viewModel.adminCloseRoom(it) },
                            onDeleteRoom = { viewModel.adminDeleteRoom(it) },
                            onResolveReport = { id, st -> viewModel.adminResolveReport(id, st) },
                            onSaveSystemConfig = { viewModel.adminSaveSystemConfig(it) },
                            onBack = { overlay = OverlayRoute.None }
                        )
                    }

                    OverlayRoute.None -> {
                        when (currentTab) {
                            MainTab.DISCOVER -> DiscoverScreen(
                                rooms = publicRooms,
                                myRooms = myRooms,
                                scheduledEvents = allEvents,
                                currentUserId = viewModel.currentUserId,
                                onlineCount = profiles.count { it.online }.coerceAtLeast(1),
                                history = history,
                                onCreateRoomClick = {
                                    createInitialTitle = ""
                                    createInitialUrl = ""
                                    showCreateDialog = true
                                },
                                onScheduleEventClick = { showScheduleDialog = true },
                                onToggleEventRsvp = { ev ->
                                    viewModel.toggleEventRsvp(ev) { joinedEvent ->
                                        scheduleLocalReminder(joinedEvent)
                                    }
                                },
                                onStartScheduledEvent = { ev ->
                                    viewModel.createAndOpenRoom(
                                        title = ev.title,
                                        description = ev.description,
                                        videoUrl = ev.videoUrl,
                                        visibility = ev.visibility
                                    ) { id -> overlay = OverlayRoute.Room(id) }
                                },
                                onDeleteScheduledEvent = { ev -> viewModel.deleteScheduledEvent(ev.id) },
                                onUploadClick = { currentTab = MainTab.UPLOAD },
                                onJoinByCode = { code ->
                                    viewModel.joinRoomByCode(code) { id ->
                                        overlay = OverlayRoute.Room(id)
                                    }
                                },
                                onOpenRoom = { id -> overlay = OverlayRoute.Room(id) },
                                onResumeHistory = { item ->
                                    viewModel.createAndOpenRoom(
                                        title = item.title,
                                        description = "Kaldığın yerden devam",
                                        videoUrl = item.sourceUrl,
                                        visibility = "PRIVATE",
                                        durationMs = item.durationMs,
                                        initialPositionMs = item.positionMs
                                    ) { id -> overlay = OverlayRoute.Room(id) }
                                }
                            )

                            MainTab.UPLOAD -> UploadScreen(
                                myVideos = myVideos,
                                ownerName = myProfile.displayName,
                                onRegisterVideo = { title, url, type, mime, size, chunks, done, status ->
                                    viewModel.repository.saveUploadedVideo(
                                        ownerName = myProfile.displayName,
                                        title = title,
                                        sourceUrl = url,
                                        sourceType = type,
                                        mimeType = mime,
                                        fileSizeBytes = size,
                                        chunkCount = chunks,
                                        uploadedChunks = done,
                                        uploadStatus = status,
                                        visibility = "PRIVATE"
                                    )
                                },
                                onUpdateVideoProgress = { id, chunks, status ->
                                    viewModel.repository.updateVideoProgress(id, chunks, status)
                                },
                                onDeleteVideo = { id ->
                                    viewModel.deleteVideo(id)
                                },
                                onStartRoomWithMedia = { title, url ->
                                    createInitialTitle = title
                                    createInitialUrl = url
                                    showCreateDialog = true
                                },
                                onShowMessage = { viewModel.emitMessage(it) }
                            )

                            MainTab.SOCIAL -> SocialScreen(
                                currentUserId = viewModel.currentUserId,
                                profiles = profiles,
                                relations = social,
                                history = history,
                                favorites = favorites,
                                watchLists = watchLists,
                                onToggleFollow = { target, following -> viewModel.toggleFollow(target, following) },
                                onBlockUser = { viewModel.blockUser(it) },
                                onUnblockUser = { viewModel.unblockUser(it) },
                                onResumeHistory = { item ->
                                    viewModel.createAndOpenRoom(
                                        title = item.title,
                                        description = "Kaldığın yerden devam",
                                        videoUrl = item.sourceUrl,
                                        visibility = "PRIVATE",
                                        durationMs = item.durationMs,
                                        initialPositionMs = item.positionMs
                                    ) { id -> overlay = OverlayRoute.Room(id) }
                                },
                                onDeleteHistory = { viewModel.deleteHistory(it) },
                                onSaveFavorite = { title, url, type, rating ->
                                    viewModel.saveFavorite(title, url, type, rating)
                                },
                                onDeleteFavorite = { viewModel.deleteFavorite(it) },
                                onCreateList = { name, desc -> viewModel.createList(name, desc) },
                                onAddItemToList = { list, title, url -> viewModel.addItemToList(list, title, url) },
                                onDeleteList = { viewModel.deleteList(it) },
                                onPlayUrl = { title, url ->
                                    viewModel.createAndOpenRoom(
                                        title = title,
                                        description = "",
                                        videoUrl = url,
                                        visibility = "PRIVATE"
                                    ) { id -> overlay = OverlayRoute.Room(id) }
                                }
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                profile = myProfile,
                                email = userEmail,
                                prefs = localPrefs,
                                deviceProfile = deviceProfile,
                                isModeratorOrAdmin = isModOrAdmin,
                                notificationsEnabled = notificationsEnabled,
                                onUpdateAppearance = { name, themeId, accentId, avatarStyle, autoQuality, notifEnabled ->
                                    viewModel.saveAppearanceAndProfile(
                                        displayName = name,
                                        themeId = themeId,
                                        accentId = accentId,
                                        avatarStyle = avatarStyle,
                                        autoQuality = autoQuality,
                                        notificationsEnabled = notifEnabled
                                    )
                                },
                                onUpdatePerformance = { autoPerf, lowSpecOverride ->
                                    viewModel.savePerformancePrefs(autoPerf, lowSpecOverride)
                                },
                                onOpenAdminPanel = { overlay = OverlayRoute.Admin },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onBeforeSignOut = { viewModel.setOfflineBeforeSignOut() },
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showCreateDialog) {
            CreateRoomDialog(
                initialTitle = createInitialTitle,
                initialUrl = createInitialUrl,
                onDismiss = { showCreateDialog = false },
                onCreate = { title, desc, url, visibility, pin ->
                    showCreateDialog = false
                    viewModel.createAndOpenRoom(title, desc, url, visibility, pin = pin) { roomId ->
                        overlay = OverlayRoute.Room(roomId)
                    }
                }
            )
        }

        if (showScheduleDialog) {
            ScheduleEventDialog(
                onDismiss = { showScheduleDialog = false },
                onSchedule = { title, desc, url, scheduledAtMs, visibility ->
                    viewModel.createScheduledEvent(title, desc, url, scheduledAtMs, visibility) { event ->
                        scheduleLocalReminder(event)
                    }
                }
            )
        }

        if (showNotifications) {
            NotificationsDialog(
                notifications = notifications,
                onMarkSeen = { viewModel.markNotificationSeen(it) },
                onJoinRoom = { roomId -> overlay = OverlayRoute.Room(roomId) },
                onDismiss = { showNotifications = false }
            )
        }
    }
}
