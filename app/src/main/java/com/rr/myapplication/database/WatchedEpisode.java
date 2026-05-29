package com.rr.myapplication.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "watched_episodes")
public class WatchedEpisode {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int    showId;
    public int    seasonNumber;
    public int    episodeNumber;
    public String episodeName;
    public String airDate;
    public boolean watched;
    public String watchedDate;
}