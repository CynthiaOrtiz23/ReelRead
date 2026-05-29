package com.rr.myapplication.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MovieDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(SavedMovie movie);

    @Query("SELECT * FROM saved_movies WHERE movieId = :movieId LIMIT 1")
    SavedMovie getById(String movieId);

    @Delete
    void delete(SavedMovie movie);

    @Query("SELECT * FROM saved_movies ORDER BY title ASC")
    List<SavedMovie> getAllMoviesOrder();

    @Query("SELECT * FROM saved_movies")
    LiveData<List<SavedMovie>> getAllMovies();

    @Query("DELETE FROM saved_movies WHERE movieId = :movieId")
    void deleteById(String movieId);

}