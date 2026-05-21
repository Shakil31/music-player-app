package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sourceUrl: String, // Can be a streaming URL or "synth_zen", "synth_space_lounge", "synth_binaural_sleep"
    val synthPreset: String = "", // "ambient", "cosmic", "binaural", ""
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val artHue: Float = 260f // For generating custom album arts hue dynamically
)
