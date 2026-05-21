package com.example.data

import kotlinx.coroutines.flow.Flow

class TrackRepository(private val trackDao: TrackDao) {
    val allTracks: Flow<List<Track>> = trackDao.getAllTracks()
    val favoriteTracks: Flow<List<Track>> = trackDao.getFavoriteTracks()

    suspend fun insert(track: Track) = trackDao.insertTrack(track)

    suspend fun update(track: Track) = trackDao.updateTrack(track)

    suspend fun delete(track: Track) = trackDao.deleteTrack(track)

    suspend fun getCount(): Int = trackDao.getTrackCount()
}
