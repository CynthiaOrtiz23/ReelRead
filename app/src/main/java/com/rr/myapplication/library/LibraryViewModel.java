package com.rr.myapplication.library;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedBookDao;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.database.ShowDao;
import com.rr.myapplication.database.MovieDao;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LibraryViewModel extends AndroidViewModel {

    public enum Tab { ALL, BOOKS, MOVIES, SERIES }

    public enum SortMode {
        TITLE_AZ       ("Title A–Z"),
        TITLE_ZA       ("Title Z–A"),
        RATING_DESC    ("Rating ↓"),
        RATING_ASC     ("Rating ↑"),
        DATE_ADDED_DESC("Added ↓"),
        DATE_ADDED_ASC ("Added ↑");

        public final String label;
        SortMode(String label) { this.label = label; }
    }

    private final SavedBookDao bookDao;
    private final MovieDao     movieDao;
    private final ShowDao      showDao;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private List<SavedBook>  cachedBooks  = new ArrayList<>();
    private List<SavedMovie> cachedMovies = new ArrayList<>();
    private List<SavedShow>  cachedSeries = new ArrayList<>();

    private Tab      currentTab   = Tab.ALL;
    private String   searchQuery  = "";
    private String   statusFilter = "All Status";
    private SortMode sortMode     = SortMode.TITLE_AZ;

    public final MutableLiveData<List<LibraryItem>> displayItems = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean>
            isLoading    = new MutableLiveData<>(false);

    public LibraryViewModel(@NonNull Application app) {
        super(app);
        AppDatabase db = AppDatabase.getDatabase(app);
        bookDao  = db.savedBookDao();
        movieDao = db.movieDao();
        showDao  = db.showDao();
        loadAll();
    }

    public void loadAll() {
        isLoading.postValue(true);
        executor.execute(() -> {
            cachedBooks  = bookDao.getAllBooksOrder();

            cachedMovies = movieDao.getAllMoviesOrder();

            cachedSeries = showDao.getAllShowsOrder();

            postRecompute();
        });
    }

    public void setTab(Tab tab) {
        currentTab   = tab;
        statusFilter = "All Status";
        recompute();
    }

    public void setSearchQuery(String q) {
        searchQuery = q != null ? q : "";
        recompute();
    }

    public void setStatusFilter(String s) {
        statusFilter = s != null ? s : "All Status";
        recompute();
    }

    public void setSortMode(SortMode mode) {
        sortMode = mode;
        recompute();
    }

    public Tab      getCurrentTab()   { return currentTab; }
    public String   getStatusFilter() { return statusFilter; }
    public SortMode getSortMode()     { return sortMode; }

    public List<String> getStatusOptionsForCurrentTab() {
        List<String> opts = new ArrayList<>();
        opts.add("All Status");
        switch (currentTab) {
            case BOOKS:
                opts.add("PLANNING");
                opts.add("READING");
                opts.add("COMPLETED");
                opts.add("DROPPED");
                break;
            case MOVIES:
                opts.add("WATCHED");
                opts.add("NOT_WATCHED");
                break;
            case SERIES:
                opts.add("Watchlist");
                opts.add("Watching");
                opts.add("Completed");
                opts.add("Dropped");
                break;
            default:
                opts.clear();
                break;
        }
        return opts;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown();
    }


    private void postRecompute() {
        displayItems.postValue(buildFilteredSortedList());
        isLoading.postValue(false);
    }

    private void recompute() {
        displayItems.setValue(buildFilteredSortedList());
    }

    private List<LibraryItem> buildFilteredSortedList() {
        List<LibraryItem> merged = new ArrayList<>();

        if (currentTab == Tab.ALL || currentTab == Tab.BOOKS) {
            for (SavedBook b : cachedBooks)
                if (b.status != null && !b.status.isEmpty())
                    merged.add(LibraryItem.fromBook(b));
        }
        if (currentTab == Tab.ALL || currentTab == Tab.MOVIES) {
            for (SavedMovie m : cachedMovies)
                merged.add(LibraryItem.fromMovie(m));
        }
        if (currentTab == Tab.ALL || currentTab == Tab.SERIES) {
            for (SavedShow s : cachedSeries)
                merged.add(LibraryItem.fromShow(s));
        }

        // Search
        if (!searchQuery.trim().isEmpty()) {
            String lq = searchQuery.trim().toLowerCase(Locale.getDefault());
            List<LibraryItem> filtered = new ArrayList<>();
            for (LibraryItem it : merged)
                if (it.title.toLowerCase(Locale.getDefault()).contains(lq)
                        || it.subtitle.toLowerCase(Locale.getDefault()).contains(lq))
                    filtered.add(it);
            merged = filtered;
        }

        if (currentTab != Tab.ALL && !"All Status".equalsIgnoreCase(statusFilter)) {
            List<LibraryItem> filtered = new ArrayList<>();
            for (LibraryItem it : merged)
                if (statusFilter.equalsIgnoreCase(it.status))
                    filtered.add(it);
            merged = filtered;
        }

        // Sort
        switch (sortMode) {
            case TITLE_AZ:
                Collections.sort(merged, (a, b) -> a.title.compareToIgnoreCase(b.title)); break;
            case TITLE_ZA:
                Collections.sort(merged, (a, b) -> b.title.compareToIgnoreCase(a.title)); break;
            case RATING_DESC:
                Collections.sort(merged, (a, b) -> Float.compare(b.rating, a.rating)); break;
            case RATING_ASC:
                Collections.sort(merged, (a, b) -> Float.compare(a.rating, b.rating)); break;
            case DATE_ADDED_DESC:
                Collections.reverse(merged); break;
            case DATE_ADDED_ASC:
                break;
        }

        return merged;
    }
}