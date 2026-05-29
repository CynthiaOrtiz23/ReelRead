package com.rr.myapplication.database;


import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MovieHistoryDao {

    @Insert
    void insert(MovieWatchHistory entity);

    @Query("SELECT * FROM movie_watch_history WHERE movieId = :movieId ORDER BY date ASC")
    List<MovieWatchHistory> getHistory(String movieId);

    @Query("DELETE FROM movie_watch_history WHERE movieId = :movieId")
    void deleteAll(String movieId);

    @Query("SELECT * FROM movie_watch_history")
    LiveData<List<MovieWatchHistory>> getAllWatchHistory();

    @Query("SELECT * FROM movie_watch_history")
    List<MovieWatchHistory> getAllWatchHistorySync();

}
