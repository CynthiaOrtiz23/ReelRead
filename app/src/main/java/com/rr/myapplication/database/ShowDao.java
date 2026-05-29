package com.rr.myapplication.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ShowDao {


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(SavedShow show);

    @Query("SELECT * FROM saved_shows WHERE showId = :id LIMIT 1")
    SavedShow getById(int id);

    @Query("SELECT * FROM saved_shows WHERE type = 'SHOW' ORDER BY title ASC")
    List<SavedShow> getAllShowsOrder();

    @Query("SELECT * FROM saved_shows ORDER BY title ASC")
    List<SavedShow> getAll();

    @Query("SELECT * FROM saved_shows")
    LiveData<List<SavedShow>> getAllShows();
}