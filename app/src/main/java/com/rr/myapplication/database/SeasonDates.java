package com.rr.myapplication.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;

@Entity(
        tableName = "season_dates",
        primaryKeys = {"tvId", "seasonNumber"}
)
public class SeasonDates {

    public int    tvId;
    public int    seasonNumber;

    @NonNull
    public String startDate = "";

    @NonNull
    public String endDate   = "";
}