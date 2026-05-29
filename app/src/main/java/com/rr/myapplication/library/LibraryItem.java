package com.rr.myapplication.library;

import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;  // ← correct import for movies
import com.rr.myapplication.database.SavedShow;

public class LibraryItem {

    public enum MediaType { BOOK, MOVIE, SERIES }

    public String    id;
    public MediaType type;
    public String    title;
    public String    author;
    public String    year;
    public String    subtitle;
    public String    thumbnail;
    public float     rating;
    public String    status;
    public String    note;

    public String typeLabel() {
        if (type == null) return "";
        switch (type) {
            case BOOK:   return "Book";
            case MOVIE:  return "Movie";
            case SERIES: return "Series";
            default:     return "";
        }
    }

    public String ratingLabel() {
        if (rating <= 0) return "—";
        return (rating == (int) rating)
                ? (int) rating + "/10"
                : rating + "/10";
    }
    public static LibraryItem fromBook(SavedBook b) {
        LibraryItem i = new LibraryItem();
        i.id        = b.bookId;
        i.type      = MediaType.BOOK;
        i.title     = safe(b.title);
        i.subtitle  = safe(b.author);
        i.thumbnail = safe(b.thumbnail);
        i.rating    = b.rating;
        i.status    = safe(b.status);   // PLANNING / READING / COMPLETED / DROPPED
        i.note      = safe(b.note);
        return i;
    }

    public static LibraryItem fromMovie(SavedMovie m) {
        LibraryItem i = new LibraryItem();
        i.id        = safe(m.movieId);
        i.type      = MediaType.MOVIE;
        i.title     = safe(m.title);
        i.subtitle  = "";
        i.thumbnail = safe(m.thumbnail);
        i.rating    = m.rating;
        i.status    = safe(m.status);   // WATCHED / NOT_WATCHED
        i.note      = safe(m.note);
        return i;
    }

    public static LibraryItem fromShow(SavedShow s) {
        LibraryItem i = new LibraryItem();
        i.id        = String.valueOf(s.showId);
        i.type      = MediaType.SERIES;
        i.title     = safe(s.title);
        i.subtitle  = "";
        i.thumbnail = safe(s.thumbnail);
        i.rating    = s.rating;
        String rewatchedDate = safe(s.rewatchedDate);
        String watchedDate   = safe(s.watchedDate);
        if (s.isDropped) {
            i.status = "Dropped";
        } else if (!rewatchedDate.isEmpty()) {
            i.status = "Completed";
        } else if (!watchedDate.isEmpty()) {
            i.status = "Watching";
        } else if (s.isWatchlisted) {
            i.status = "Watchlist";
        } else {
            i.status = "Watching";
        }
        i.note      = safe(s.note);
        return i;
    }

    private static String safe(String s) { return s != null ? s : ""; }
}