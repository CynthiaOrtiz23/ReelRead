package com.rr.myapplication.model;

import java.io.Serializable;

public class BookModel implements Serializable {

    public String bookId;
    public String title;
    public String author;
    public String thumbnail;
    public String description;
    public String genre;

    public BookModel(
            String title,
            String author,
            String thumbnail,
            String description,
            String genre
    ) {

        this.title = title;
        this.author = author;
        this.thumbnail = thumbnail;
        this.description = description;
        this.genre = genre;
    }
}