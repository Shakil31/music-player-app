package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerScreen(
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val tracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val progressMs by viewModel.playbackProgressMs.collectAsStateWithLifecycle()
    val progressPercent by viewModel.playbackProgressPercent.collectAsStateWithLifecycle()
    val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()
    val isShuffle by viewModel.isShuffle.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val eqPreset by viewModel.eqPreset.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val showOnlyFavorites by viewModel.showOnlyFavorites.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = NeonPurple,
                contentColor = Color.White,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_song_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Track")
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Header Search & Filters
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search songs...", color = SoftSilver, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SoftSilver) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = SoftSilver)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WarmSilver,
                        unfocusedTextColor = WarmSilver,
                        focusedContainerColor = SlateSurface,
                        unfocusedContainerColor = SlateSurface,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = SlateCard,
                    ),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_field")
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Favorite filter button
                IconButton(
                    onClick = { viewModel.toggleFavoritesFilter() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (showOnlyFavorites) NeonPink.copy(alpha = 0.2f) else SlateCard,
                            shape = CircleShape
                        )
                        .testTag("favorite_filter_button")
                ) {
                    Icon(
                        imageVector = if (showOnlyFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Show Favorites",
                        tint = if (showOnlyFavorites) NeonPink else SoftSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main View Pager Replacement: Two key vertical partitions
            // partition 1: Compact/Expanded Player Hub
            // partition 2: Songs list
            Row(
                modifier = Modifier.weight(1f)
            ) {
                // To support standard adaptive sizing, let's wrap this elegantly
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useTwoPanes = maxWidth > 650.dp

                    if (useTwoPanes) {
                        // Wide landscape screen layout
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Left Pane: Now playing controls
                            Box(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                NowPlayingCard(
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    isBuffering = isBuffering,
                                    progressMs = progressMs,
                                    progressPercent = progressPercent,
                                    isShuffle = isShuffle,
                                    repeatMode = repeatMode,
                                    eqPreset = eqPreset,
                                    volume = volume,
                                    onPlayPause = { viewModel.togglePlayPause() },
                                    onNext = { viewModel.skipNext() },
                                    onPrev = { viewModel.skipPrevious() },
                                    onSeek = { viewModel.seekTo(it) },
                                    onShuffle = { viewModel.toggleShuffle() },
                                    onRepeat = { viewModel.rotateRepeatMode() },
                                    onVolumeChange = { viewModel.setVolume(it) },
                                    onEqChange = { viewModel.setEqPreset(it) },
                                    onFavoriteToggle = { currentTrack?.let { viewModel.toggleFavorite(it) } }
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            // Right Pane: Tracks catalog
                            Column(
                                modifier = Modifier
                                    .weight(0.9f)
                                        .fillMaxHeight()
                            ) {
                                Text(
                                    text = "Up Next",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = WarmSilver,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                TrackList(
                                    tracks = tracks,
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    onTrackSelect = { viewModel.playTrack(it) },
                                    onTrackDelete = { viewModel.deleteTrack(it) },
                                    onTrackFav = { viewModel.toggleFavorite(it) }
                                )
                            }
                        }
                    } else {
                        // Standard Vertical Smartphone Screen Layout
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Player Main Centerpiece
                            NowPlayingCard(
                                currentTrack = currentTrack,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                progressMs = progressMs,
                                progressPercent = progressPercent,
                                isShuffle = isShuffle,
                                repeatMode = repeatMode,
                                eqPreset = eqPreset,
                                volume = volume,
                                onPlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.skipNext() },
                                onPrev = { viewModel.skipPrevious() },
                                onSeek = { viewModel.seekTo(it) },
                                onShuffle = { viewModel.toggleShuffle() },
                                onRepeat = { viewModel.rotateRepeatMode() },
                                onVolumeChange = { viewModel.setVolume(it) },
                                onEqChange = { viewModel.setEqPreset(it) },
                                onFavoriteToggle = { currentTrack?.let { viewModel.toggleFavorite(it) } },
                                modifier = Modifier
                                    .heightIn(max = 380.dp)
                                    .fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Tracks lists header
                            Text(
                                text = if (showOnlyFavorites) "Your Favorites" else "My Library",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WarmSilver,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Track Scrollable List
                            Box(modifier = Modifier.weight(1f)) {
                                TrackList(
                                    tracks = tracks,
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    onTrackSelect = { viewModel.playTrack(it) },
                                    onTrackDelete = { viewModel.deleteTrack(it) },
                                    onTrackFav = { viewModel.toggleFavorite(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom dialog to add a track/sound preset
    if (showAddDialog) {
        AddTrackDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, artist, album, synthType ->
                viewModel.addNewTrack(title, artist, album, synthType)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun NowPlayingCard(
    currentTrack: Track?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progressMs: Long,
    progressPercent: Float,
    isShuffle: Boolean,
    repeatMode: RepeatState,
    eqPreset: String,
    volume: Float,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onEqChange: (String) -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = NeonPurple, spotColor = NeonCyan)
            .testTag("now_playing_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (currentTrack == null) {
                // Empty view state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Empty",
                        tint = NeonPurple.copy(alpha = 0.4f),
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(24.dp, shape = CircleShape, spotColor = NeonPurple)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No track playing",
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftSilver,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Select a synthetic chime or lo-fi stream from the library below",
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = SoftSilver.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            } else {
                // Now Playing main components
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Album design & Animated Graphic Visualizer
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.hsl(currentTrack.artHue, 0.8f, 0.4f),
                                        Color.hsl((currentTrack.artHue + 60) % 360f, 0.8f, 0.2f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedVinylVisualizer(isPlaying = isPlaying, artHue = currentTrack.artHue)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Sound titles & heart favorite
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentTrack.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentTrack.album,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (currentTrack.sourceUrl.startsWith("synth:")) {
                                Box(
                                    modifier = Modifier
                                        .background(NeonPurple.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "SYNTH",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonPurple
                                    )
                                }
                            }
                        }
                    }

                    // Tappable Favorite Indicator
                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("card_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (currentTrack.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (currentTrack.isFavorite) NeonPink else SoftSilver
                        )
                    }
                }

                // Wave Spectrum Visualizer (animated while playing!)
                Spacer(modifier = Modifier.height(12.dp))
                SpectrumVisualizer(isPlaying = isPlaying, artHue = currentTrack.artHue)

                Spacer(modifier = Modifier.height(8.dp))

                // Progress controls & timestamps
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = progressPercent,
                        onValueChange = onSeek,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = SlateCard
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .testTag("progress_slider")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTime(progressMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftSilver
                        )
                        if (isBuffering) {
                            Text(
                                text = "Buffering...",
                                color = NeonCyan,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = formatTime(currentTrack.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftSilver
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Control panel buttons (Shuffle, Prev, Play/Pause, Next, Repeat)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (isShuffle) NeonCyan else SoftSilver
                        )
                    }

                    IconButton(
                        onClick = onPrev,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Pulsating Play Pause FAB
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .size(56.dp)
                            .background(NeonPurple, shape = CircleShape)
                            .shadow(8.dp, shape = CircleShape, spotColor = NeonPurple)
                            .testTag("play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = onRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("repeat_button")
                    ) {
                        Icon(
                            imageVector = when (repeatMode) {
                                RepeatState.ONE -> Icons.Filled.RepeatOne
                                else -> Icons.Filled.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (repeatMode != RepeatState.OFF) NeonPurple else SoftSilver
                        )
                    }
                }

                // Volume slider & EQ presets compact tray
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (volume < 0.1f) Icons.Filled.VolumeMute else Icons.Filled.VolumeUp,
                        contentDescription = "Volume",
                        tint = SoftSilver,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Slider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        modifier = Modifier
                            .weight(1f)
                            .height(20.dp)
                            .testTag("volume_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = NeonPurple,
                            activeTrackColor = NeonPurple,
                            inactiveTrackColor = SlateCard
                        )
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    // Equalizer preset selection dropdown selector
                    var showEqMenu by remember { mutableStateOf(false) }
                    Box {
                        TextButton(
                            onClick = { showEqMenu = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = NeonCyan)
                        ) {
                            Text(text = "EQ: $eqPreset", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(
                            expanded = showEqMenu,
                            onDismissRequest = { showEqMenu = false },
                            modifier = Modifier.background(SlateCard)
                        ) {
                            listOf("Off", "Classic", "Jazz", "Pop", "Electronic", "Synthwave").forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset, color = WarmSilver) },
                                    onClick = {
                                        onEqChange(preset)
                                        showEqMenu = false
                                    }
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
fun TrackList(
    tracks: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    onTrackSelect: (Track) -> Unit,
    onTrackDelete: (Track) -> Unit,
    onTrackFav: (Track) -> Unit
) {
    if (tracks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No songs found matching filters",
                color = SoftSilver.copy(alpha = 0.5f),
                fontSize = 14.sp
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tracks_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(tracks, key = { it.id }) { track ->
                val isSelected = currentTrack?.id == track.id
                TrackItem(
                    track = track,
                    isSelected = isSelected,
                    isPlaying = isPlaying,
                    onSelect = { onTrackSelect(track) },
                    onDelete = { onTrackDelete(track) },
                    onFav = { onTrackFav(track) }
                )
            }
        }
    }
}

@Composable
fun TrackItem(
    track: Track,
    isSelected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onFav: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("track_item_${track.id}"),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) SlateCard else Color.Transparent,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)) else null
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album art square
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.hsl(track.artHue, 0.7f, 0.5f),
                                Color.hsl((track.artHue + 40) % 360f, 0.7f, 0.3f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected && isPlaying) {
                    // Micro animated bars
                    MicroEqualizerAnimation(artHue = track.artHue)
                } else {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Info column
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = track.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isSelected) NeonCyan else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    fontSize = 12.sp,
                    color = SoftSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Duration and Actions block
            Text(
                text = formatTime(track.durationMs),
                fontSize = 11.sp,
                color = SoftSilver.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Double control actions (favorite & custom delete)
            IconButton(
                onClick = onFav,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite Toggle",
                    tint = if (track.isFavorite) NeonPink else SoftSilver.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (track.isCustom) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_track_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete",
                        tint = SoftSilver.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedVinylVisualizer(
    isPlaying: Boolean,
    artHue: Float
) {
    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val currentRotation = if (isPlaying) rotation else 0f

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .rotate(currentRotation)
            .padding(12.dp)
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Draw basic Vinyl body (black circle)
        drawCircle(
            color = Color(0xFF101015),
            radius = radius,
            center = center
        )

        // Draw vinyl lines/grooves
        for (r in listOf(0.9f, 0.75f, 0.6f, 0.45f)) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = radius * r,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Draw center sticker hub
        drawCircle(
            color = Color.hsl(artHue, 0.8f, 0.6f),
            radius = radius * 0.35f,
            center = center
        )

        // Draw pinhole center
        drawCircle(
            color = DeepObsidian,
            radius = radius * 0.08f,
            center = center
        )
    }
}

@Composable
fun SpectrumVisualizer(
    isPlaying: Boolean,
    artHue: Float
) {
    val barCount = 32
    val animatedAmplitudes = remember {
        mutableStateListOf<Animatable<Float, AnimationVector1D>>().apply {
            for (i in 0 until barCount) {
                add(Animatable(0.2f))
            }
        }
    }

    if (isPlaying) {
        animatedAmplitudes.forEachIndexed { index, animatable ->
            LaunchedEffect(isPlaying, index) {
                while (isPlaying) {
                    val target = 0.2f + Random.nextFloat() * 0.8f
                    val duration = 80 + Random.nextInt(120)
                    animatable.animateTo(
                        targetValue = target,
                        animationSpec = tween(duration, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    } else {
        animatedAmplitudes.forEachIndexed { _, animatable ->
            LaunchedEffect(isPlaying) {
                animatable.animateTo(0.1f, tween(500))
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val w = size.width
        val h = size.height
        val spacing = 4.dp.toPx()
        val barWidth = (w - (barCount - 1) * spacing) / barCount

        for (i in 0 until barCount) {
            val amp = animatedAmplitudes[i].value
            val barHeight = amp * h
            val x = i * (barWidth + spacing)
            val y = h - barHeight

            // Draw rounded bar with glowing neon aesthetic gradient
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.hsl((artHue + 40) % 360f, 0.9f, 0.6f),
                        Color.hsl(artHue, 0.9f, 0.5f)
                    )
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
            )
        }
    }
}

@Composable
fun MicroEqualizerAnimation(artHue: Float) {
    val infiniteTransition = rememberInfiniteTransition()

    // 3 animated heights
    val val1 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "b1"
    )

    val val2 by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "b2"
    )

    val val3 by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "b3"
    )

    Canvas(
        modifier = Modifier.size(20.dp)
    ) {
        val w = size.width
        val h = size.height
        val barWidth = 3.dp.toPx()
        val space = 2.dp.toPx()

        val amps = listOf(val1, val2, val3)

        for (i in 0..2) {
            val amp = amps[i]
            val x = i * (barWidth + space) + (w - (barWidth * 3 + space * 2)) / 2
            val barH = amp * h
            val y = h - barH

            drawRect(
                color = Color.hsl(artHue, 0.9f, 0.6f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTrackDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var album by remember { mutableStateOf("") }
    var selectedSynth by remember { mutableStateOf("ambient") }

    val synths = listOf(
        Pair("ambient", "Cosmic Ambient Drone"),
        Pair("binaural", "Deep Binaural Beats"),
        Pair("lofi", "Peaceful Lofi Keyboard")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SlateCard),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("add_track_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Craft Virtual Track",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Song Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WarmSilver,
                        unfocusedTextColor = WarmSilver,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = SoftSilver.copy(alpha = 0.4f)
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_title_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Producer / Artist") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WarmSilver,
                        unfocusedTextColor = WarmSilver,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = SoftSilver.copy(alpha = 0.4f)
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Collection / Album") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WarmSilver,
                        unfocusedTextColor = WarmSilver,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = SoftSilver.copy(alpha = 0.4f)
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Synthesizer Synthesis Engine Voice",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    modifier = Modifier.align(Alignment.Start)
                )

                // Select synth preset chips
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    synths.forEach { synth ->
                        val isSel = selectedSynth == synth.first
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSynth = synth.first }
                                .testTag("synth_option_${synth.first}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) NeonPurple.copy(alpha = 0.25f) else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSel) NeonPurple else SoftSilver.copy(alpha = 0.2f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSel,
                                    onClick = { selectedSynth = synth.first },
                                    colors = RadioButtonDefaults.colors(selectedColor = NeonCyan)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = synth.second, color = WarmSilver, fontSize = 13.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = SoftSilver)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { onSave(title, artist, album, selectedSynth) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        modifier = Modifier.testTag("save_track_button")
                    ) {
                        Text("Synthesize & Add")
                    }
                }
            }
        }
    }
}

fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
