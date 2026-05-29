package com.rr.myapplication.database;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saved_movies")
public class SavedMovie {

    @PrimaryKey
    @NonNull
    public String movieId;

    public String title;
    public String thumbnail;

    public float rating;
    public String note;

    public String firstWatchDate;
    public String lastWatchDate;
    public int watchCount;

    public String status;

    @ColumnInfo(name = "isWatchlisted")
    public boolean isWatchlisted;

    @ColumnInfo(defaultValue = "")
    public String genres = "";
}