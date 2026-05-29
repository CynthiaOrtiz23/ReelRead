package com.rr.myapplication.model;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.MovieWatchHistory;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.database.WatchedEpisode;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeViewModel extends AndroidViewModel {

    public static class HomeData {
        public List<SavedBook>         books        = new ArrayList<>();
        public List<SavedMovie>        movies       = new ArrayList<>();
        public List<SavedShow>         shows        = new ArrayList<>();
        public List<MovieWatchHistory> watchHistory = new ArrayList<>();
        public List<WatchedEpisode>    episodes     = new ArrayList<>();
    }

    public final MutableLiveData<HomeData> data = new MutableLiveData<>();

    private int pickedYear;
    private int pickedMonth;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public HomeViewModel(@NonNull Application app) {
        super(app);
        Calendar now = Calendar.getInstance();
        pickedYear  = now.get(Calendar.YEAR);
        pickedMonth = now.get(Calendar.MONTH);
        load();
    }

    public void refresh() { load(); }

    public int getPickedYear()  { return pickedYear; }
    public int getPickedMonth() { return pickedMonth; }

    public void setPickedMonthYear(int year, int month0Based) {
        pickedYear  = year;
        pickedMonth = month0Based;
        HomeData current = data.getValue();
        if (current != null) data.postValue(current);
    }

    private void load() {
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplication());
            HomeData d = new HomeData();
            d.books        = db.savedBookDao().getAllBooksOrder();
            d.movies       = db.movieDao().getAllMoviesOrder();
            d.shows        = db.showDao().getAll();
            d.watchHistory = db.movieHistoryDao().getAllWatchHistorySync();
            d.episodes     = loadEpisodes(db, d.shows);
            data.postValue(d);
        });
    }

    private List<WatchedEpisode> loadEpisodes(AppDatabase db, List<SavedShow> shows) {
        List<WatchedEpisode> all = new ArrayList<>();
        for (SavedShow s : shows)
            if ("SHOW".equals(s.type))
                all.addAll(db.episodeDao().getAllForShow(s.showId));
        return all;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown();
    }
}