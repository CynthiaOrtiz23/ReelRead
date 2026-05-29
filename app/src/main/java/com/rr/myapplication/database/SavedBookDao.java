package com.rr.myapplication.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import java.util.List;

@Dao
public interface SavedBookDao {

    @Upsert
    void upsert(SavedBook book);

    @Query("SELECT * FROM saved_books WHERE bookId = :id LIMIT 1")
    SavedBook getById(String id);

    @Query("SELECT * FROM saved_books ORDER BY title ASC")
    List<SavedBook> getAllBooksOrder();

    @Query("SELECT * FROM saved_books WHERE bookId = :bookId LIMIT 1")
    SavedBook getBookByBookId(String bookId);

    @Query("SELECT * FROM saved_books")
    LiveData<List<SavedBook>> getAllBooks();

}
