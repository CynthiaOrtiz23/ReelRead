package com.rr.myapplication.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface SeasonDatesDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(SeasonDates dates);

    @Query("SELECT * FROM season_dates WHERE tvId = :tvId AND seasonNumber = :seasonNumber LIMIT 1")
    SeasonDates get(int tvId, int seasonNumber);
}