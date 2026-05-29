package com.rr.myapplication.calendar;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.MovieWatchHistory;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.database.WatchedEpisode;


import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CalendarRepository {

    private static final String[] DATE_FORMATS = {
            "MMM dd, yyyy",
            "yyyy-MM-dd",
            "MM/dd/yyyy",
            "dd MMM yyyy"
    };
    private static final SimpleDateFormat OUT_FMT =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    // ── Singleton ──────────────────────────────────────────────────────────────
    private static CalendarRepository instance;

    public static synchronized CalendarRepository getInstance(Context ctx) {
        if (instance == null) instance = new CalendarRepository(ctx.getApplicationContext());
        return instance;
    }

    // ── Fields ─────────────────────────────────────────────────────────────────
    private final AppDatabase db;


    // Exposed LiveData: "yyyy-MM-dd" → CalendarDayData
    private final MediatorLiveData<Map<String, CalendarDayData>> calendarData =
            new MediatorLiveData<>();

    // Raw source LiveDatas
    private LiveData<List<SavedBook>>          books;
    private LiveData<List<SavedMovie>>         movies;
    private LiveData<List<SavedShow>>          shows;
    private LiveData<List<WatchedEpisode>> episodes;
    private List<WatchedEpisode> latestEpisodes = Collections.emptyList();

    // Latest snapshots from each source
    private List<SavedBook>          latestBooks    = Collections.emptyList();
    private List<SavedMovie>         latestMovies   = Collections.emptyList();
    private List<SavedShow>          latestShows    = Collections.emptyList();
    private LiveData<List<MovieWatchHistory>> movieHistory;
    private List<MovieWatchHistory> latestMovieHistory = Collections.emptyList();


    private CalendarRepository(Context ctx) {
        db = AppDatabase.getDatabase(ctx);

        books        = db.savedBookDao().getAllBooks();
        movies       = db.movieDao().getAllMovies();
        shows        = db.showDao().getAllShows();
        episodes     = db.episodeDao().getAllWatched();      // ← only once
        movieHistory = db.movieHistoryDao().getAllWatchHistory();

        calendarData.addSource(books, list -> {
            latestBooks = list != null ? list : Collections.emptyList();
            recompute();
        });
        calendarData.addSource(movies, list -> {
            latestMovies = list != null ? list : Collections.emptyList();
            recompute();
        });
        calendarData.addSource(shows, list -> {
            latestShows = list != null ? list : Collections.emptyList();
            recompute();
        });
        calendarData.addSource(episodes, list -> {             // ← only once
            latestEpisodes = list != null ? list : Collections.emptyList();
            recompute();
        });
        calendarData.addSource(movieHistory, list -> {
            latestMovieHistory = list != null ? list : Collections.emptyList();
            recompute();
        });
    }
    public LiveData<Map<String, CalendarDayData>> getCalendarData() {
        return calendarData;
    }

    // ── Recompute ──────────────────────────────────────────────────────────────

    private void recompute() {
        // key: "yyyy-MM-dd"
        // value: map of (item-id → CalendarEntry) for dedup + raw log count
        Map<String, Map<String, EntryWithCount>> raw = new HashMap<>();

        // ── Books ──────────────────────────────────────────────────────────────
        for (SavedBook b : latestBooks) {
            addEntry(raw, b.startDate, new CalendarEntry(
                    b.bookId, b.title, b.thumbnail,
                    CalendarEntry.MediaType.BOOK,
                    CalendarEntry.TagType.BOOK_START));

            if (b.endDate != null && !b.endDate.isEmpty()) {  // ← removed !sameDay check
                addEntry(raw, b.endDate, new CalendarEntry(
                        b.bookId, b.title, b.thumbnail,
                        CalendarEntry.MediaType.BOOK,
                        CalendarEntry.TagType.BOOK_FINISHED));
            }
        }

        // ── Movies ─────────────────────────────────────────────────────────────
//        for (SavedMovie m : latestMovies) {
//            CalendarEntry entry = new CalendarEntry(
//                    m.movieId, m.title,
//                    buildImageUrl(m.thumbnail),   // ← wrap it
//                    CalendarEntry.MediaType.MOVIE);
//
//            addEntry(raw, m.firstWatchDate, entry);
//            if (m.lastWatchDate != null && !m.lastWatchDate.isEmpty()
//                    && !sameDay(m.firstWatchDate, m.lastWatchDate)) {
//                addEntry(raw, m.lastWatchDate, entry);
//            }
//        }
        Map<String, SavedMovie> movieMap = new HashMap<>();
        for (SavedMovie m : latestMovies) movieMap.put(m.movieId, m);

        for (MovieWatchHistory h : latestMovieHistory) {
            SavedMovie m = movieMap.get(h.movieId);
            if (m == null) continue;

            CalendarEntry.TagType tag = h.rewatch
                    ? CalendarEntry.TagType.MOVIE_REWATCH
                    : CalendarEntry.TagType.MOVIE_WATCHED;

            addEntry(raw, h.date, new CalendarEntry(
                    m.movieId, m.title, buildImageUrl(m.thumbnail),
                    CalendarEntry.MediaType.MOVIE, tag));
        }

        // ── Shows ──────────────────────────────────────────────────────────────
        for (SavedShow s : latestShows) {
            addEntry(raw, s.watchedDate, new CalendarEntry(
                    "show-" + s.showId, s.title, buildImageUrl(s.thumbnail),
                    CalendarEntry.MediaType.SHOW,
                    CalendarEntry.TagType.SHOW_START));

            if (s.rewatchedDate != null && !s.rewatchedDate.isEmpty()) {
                addEntry(raw, s.rewatchedDate, new CalendarEntry(
                        "show-" + s.showId, s.title, buildImageUrl(s.thumbnail),
                        CalendarEntry.MediaType.SHOW,
                        CalendarEntry.TagType.SHOW_FINISHED));
            }
        }



        // ── Episodes ───────────────────────────────────────────────────────────
        for (WatchedEpisode e : latestEpisodes) {
            SavedShow parentShow = null;
            for (SavedShow s : latestShows) {
                if (s.showId == e.showId) { parentShow = s; break; }
            }

            String epTitle     = parentShow != null ? parentShow.title : "Show " + e.showId;
            String epThumbnail = parentShow != null ? buildImageUrl(parentShow.thumbnail) : "";

            addEntry(raw, e.watchedDate, new CalendarEntry(
                    "show-" + e.showId, epTitle, epThumbnail,
                    CalendarEntry.MediaType.EPISODE,
                    CalendarEntry.TagType.EPISODE_WATCHED));
        }


        // ── Convert to CalendarDayData ─────────────────────────────────────────
        Map<String, CalendarDayData> result = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, EntryWithCount>> dayEntry : raw.entrySet()) {
            List<CalendarEntry>   entries    = new ArrayList<>();
            Map<String, Integer>  logCounts  = new HashMap<>();
            for (EntryWithCount ewc : dayEntry.getValue().values()) {
                entries.add(ewc.entry);
                logCounts.put(ewc.entry.id, ewc.count);
            }
            result.put(dayEntry.getKey(), new CalendarDayData(entries, logCounts));
        }

        calendarData.postValue(result);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void addEntry(Map<String, Map<String, EntryWithCount>> raw,
                          String dateStr,
                          CalendarEntry entry) {
        if (dateStr == null || dateStr.isEmpty()) return;
        String key = normalizeDate(dateStr);
        if (key == null) return;

        if (!raw.containsKey(key)) raw.put(key, new LinkedHashMap<>());
        Map<String, EntryWithCount> dayMap = raw.get(key);

        // Dedup by id ONLY — same item on same day gets merged regardless of tag
        String dedupKey = entry.id;

        if (dayMap.containsKey(dedupKey)) {
            // Merge any new tags into the existing entry
            CalendarEntry existing = dayMap.get(dedupKey).entry;
            for (CalendarEntry.TagType tag : entry.tagType) {
                if (!existing.tagType.contains(tag)) {
                    existing.tagType.add(tag);  // works because tagType is ArrayList
                }
            }
            dayMap.get(dedupKey).count++;
        } else {
            dayMap.put(dedupKey, new EntryWithCount(entry, 1));
        }
    }

    /** Converts any supported date string to "yyyy-MM-dd". Returns null on failure. */
    private String normalizeDate(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        for (String fmt : DATE_FORMATS) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(fmt, Locale.getDefault());
                sdf.setLenient(false);
                Date d = sdf.parse(raw);
                if (d != null) return OUT_FMT.format(d);
            } catch (ParseException ignored) {}
        }
        return null;
    }

    private boolean sameDay(String a, String b) {
        String na = normalizeDate(a);
        String nb = normalizeDate(b);
        return na != null && na.equals(nb);
    }

    private String findShowThumbnail(int tvId) {
        for (SavedShow s : latestShows) {
            if (s.showId == tvId) return s.thumbnail;
        }
        return "";
    }

    // ── Inner helper ──────────────────────────────────────────────────────────
    private static class EntryWithCount {
        CalendarEntry entry;
        int count;
        EntryWithCount(CalendarEntry entry, int count) {
            this.entry = entry;
            this.count = count;
        }
    }

    private String buildImageUrl(String path) {
        if (path == null || path.isEmpty()) return "";
        if (path.startsWith("http")) return path;  // already full URL (books use full URLs)
        return "https://image.tmdb.org/t/p/w200" + path;
    }
}