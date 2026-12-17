package com.serenity.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.PlaybackParameters
import com.google.android.exoplayer2.Player
import com.serenity.player.data.MediaEntity
import com.serenity.player.data.MediaRepository
import com.serenity.player.data.PlaybackBookmark
import com.serenity.player.playback.PlaybackService
import com.serenity.player.util.withAppLocale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Screen(val labelRes: Int) {
    HOME(R.string.home),
    LIBRARY(R.string.library),
    PODCASTS(R.string.podcasts),
    SETTINGS(R.string.settings)
}
private enum class LibraryFilterTab { ALL, FAVORITES, RECENT }
private enum class LibrarySection { SONGS, ALBUMS, ARTISTS, GENRES }
private enum class ThemeMode { SYSTEM, DARK, LIGHT, AMOLED, DYNAMIC }
private val accentColors = listOf(
    Color(0xFFD4B16F), Color(0xFF78B7FF), Color(0xFFEC8FD0),
    Color(0xFFFFC46B), Color(0xFF75D6A4), Color(0xFF5FD5CE), Color(0xFFFF9278)
)

class MainActivity : ComponentActivity() {
    private var playbackService by mutableStateOf<PlaybackService?>(null)
    private var bound = false
    private var permissionGrantedAction: (() -> Unit)? = null
    private val mediaPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[mediaPermission()] == true) permissionGrantedAction?.invoke()
            permissionGrantedAction = null
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLocale())
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            playbackService = (service as PlaybackService.LocalBinder).getService()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val repository = (application as SerenityApplication).repository
            SerenityApp(
                repository = repository,
                service = playbackService,
                onNeedPermissions = ::requestMediaPermissions,
                onLanguageChanged = { language ->
                    getSharedPreferences("serenity_settings", Context.MODE_PRIVATE)
                        .edit()
                        .putString("language", language)
                        .apply()
                    recreate()
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        val serviceIntent = Intent(this, PlaybackService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        bound = bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE)
    }

    override fun onStop() {
        if (bound) {
            unbindService(connection)
            bound = false
        }
        super.onStop()
    }

    private fun requestMediaPermissions(onGranted: () -> Unit) {
        val permissions = buildList {
            add(mediaPermission())
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            onGranted()
        } else {
            permissionGrantedAction = onGranted
            mediaPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun mediaPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SerenityApp(
    repository: MediaRepository,
    service: PlaybackService?,
    onNeedPermissions: (() -> Unit) -> Unit,
    onLanguageChanged: (String) -> Unit
) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var tracks by remember { mutableStateOf<List<MediaEntity>>(emptyList()) }
    var currentTrack by remember { mutableStateOf<MediaEntity?>(null) }
    var query by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf<List<PlaybackBookmark>>(emptyList()) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var librarySection by remember { mutableStateOf(LibrarySection.SONGS) }
    var sleepTimerRemainingMs by remember { mutableStateOf(0L) }
    var position by remember { mutableFloatStateOf(0f) }
    var duration by remember { mutableFloatStateOf(0f) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var selectedSort by remember { mutableIntStateOf(0) }
    var showSortOptions by remember { mutableStateOf(false) }
    var libraryFilter by remember { mutableStateOf(LibraryFilterTab.ALL) }
    var isShuffling by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("serenity_settings", Context.MODE_PRIVATE) }
    var silenceSkip by remember { mutableStateOf(preferences.getBoolean("silence_skip", false)) }
    var themeMode by remember {
        mutableStateOf(
            runCatching { ThemeMode.valueOf(preferences.getString("theme_mode", "SYSTEM")!!) }
                .getOrDefault(ThemeMode.SYSTEM)
        )
    }
    var accentIndex by remember {
        mutableIntStateOf(preferences.getInt("accent_index", -1).coerceIn(-1, accentColors.lastIndex))
    }
    val player: ExoPlayer? = service?.player
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val latestTracks by rememberUpdatedState(tracks)
    LaunchedEffect(service, silenceSkip) {
        service?.setSilenceSkippingEnabled(silenceSkip)
    }

    suspend fun reload(search: String = query) {
        tracks = if (search.isBlank()) repository.getAll() else repository.search(search)
        val now = player?.currentMediaItem?.mediaId
        currentTrack = tracks.firstOrNull { it.id == now } ?: currentTrack
    }
    val scanLibrary = {
        onNeedPermissions {
            scope.launch {
                isScanning = true
                try {
                    tracks = repository.scanMediaLibrary()
                } catch (_: SecurityException) {
                    snackbarHostState.showSnackbar(context.getString(R.string.allow_audio_access))
                } catch (_: IllegalStateException) {
                    snackbarHostState.showSnackbar(context.getString(R.string.media_library_error))
                } finally {
                    isScanning = false
                }
            }
        }
    }
    val addCurrentBookmark = {
        val track = currentTrack
        if (track != null) {
            scope.launch {
                repository.addBookmark(track.id, track.displayTitle, player?.currentPosition ?: 0L)
                bookmarks = repository.getBookmarks(track.id)
                snackbarHostState.showSnackbar(context.getString(R.string.bookmark_saved))
            }
        }
    }

    LaunchedEffect(Unit) {
        reload("")
    }
    LaunchedEffect(query) {
        delay(180)
        reload(query)
    }
    LaunchedEffect(player) {
        while (true) {
            player?.let {
                isPlaying = it.isPlaying
                position = it.currentPosition.toFloat()
                duration = it.duration.coerceAtLeast(0).toFloat()
                val id = it.currentMediaItem?.mediaId
                if (id != null && id != currentTrack?.id) {
                    currentTrack = latestTracks.firstOrNull { track -> track.id == id } ?: currentTrack
                }
            }
            delay(400)
        }
    }
    LaunchedEffect(player) {
        var lastTrackId: String? = null
        while (true) {
            if (player != null) {
                val id = player.currentMediaItem?.mediaId
                if (id != null && id != lastTrackId) {
                    repository.markAsPlayed(id)
                    lastTrackId = id
                }
                if (id != null && player.isPlaying) {
                    repository.updatePlaybackPosition(id, player.currentPosition)
                }
            }
            delay(5_000)
        }
    }
    LaunchedEffect(currentTrack?.id) {
        bookmarks = currentTrack?.let { repository.getBookmarks(it.id) }.orEmpty()
    }
    LaunchedEffect(service) {
        while (true) {
            sleepTimerRemainingMs = service?.getSleepTimerRemainingMs() ?: 0L
            delay(1_000)
        }
    }

    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
        ThemeMode.DYNAMIC -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
    }
    val accent = accentColors.getOrElse(accentIndex) { Color(0xFFD4B16F) }
    val colors = when {
        themeMode == ThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamicScheme = if (useDarkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            if (accentIndex >= 0) {
                dynamicScheme.copy(
                    primary = accent,
                    onPrimary = if (accent.luminance() > 0.5f) Color.Black else Color.White
                )
            } else {
                dynamicScheme
            }
        }
        themeMode == ThemeMode.AMOLED -> darkColorScheme(
            primary = accent,
            secondary = Color(0xFF83D6C1),
            background = Color.Black,
            surface = Color(0xFF080B09),
            surfaceVariant = Color(0xFF151A17)
        )
        useDarkTheme -> darkColorScheme(
            primary = accent,
            secondary = Color(0xFF83D6C1),
            background = Color(0xFF111613),
            surface = Color(0xFF1C241F)
        )
        else -> lightColorScheme(
            primary = accent,
            secondary = Color(0xFF287C68),
            background = Color(0xFFF5F3EA),
            surface = Color(0xFFFFFDF7)
        )
    }
    MaterialTheme(colorScheme = colors) {
        val activityWindow = (context as? Activity)?.window
        SideEffect {
            activityWindow?.let { window ->
                window.statusBarColor = colors.background.toArgb()
                window.navigationBarColor = colors.background.toArgb()
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(
                                if (showNowPlaying) R.string.now_playing else screen.labelRes
                            )
                        )
                    },
                    actions = {
                        IconButton(onClick = { searchActive = !searchActive; if (!searchActive) query = "" }) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                        }
                    }
                )
            },
            bottomBar = {
                Column {
                    if (!showNowPlaying) currentTrack?.let { track ->
                        MiniPlayer(
                            track = track,
                            playing = isPlaying,
                            position = position,
                            duration = duration,
                            onClick = { showNowPlaying = true },
                            onToggle = { service?.togglePlayback() },
                            onSeek = { value -> player?.seekTo(value.toLong()) }
                        )
                    }
                    NavigationBar {
                        Screen.entries.forEach { item ->
                            NavigationBarItem(
                                selected = screen == item && !showNowPlaying,
                                onClick = { screen = item; showNowPlaying = false },
                                icon = {
                                    Icon(
                                        when (item) {
                                            Screen.HOME -> Icons.Default.Home
                                            Screen.LIBRARY -> Icons.Default.LibraryMusic
                                            Screen.PODCASTS -> Icons.Default.Podcasts
                                            Screen.SETTINGS -> Icons.Default.Settings
                                        },
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            if (showNowPlaying) {
                NowPlaying(
                    track = currentTrack,
                    playing = isPlaying,
                    position = position,
                    duration = duration,
                    scaffoldPadding = padding,
                    onToggle = { service?.togglePlayback() },
                    onSeek = { value -> player?.seekTo(value.toLong()) },
                    onPrevious = { player?.seekToPrevious() },
                    onNext = { player?.seekToNext() },
                    shuffle = isShuffling,
                    onShuffle = {
                        isShuffling = !isShuffling
                        player?.shuffleModeEnabled = isShuffling
                    },
                    repeatMode = repeatMode,
                    onRepeat = {
                        repeatMode = when (repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                            else -> Player.REPEAT_MODE_OFF
                        }
                        player?.repeatMode = repeatMode
                    },
                    speed = playbackSpeed,
                    onSpeed = {
                        playbackSpeed = when (playbackSpeed) {
                            1f -> 1.25f
                            1.25f -> 1.5f
                            1.5f -> 2f
                            2f -> 0.75f
                            else -> 1f
                        }
                        player?.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                    },
                    onSleepTimer = { durationMs -> service?.setSleepTimer(durationMs) },
                    onSleepEndOfTrack = { service?.setSleepTimerEndOfTrack() },
                    onCancelSleepTimer = { service?.cancelSleepTimer() },
                    sleepTimerRemainingMs = sleepTimerRemainingMs,
                    bookmarkCount = bookmarks.size,
                    onAddBookmark = addCurrentBookmark,
                    onShowBookmarks = { showBookmarksDialog = true },
                    onShowQueue = { showQueueDialog = true }
                )
            } else when (screen) {
                Screen.HOME -> HomeDashboard(
                    tracks = tracks,
                    currentTrack = currentTrack,
                    playing = isPlaying,
                    scaffoldPadding = padding,
                    onResume = { showNowPlaying = true },
                    onTrackClick = { track ->
                        currentTrack = track
                        val queue = tracks.filterNot(MediaEntity::isPodcast)
                        val index = queue.indexOfFirst { it.id == track.id }
                        if (index >= 0) service?.playQueue(queue, index)
                        showNowPlaying = true
                    },
                    onOpenLibrary = { screen = Screen.LIBRARY }
                )
                Screen.LIBRARY, Screen.PODCASTS -> {
                    val filteredTracks = tracks
                        .filter { if (screen == Screen.PODCASTS) it.isPodcast else !it.isPodcast }
                        .filter {
                            when (libraryFilter) {
                                LibraryFilterTab.ALL -> true
                                LibraryFilterTab.FAVORITES -> it.isFavorite
                                LibraryFilterTab.RECENT -> it.lastPlayed > 0
                            }
                        }
                        .let { list ->
                            when (selectedSort) {
                                1 -> list.sortedByDescending { it.title.lowercase() }
                                2 -> list.sortedBy { it.artist.orEmpty().lowercase() }
                                3 -> list.sortedByDescending { it.duration }
                                else -> if (libraryFilter == LibraryFilterTab.RECENT) {
                                    list.sortedByDescending { it.lastPlayed }
                                } else {
                                    list
                                }
                            }
                        }
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                        if (isScanning) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (searchActive) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.search_library)) },
                                singleLine = true
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LibrarySection.entries.forEach { section ->
                                FilterChip(
                                    selected = librarySection == section,
                                    onClick = { librarySection = section },
                                    label = {
                                        Text(stringResource(when (section) {
                                            LibrarySection.SONGS -> R.string.songs
                                            LibrarySection.ALBUMS -> R.string.albums
                                            LibrarySection.ARTISTS -> R.string.artists
                                            LibrarySection.GENRES -> R.string.genres
                                        }))
                                    }
                                )
                            }
                            FilterChip(
                                selected = libraryFilter == LibraryFilterTab.ALL,
                                onClick = { libraryFilter = LibraryFilterTab.ALL },
                                label = { Text(stringResource(R.string.all_tracks)) }
                            )
                            FilterChip(
                                selected = libraryFilter == LibraryFilterTab.FAVORITES,
                                onClick = { libraryFilter = LibraryFilterTab.FAVORITES },
                                label = { Text(stringResource(R.string.favorites)) },
                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) }
                            )
                            FilterChip(
                                selected = libraryFilter == LibraryFilterTab.RECENT,
                                onClick = { libraryFilter = LibraryFilterTab.RECENT },
                                label = { Text(stringResource(R.string.recent)) }
                            )
                            Box {
                                Button(onClick = { showSortOptions = true }) {
                                Icon(Icons.Default.MoreHoriz, contentDescription = null)
                                Text(
                                    stringResource(
                                        listOf(
                                            R.string.sort_title,
                                            R.string.sort_title_desc,
                                            R.string.sort_artist,
                                            R.string.sort_duration
                                        )[selectedSort]
                                    )
                                )
                                }
                                DropdownMenu(
                                    expanded = showSortOptions,
                                    onDismissRequest = { showSortOptions = false }
                                ) {
                                    listOf(
                                        R.string.sort_title,
                                        R.string.sort_title_desc,
                                        R.string.sort_artist,
                                        R.string.sort_duration
                                    ).forEachIndexed { index, label ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(label)) },
                                            onClick = {
                                                selectedSort = index
                                                showSortOptions = false
                                            }
                                        )
                                    }
                                }
                            }
                            AssistChip(
                                onClick = scanLibrary,
                                enabled = !isScanning,
                                label = { Text(stringResource(R.string.scan)) }
                            )
                        }
                        Text(
                            pluralStringResource(
                                R.plurals.tracks_count,
                                filteredTracks.size,
                                filteredTracks.size
                            ),
                            modifier = Modifier.padding(bottom = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (librarySection != LibrarySection.SONGS) {
                            LibraryGroupBrowser(
                                section = librarySection,
                                tracks = filteredTracks,
                                onTrackClick = { track ->
                                    val queue = filteredTracks
                                    val index = queue.indexOfFirst { it.id == track.id }
                                    if (index >= 0) {
                                        currentTrack = track
                                        service?.playQueue(queue, index)
                                        showNowPlaying = true
                                    }
                                }
                            )
                        } else if (filteredTracks.isEmpty()) {
                            EmptyLibrary(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                onScan = scanLibrary
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(filteredTracks, key = { _, track -> track.id }) { index, track ->
                                    TrackRow(
                                        track = track,
                                        onClick = {
                                            currentTrack = track
                                            service?.playQueue(filteredTracks, index)
                                            showNowPlaying = true
                                        },
                                        onFavorite = {
                                            scope.launch {
                                                repository.toggleFavorite(track.id)
                                                reload()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Screen.SETTINGS -> Box(Modifier.fillMaxSize().padding(padding)) {
                    SettingsScreen(
                        silenceSkip = silenceSkip,
                        onSilenceSkipChanged = {
                            silenceSkip = it
                            preferences.edit().putBoolean("silence_skip", it).apply()
                        },
                        onScan = scanLibrary,
                        themeMode = themeMode,
                        onThemeModeChanged = {
                            themeMode = it
                            preferences.edit().putString("theme_mode", it.name).apply()
                        },
                        accentIndex = accentIndex,
                        onAccentChanged = {
                            accentIndex = it
                            preferences.edit().putInt("accent_index", it).apply()
                        },
                        language = preferences.getString("language", "en") ?: "en",
                        onLanguageChanged = onLanguageChanged
                    )
                }
            }
        }
        if (showBookmarksDialog) {
            BookmarkDialog(
                bookmarks = bookmarks,
                onDismiss = { showBookmarksDialog = false },
                onSeek = { bookmark ->
                    player?.seekTo(bookmark.positionMs)
                    showBookmarksDialog = false
                },
                onDelete = { bookmark ->
                    scope.launch {
                        repository.deleteBookmark(bookmark.id)
                        bookmarks = currentTrack?.let { repository.getBookmarks(it.id) }.orEmpty()
                    }
                }
            )
        }
        if (showQueueDialog) {
            QueueDialog(
                queue = service?.getQueue().orEmpty(),
                currentIndex = player?.currentMediaItemIndex ?: -1,
                onDismiss = { showQueueDialog = false },
                onPlay = { index ->
                    service?.playQueueIndex(index)
                },
                onMoveUp = { index ->
                    if (index > 0) service?.moveQueueItem(index, index - 1)
                },
                onMoveDown = { index ->
                    service?.moveQueueItem(index, index + 1)
                },
                onRemove = { index -> service?.removeQueueItem(index) },
                onClear = { service?.clearQueueKeepCurrent() }
            )
        }
    }
}

@Composable
private fun HomeDashboard(
    tracks: List<MediaEntity>,
    currentTrack: MediaEntity?,
    playing: Boolean,
    scaffoldPadding: androidx.compose.foundation.layout.PaddingValues,
    onResume: () -> Unit,
    onTrackClick: (MediaEntity) -> Unit,
    onOpenLibrary: () -> Unit
) {
    val music = remember(tracks) { tracks.filterNot(MediaEntity::isPodcast) }
    val recentlyPlayed = remember(music) {
        music.filter { it.lastPlayed > 0 }.sortedByDescending { it.lastPlayed }.take(12)
    }
    val recentlyAdded = remember(music) {
        music.sortedByDescending { it.dateAdded }.take(12)
    }
    val mostPlayed = remember(music) {
        music.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(12)
    }

    Column(
        Modifier.fillMaxSize().padding(scaffoldPadding).padding(horizontal = 16.dp)
    ) {
        Column(Modifier.padding(top = 12.dp, bottom = 8.dp)) {
            Text(stringResource(R.string.home_greeting), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (currentTrack != null) {
            LibraryWelcome(track = currentTrack, playing = playing, onClick = onResume)
        }
        if (music.isEmpty()) {
            EmptyLibrary(
                modifier = Modifier.fillMaxWidth().weight(1f),
                onScan = onOpenLibrary,
                actionLabel = R.string.open_library
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (recentlyPlayed.isNotEmpty()) {
                    item {
                        HomeTrackSection(
                            title = stringResource(R.string.recently_played_section),
                            tracks = recentlyPlayed,
                            onTrackClick = onTrackClick
                        )
                    }
                }
                item {
                    HomeTrackSection(
                        title = stringResource(R.string.recently_added_section),
                        tracks = recentlyAdded,
                        onTrackClick = onTrackClick
                    )
                }
                if (mostPlayed.isNotEmpty()) {
                    item {
                        HomeTrackSection(
                            title = stringResource(R.string.most_played_section),
                            tracks = mostPlayed,
                            onTrackClick = onTrackClick
                        )
                    }
                }
                item {
                    TextButton(onClick = onOpenLibrary) {
                        Text(stringResource(R.string.open_library))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTrackSection(
    title: String,
    tracks: List<MediaEntity>,
    onTrackClick: (MediaEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(tracks, key = { _, track -> track.id }) { _, track ->
                Card(
                    modifier = Modifier.width(148.dp).clickable { onTrackClick(track) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(10.dp)) {
                        if (track.artworkUri != null) {
                            AsyncImage(
                                model = track.artworkUri,
                                contentDescription = stringResource(R.string.album_artwork),
                                modifier = Modifier.fillMaxWidth().height(128.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        } else {
                            Box(
                                Modifier.fillMaxWidth().height(128.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Album,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            track.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            track.displayArtist.ifBlank { stringResource(R.string.unknown_artist) },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryWelcome(
    track: MediaEntity?,
    playing: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp)
            .clickable(enabled = track != null, onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (track?.artworkUri != null) {
                AsyncImage(
                    model = track.artworkUri,
                    contentDescription = stringResource(R.string.album_artwork),
                    modifier = Modifier.size(68.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Default.LibraryMusic,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.continue_listening),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    track?.displayTitle ?: stringResource(R.string.your_library),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    track?.displayArtist?.ifBlank { stringResource(R.string.unknown_artist) }
                        ?: stringResource(R.string.library_welcome_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
            if (track != null) {
                Icon(
                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.play_pause),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun QueueDialog(
    queue: List<MediaEntity>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onPlay: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.queue)) },
        text = {
            if (queue.isEmpty()) {
                Text(stringResource(R.string.queue_empty))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(queue, key = { _, item -> item.id }) { index, item ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (index == currentIndex) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPlay(index) }
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(item.displayTitle, maxLines = 1)
                                        Text(
                                            item.displayArtist.ifBlank {
                                                stringResource(R.string.unknown_artist)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (index > 0) {
                                    TextButton(onClick = { onMoveUp(index) }) { Text("↑") }
                                }
                                if (index < queue.lastIndex) {
                                    TextButton(onClick = { onMoveDown(index) }) { Text("↓") }
                                }
                                IconButton(onClick = { onRemove(index) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = stringResource(R.string.remove)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onClear, enabled = queue.size > 1) {
                Text(stringResource(R.string.clear_queue))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
private fun BookmarkDialog(
    bookmarks: List<PlaybackBookmark>,
    onDismiss: () -> Unit,
    onSeek: (PlaybackBookmark) -> Unit,
    onDelete: (PlaybackBookmark) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bookmarks)) },
        text = {
            if (bookmarks.isEmpty()) {
                Text(stringResource(R.string.no_bookmarks))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(bookmarks, key = { _, bookmark -> bookmark.id }) { _, bookmark ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                modifier = Modifier.weight(1f),
                                onClick = { onSeek(bookmark) }
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(bookmark.title, maxLines = 1)
                                    Text(
                                        formatTime(bookmark.positionMs),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            IconButton(onClick = { onDelete(bookmark) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete_bookmark)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
private fun LibraryGroupBrowser(
    section: LibrarySection,
    tracks: List<MediaEntity>,
    onTrackClick: (MediaEntity) -> Unit
) {
    val groups = remember(section, tracks) {
        tracks.groupBy { track ->
            when (section) {
                LibrarySection.ALBUMS -> track.displayAlbum.ifBlank {
                    "unknown"
                }
                LibrarySection.ARTISTS -> track.displayArtist.ifBlank {
                    "unknown"
                }
                LibrarySection.GENRES -> track.genre?.ifBlank { "unknown" } ?: "unknown"
                LibrarySection.SONGS -> ""
            }
        }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }
    if (groups.isEmpty()) {
        EmptyLibrary(modifier = Modifier.fillMaxWidth(), onScan = {})
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        groups.forEach { (name, items) ->
            item(key = name) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                when (section) {
                                    LibrarySection.ALBUMS -> Icons.Default.Album
                                    LibrarySection.ARTISTS -> Icons.Default.Favorite
                                    LibrarySection.GENRES -> Icons.Default.LibraryMusic
                                    LibrarySection.SONGS -> Icons.Default.LibraryMusic
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                val displayName = if (name == "unknown") {
                                    stringResource(R.string.unknown)
                                } else name
                                Text(displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    pluralStringResource(R.plurals.tracks_count, items.size, items.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items.take(3).forEach { item ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onTrackClick(item) }
                            ) {
                                Text(
                                    item.displayTitle,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackRow(track: MediaEntity, onClick: () -> Unit, onFavorite: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (track.artworkUri != null) {
                AsyncImage(
                    model = track.artworkUri,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp)
                )
            } else {
                Icon(
                    Icons.Default.Album,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    track.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    "${track.displayArtist.ifBlank { stringResource(R.string.unknown_artist) }} · ${track.formattedDuration}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    Icons.Default.Favorite,
                    contentDescription = stringResource(R.string.toggle_favorite),
                    tint = if (track.isFavorite) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    track: MediaEntity,
    playing: Boolean,
    position: Float,
    duration: Float,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onSeek: (Float) -> Unit
) {
    var seeking by remember { mutableStateOf(false) }
    var seekPreview by remember { mutableFloatStateOf(position) }
    LaunchedEffect(position, seeking) {
        if (!seeking) seekPreview = position
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track.artworkUri != null) {
                    AsyncImage(
                        model = track.artworkUri,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        track.displayTitle,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        track.displayArtist.ifBlank { stringResource(R.string.unknown_artist) },
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggle) {
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.play_pause)
                    )
                }
            }
            if (duration > 0) {
                Slider(
                    value = (if (seeking) seekPreview else position).coerceIn(0f, duration),
                    onValueChange = {
                        seeking = true
                        seekPreview = it
                    },
                    onValueChangeFinished = {
                        onSeek(seekPreview)
                        seeking = false
                    },
                    valueRange = 0f..duration
                )
            }
        }
    }
}

@Composable
private fun NowPlaying(
    track: MediaEntity?,
    playing: Boolean,
    position: Float,
    duration: Float,
    scaffoldPadding: androidx.compose.foundation.layout.PaddingValues,
    onToggle: () -> Unit,
    onSeek: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    shuffle: Boolean,
    onShuffle: () -> Unit,
    repeatMode: Int,
    onRepeat: () -> Unit,
    speed: Float,
    onSpeed: () -> Unit,
    onSleepTimer: (Long) -> Unit,
    onSleepEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    sleepTimerRemainingMs: Long,
    bookmarkCount: Int,
    onAddBookmark: () -> Unit,
    onShowBookmarks: () -> Unit,
    onShowQueue: () -> Unit
) {
    var seeking by remember { mutableStateOf(false) }
    var seekPreview by remember { mutableFloatStateOf(position) }
    LaunchedEffect(position, seeking) {
        if (!seeking) seekPreview = position
    }
    Column(
        Modifier.fillMaxSize()
            .padding(scaffoldPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.88f).height(280.dp),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (track?.artworkUri != null) {
                AsyncImage(
                    model = track.artworkUri,
                    contentDescription = stringResource(R.string.album_artwork),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        modifier = Modifier.size(96.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                track?.displayTitle ?: stringResource(R.string.nothing_playing),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                track?.displayArtist?.ifBlank { stringResource(R.string.unknown_artist) }.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            track?.displayAlbum?.takeIf { it.isNotBlank() }?.let { album ->
                Text(album, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (duration > 0) {
            Slider(
                value = (if (seeking) seekPreview else position).coerceIn(0f, duration),
                onValueChange = {
                    seeking = true
                    seekPreview = it
                },
                onValueChangeFinished = {
                    onSeek(seekPreview)
                    seeking = false
                },
                valueRange = 0f..duration
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime((if (seeking) seekPreview else position).toLong()))
                Text("-${formatTime((duration - (if (seeking) seekPreview else position)).toLong())}")
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = { onSeek((position - 10_000f).coerceAtLeast(0f)) }) {
                Icon(Icons.Default.Replay10, contentDescription = stringResource(R.string.rewind_10))
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.previous))
            }
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(68.dp).background(
                    MaterialTheme.colorScheme.primaryContainer,
                    RoundedCornerShape(34.dp)
                )
            ) {
                Icon(
                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.play_pause),
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.next))
            }
            IconButton(onClick = {
                onSeek((position + 10_000f).coerceAtMost(if (duration > 0) duration else Float.MAX_VALUE))
            }) {
                Icon(Icons.Default.Forward10, contentDescription = stringResource(R.string.forward_10))
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onShuffle,
                label = { Text(stringResource(if (shuffle) R.string.shuffle_on else R.string.shuffle)) }
            )
            AssistChip(
                onClick = onRepeat,
                label = {
                    Text(stringResource(when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.string.repeat_one
                        Player.REPEAT_MODE_ALL -> R.string.repeat_all
                        else -> R.string.repeat_off
                    }))
                }
            )
            AssistChip(onClick = onSpeed, label = { Text("${speed}x") })
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onAddBookmark,
                enabled = track != null,
                label = { Text(stringResource(R.string.add_bookmark)) },
                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) }
            )
            AssistChip(
                onClick = onShowBookmarks,
                enabled = bookmarkCount > 0,
                label = { Text(stringResource(R.string.bookmarks_count, bookmarkCount)) }
            )
            AssistChip(
                onClick = onShowQueue,
                label = { Text(stringResource(R.string.queue)) },
                leadingIcon = { Icon(Icons.Default.QueueMusic, contentDescription = null) }
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.sleep_timer), style = MaterialTheme.typography.titleSmall)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = { onSleepTimer(5 * 60_000L) }, label = { Text(stringResource(R.string.sleep_5)) })
                    AssistChip(onClick = { onSleepTimer(15 * 60_000L) }, label = { Text(stringResource(R.string.sleep_15)) })
                    AssistChip(onClick = { onSleepTimer(30 * 60_000L) }, label = { Text(stringResource(R.string.sleep_30)) })
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = onSleepEndOfTrack, label = { Text(stringResource(R.string.end_of_track)) })
                    AssistChip(onClick = onCancelSleepTimer, label = { Text(stringResource(R.string.cancel_timer)) })
                }
            }
        }
        if (sleepTimerRemainingMs > 0) {
            Text(
                stringResource(R.string.sleep_timer_remaining, formatTime(sleepTimerRemainingMs)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyLibrary(
    modifier: Modifier = Modifier.fillMaxSize(),
    onScan: () -> Unit,
    actionLabel: Int = R.string.scan_device
) {
    Column(
        modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.empty_library_title))
        Text(stringResource(R.string.empty_library_message), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onScan) { Text(stringResource(actionLabel)) }
    }
}

@Composable
private fun SettingsScreen(
    silenceSkip: Boolean,
    onSilenceSkipChanged: (Boolean) -> Unit,
    onScan: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    accentIndex: Int,
    onAccentChanged: (Int) -> Unit,
    language: String,
    onLanguageChanged: (String) -> Unit
) {
    var settingSearch by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = settingSearch,
            onValueChange = { settingSearch = it },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.search_settings)) },
            singleLine = true
        )
        if (settingSearch.isBlank() || stringResource(R.string.appearance).contains(settingSearch, ignoreCase = true) ||
            stringResource(R.string.theme_system).contains(settingSearch, ignoreCase = true)
        ) {
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleLarge)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChanged(mode) },
                        label = {
                            Text(stringResource(when (mode) {
                                ThemeMode.SYSTEM -> R.string.theme_system
                                ThemeMode.DARK -> R.string.theme_dark
                                ThemeMode.LIGHT -> R.string.theme_light
                                ThemeMode.AMOLED -> R.string.theme_amoled
                                ThemeMode.DYNAMIC -> R.string.theme_dynamic
                            }))
                        }
                    )
                }
            }
            Text(stringResource(R.string.accent_color), style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = accentIndex == -1,
                        onClick = { onAccentChanged(-1) },
                        label = { Text(stringResource(R.string.accent_default)) }
                    )
                }
                itemsIndexed(accentColors) { index, color ->
                    FilterChip(
                        selected = accentIndex == index,
                        onClick = { onAccentChanged(index) },
                        label = { Text("●") },
                        leadingIcon = {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = color)
                        }
                    )
                }
            }
        }
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = language == "en",
                onClick = { onLanguageChanged("en") },
                label = { Text(stringResource(R.string.language_english)) }
            )
            FilterChip(
                selected = language == "ar",
                onClick = { onLanguageChanged("ar") },
                label = { Text(stringResource(R.string.language_arabic)) }
            )
        }
        Text(stringResource(R.string.playback), style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.skip_silence))
                Text(stringResource(R.string.skip_silence_summary), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = silenceSkip, onCheckedChange = onSilenceSkipChanged)
        }
        Button(onClick = onScan) { Text(stringResource(R.string.rescan_library)) }
        Text(stringResource(R.string.about_version), style = MaterialTheme.typography.bodySmall)
    }
}

private fun formatTime(milliseconds: Long): String {
    val seconds = milliseconds / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
