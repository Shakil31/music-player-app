package com.example.ui

import android.app.Application
import android.media.MediaPlayer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SynthEngine
import com.example.data.AppDatabase
import com.example.data.Track
import com.example.data.TrackRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

class MusicViewModel(
    application: Application,
    private val repository: TrackRepository
) : AndroidViewModel(application) {

    // Tracks flows from database
    val allTracks: StateFlow<List<Track>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tracks filter and query options
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _showOnlyFavorites = MutableStateFlow(false)
    val showOnlyFavorites = _showOnlyFavorites.asStateFlow()

    // Filtered track list
    val filteredTracks: StateFlow<List<Track>> = combine(
        allTracks,
        searchQuery,
        showOnlyFavorites
    ) { tracks, query, favoritesOnly ->
        tracks.filter { track ->
            val matchesSearch = track.title.contains(query, ignoreCase = true) ||
                    track.artist.contains(query, ignoreCase = true) ||
                    track.album.contains(query, ignoreCase = true)
            val matchesFavorites = !favoritesOnly || track.isFavorite
            matchesSearch && matchesFavorites
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Playback state variables
    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _playbackProgressMs = MutableStateFlow(0L)
    val playbackProgressMs = _playbackProgressMs.asStateFlow()

    private val _playbackProgressPercent = MutableStateFlow(0f)
    val playbackProgressPercent = _playbackProgressPercent.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering = _isBuffering.asStateFlow()

    // Control options
    private val _isShuffle = MutableStateFlow(false)
    val isShuffle = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatState.ALL) // ALL, ONE, OFF
    val repeatMode = _repeatMode.asStateFlow()

    private val _eqPreset = MutableStateFlow("Electronic")
    val eqPreset = _eqPreset.asStateFlow()

    private val _volume = MutableStateFlow(0.8f)
    val volume = _volume.asStateFlow()

    // Audio Engines
    private var mediaPlayer: MediaPlayer? = null
    private val synthEngine = SynthEngine()

    private var progressTrackingJob: Job? = null

    init {
        // Populate default tracks if database is empty
        viewModelScope.launch {
            if (repository.getCount() == 0) {
                populateDefaultTracks()
            }
        }
    }

    private suspend fun populateDefaultTracks() {
        val defaultList = listOf(
            Track(
                title = "Cosmic Zen",
                artist = "Synthesized Ambient",
                album = "Procedural Peace",
                durationMs = 600_000, // 10 mins
                sourceUrl = "synth:ambient",
                synthPreset = "ambient",
                isFavorite = true,
                artHue = 270f
            ),
            Track(
                title = "Focus Frequency",
                artist = "Binaural Delta Waves",
                album = "Neuro-Sleep Sounds",
                durationMs = 1_800_000, // 30 mins
                sourceUrl = "synth:binaural",
                synthPreset = "binaural",
                isFavorite = false,
                artHue = 195f
            ),
            Track(
                title = "Lofi Space Lounge",
                artist = "Procedural Keyboard",
                album = "Jazzy Mathematics",
                durationMs = 300_000, // 5 mins
                sourceUrl = "synth:lofi",
                synthPreset = "lofi",
                isFavorite = false,
                artHue = 330f
            ),
            Track(
                title = "Ethereal Dreamscape",
                artist = "Chill Horizon",
                album = "Vapor Trails",
                durationMs = 302_000,
                sourceUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                isFavorite = true,
                artHue = 45f
            ),
            Track(
                title = "Vaporwave Horizon",
                artist = "Chill Horizon",
                album = "Vapor Trails",
                durationMs = 373_000,
                sourceUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                isFavorite = false,
                artHue = 145f
            ),
            Track(
                title = "Sunset Horizon",
                artist = "Chill Horizon",
                album = "Vapor Trails",
                durationMs = 502_000,
                sourceUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
                isFavorite = false,
                artHue = 15f
            )
        )
        for (track in defaultList) {
            repository.insert(track)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavoritesFilter() {
        _showOnlyFavorites.value = !_showOnlyFavorites.value
    }

    fun setVolume(vol: Float) {
        _volume.value = vol.coerceIn(0f, 1f)
        mediaPlayer?.setVolume(vol, vol)
        synthEngine.setVolume(vol)
    }

    fun setEqPreset(preset: String) {
        _eqPreset.value = preset
        synthEngine.applyEqualizerPreset(preset)
    }

    fun playTrack(track: Track) {
        // Reset old player setup
        resetEngines()

        _currentTrack.value = track
        _isPlaying.value = true
        _playbackProgressMs.value = 0L
        _playbackProgressPercent.value = 0f

        val source = track.sourceUrl
        if (source.startsWith("synth:")) {
            // Apply current settings
            synthEngine.setVolume(_volume.value)
            synthEngine.applyEqualizerPreset(_eqPreset.value)
            synthEngine.start(track.synthPreset)
            startProgressTracker()
        } else {
            // Streaming track with standard MediaPlayer
            _isBuffering.value = true
            viewModelScope.launch {
                try {
                    val mp = MediaPlayer().apply {
                        setDataSource(source)
                        setVolume(_volume.value, _volume.value)
                        setOnPreparedListener {
                            _isBuffering.value = false
                            it.start()
                            startProgressTracker()
                        }
                        setOnCompletionListener {
                            _isPlaying.value = false
                            _playbackProgressMs.value = track.durationMs
                            _playbackProgressPercent.value = 1f
                            onTrackCompleted()
                        }
                        setOnErrorListener { _, what, extra ->
                            Log.e("MusicViewModel", "MediaPlayer error: what=$what, extra=$extra")
                            _isBuffering.value = false
                            _isPlaying.value = false
                            true
                        }
                        prepareAsync()
                    }
                    mediaPlayer = mp
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Failed to play streaming track", e)
                    _isBuffering.value = false
                    _isPlaying.value = false
                }
            }
        }
    }

    fun togglePlayPause() {
        val track = _currentTrack.value ?: return
        if (_isPlaying.value) {
            // Pause
            _isPlaying.value = false
            pauseEngines()
        } else {
            // Play
            _isPlaying.value = true
            resumeEngines(track)
        }
    }

    private fun pauseEngines() {
        stopProgressTracker()
        val track = _currentTrack.value ?: return
        if (track.sourceUrl.startsWith("synth:")) {
            synthEngine.stop()
        } else {
            mediaPlayer?.pause()
        }
    }

    private fun resumeEngines(track: Track) {
        if (track.sourceUrl.startsWith("synth:")) {
            synthEngine.start(track.synthPreset)
            startProgressTracker()
        } else {
            mediaPlayer?.let {
                it.start()
                startProgressTracker()
            } ?: playTrack(track)
        }
    }

    fun skipNext() {
        val tracksList = filteredTracks.value
        if (tracksList.isEmpty()) return

        val current = _currentTrack.value
        val nextIndex = when {
            _isShuffle.value -> {
                kotlin.math.abs(System.currentTimeMillis().toInt() % tracksList.size)
            }
            current == null -> 0
            else -> {
                val idx = tracksList.indexOfFirst { it.id == current.id }
                if (idx != -1) {
                    (idx + 1) % tracksList.size
                } else {
                    0
                }
            }
        }
        playTrack(tracksList[nextIndex])
    }

    fun skipPrevious() {
        val tracksList = filteredTracks.value
        if (tracksList.isEmpty()) return

        val current = _currentTrack.value
        val prevIndex = when {
            _isShuffle.value -> {
                kotlin.math.abs((System.currentTimeMillis() / 7).toInt() % tracksList.size)
            }
            current == null -> 0
            else -> {
                val idx = tracksList.indexOfFirst { it.id == current.id }
                if (idx != -1) {
                    if (idx - 1 < 0) tracksList.size - 1 else idx - 1
                } else {
                    0
                }
            }
        }
        playTrack(tracksList[prevIndex])
    }

    fun seekTo(percent: Float) {
        val track = _currentTrack.value ?: return
        val targetMs = (percent * track.durationMs).toLong()

        _playbackProgressMs.value = targetMs
        _playbackProgressPercent.value = percent

        if (track.sourceUrl.startsWith("synth:")) {
            // Synth engine doesn't have an exact positional seek, so we just update simulated position
        } else {
            mediaPlayer?.let {
                try {
                    it.seekTo(targetMs.toInt())
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Error seeking", e)
                }
            }
        }
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun rotateRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatState.ALL -> RepeatState.ONE
            RepeatState.ONE -> RepeatState.OFF
            RepeatState.OFF -> RepeatState.ALL
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val updated = track.copy(isFavorite = !track.isFavorite)
            repository.update(updated)

            // Update currently playing reference if matches
            if (_currentTrack.value?.id == track.id) {
                _currentTrack.value = updated
            }
        }
    }

    fun addNewTrack(title: String, artist: String, album: String, synthType: String) {
        viewModelScope.launch {
            // Generates beautiful randomized pastel colors
            val randomHue = Random.nextFloat() * 360f
            val newTrack = Track(
                title = title.ifBlank { "Untitled Dream" },
                artist = artist.ifBlank { "Infinite Producer" },
                album = album.ifBlank { "Singles" },
                durationMs = 300_000, // standard 5 minutes for synth preset
                sourceUrl = "synth:$synthType",
                synthPreset = synthType,
                isFavorite = false,
                isCustom = true,
                artHue = randomHue
            )
            repository.insert(newTrack)
        }
    }

    fun deleteTrack(track: Track) {
        viewModelScope.launch {
            // If current playing track is deleted, stop playback first
            if (_currentTrack.value?.id == track.id) {
                resetEngines()
                _currentTrack.value = null
                _isPlaying.value = false
            }
            repository.delete(track)
        }
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressTrackingJob = viewModelScope.launch {
            while (true) {
                val track = _currentTrack.value
                if (track != null && _isPlaying.value) {
                    if (track.sourceUrl.startsWith("synth:")) {
                        // Math procedural update: simulated clock advance
                        val step = 250L // 250 ms increment
                        val nextValue = _playbackProgressMs.value + step
                        if (nextValue >= track.durationMs) {
                            _playbackProgressMs.value = track.durationMs
                            _playbackProgressPercent.value = 1f
                            stopProgressTracker()
                            onTrackCompleted()
                            break
                        } else {
                            _playbackProgressMs.value = nextValue
                            _playbackProgressPercent.value = nextValue.toFloat() / track.durationMs
                        }
                    } else {
                        // Grab real MediaPlayer position
                        mediaPlayer?.let {
                            try {
                                if (it.isPlaying) {
                                    val pos = it.currentPosition.toLong()
                                    _playbackProgressMs.value = pos
                                    _playbackProgressPercent.value = pos.toFloat() / track.durationMs.coerceAtLeast(1)
                                }
                            } catch (e: Exception) {
                                // Background thread/state race conditions
                            }
                        }
                    }
                }
                delay(250)
            }
        }
    }

    private fun stopProgressTracker() {
        progressTrackingJob?.cancel()
        progressTrackingJob = null
    }

    private fun onTrackCompleted() {
        when (_repeatMode.value) {
            RepeatState.ONE -> {
                val current = _currentTrack.value
                if (current != null) {
                    playTrack(current)
                }
            }
            RepeatState.ALL -> {
                skipNext()
            }
            RepeatState.OFF -> {
                _isPlaying.value = false
                _playbackProgressPercent.value = 0f
                _playbackProgressMs.value = 0L
            }
        }
    }

    private fun resetEngines() {
        stopProgressTracker()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            // Safe teardown
        }
        mediaPlayer = null
        synthEngine.stop()
    }

    override fun onCleared() {
        super.onCleared()
        resetEngines()
    }
}

enum class RepeatState {
    ALL, ONE, OFF
}

class MusicViewModelFactory(
    private val application: Application,
    private val repository: TrackRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MusicViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MusicViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
