package com.rr.myapplication.calendar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A single item to display on the calendar grid.
 * Covers books, movies, shows, and episodes unified.
 */
public class CalendarEntry {

    public enum MediaType { BOOK, MOVIE, SHOW, EPISODE }
    public enum TagType {
        BOOK_START,
        BOOK_FINISHED,
        MOVIE_WATCHED,
        MOVIE_REWATCH,
        SHOW_START,
        SHOW_FINISHED,
        SHOW_SEASON_START,
        SHOW_SEASON_END,
        EPISODE_WATCHED
    }

    public String  id;
    public String  title;
    public String  thumbnail;
    public MediaType mediaType;
    public List<TagType> tagType;

    public CalendarEntry(String id, String title, String thumbnail,
                         MediaType mediaType, TagType tagType) {
        this.id        = id;
        this.title     = title;
        this.thumbnail = thumbnail;
        this.mediaType = mediaType;
        this.tagType = new ArrayList<>(Arrays.asList(tagType));
    }

    public CalendarEntry(String id, String title, String thumbnail,
                         MediaType mediaType, List<TagType> tagTypes) {
        this.id        = id;
        this.title     = title;
        this.thumbnail = thumbnail;
        this.mediaType = mediaType;
        this.tagType = new ArrayList<>(tagTypes);
    }
}