package com.rr.myapplication.database;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saved_shows")
public class SavedShow {

    @PrimaryKey
    public int showId;

    @NonNull
    public String type = "";

    public String title        = "";
    public String thumbnail    = "";
    public String note         = "";
    public float  rating       = 0f;

    public String watchedDate   = "";
    public String rewatchedDate = "";
    public boolean isWatchlisted = false;
    public boolean isDropped     = false;

    public int totalSeasons  = 0;
    public int totalEpisodes = 0;

    @ColumnInfo(defaultValue = "")
    public String genres = "";
}