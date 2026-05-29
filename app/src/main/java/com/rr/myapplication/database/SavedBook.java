package com.rr.myapplication.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saved_books")
public class SavedBook {

    @PrimaryKey
    @NonNull
    public String bookId;

    public String title;
    public String author;
    public String thumbnail;
    public String description;
    public String genre;

    public float rating;
    public String note;
    public String startDate;
    public String endDate;
    public String status;
}