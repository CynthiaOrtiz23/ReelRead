package com.rr.myapplication.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface EpisodeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(WatchedEpisode episode);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<WatchedEpisode> episodes);

    @Query("SELECT * FROM watched_episodes WHERE showId = :showId AND seasonNumber = :seasonNumber")
    List<WatchedEpisode> getWatchedForSeason(int showId, int seasonNumber);

    @Query("SELECT * FROM watched_episodes WHERE showId = :showId")
    List<WatchedEpisode> getAllForShow(int showId);

    @Query("SELECT * FROM watched_episodes WHERE showId = :showId")
    List<WatchedEpisode> getEpisodesForShow(int showId);

    @Query("SELECT * FROM watched_episodes WHERE watchedDate IS NOT NULL AND watchedDate != ''")
    LiveData<List<WatchedEpisode>> getAllWatched();
}