package com.rr.myapplication.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "movie_watch_history")
public class MovieWatchHistory {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String movieId = "";

    public String date;

    public boolean rewatch;
}