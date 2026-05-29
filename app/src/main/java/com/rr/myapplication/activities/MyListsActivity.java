package com.rr.myapplication.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.model.BookModel;
import com.rr.myapplication.model.MovieModel;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MyListsActivity extends AppCompatActivity {

    private static final String TAB_TBR       = "TBR";
    private static final String TAB_WATCHLIST  = "WATCHLIST";
    private static final String TAB_SERIES     = "SERIES";

    private String currentTab = TAB_TBR;

    private TextView tabTBR, tabWatchlist, tabSeries, txtCount, txtEmptyState;
    private RecyclerView recycler;
    private MyListAdapter adapter;

    private List<SavedBook>  books  = new ArrayList<>();
    private List<SavedMovie> movies = new ArrayList<>();
    private List<SavedShow>  shows  = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_lists);

        currentTab = getIntent().getStringExtra("tab");
        if (currentTab == null) currentTab = TAB_TBR;

        bindViews();
        setupBack();
        setupRecycler();
        setupTabs();
        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void bindViews() {
        tabTBR        = findViewById(R.id.tabMyTBR);
        tabWatchlist  = findViewById(R.id.tabMyWatchlist);
        tabSeries     = findViewById(R.id.tabMySeries);
        txtCount      = findViewById(R.id.txtMyListCount);
        txtEmptyState = findViewById(R.id.txtMyListEmpty);
        recycler      = findViewById(R.id.recyclerMyLists);
    }

    private void setupBack() {
        View btnBack = findViewById(R.id.btnMyListsBack);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());
    }

    private void setupRecycler() {
        adapter = new MyListAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
    }

    private void setupTabs() {
        tabTBR.setOnClickListener(v -> switchTab(TAB_TBR));
        tabWatchlist.setOnClickListener(v -> switchTab(TAB_WATCHLIST));
        tabSeries.setOnClickListener(v -> switchTab(TAB_SERIES));
        highlightTab(currentTab);
    }

    private void switchTab(String tab) {
        currentTab = tab;
        highlightTab(tab);
        rebind();
    }

    private void highlightTab(String tab) {
        int active   = getColor(R.color.cream);
        int inactive = getColor(R.color.warm_taupe);
        int activeBg   = R.drawable.bg_filter_selected;
        int inactiveBg = R.drawable.bg_filter_unselected;

        tabTBR.setTextColor(TAB_TBR.equals(tab)           ? active : inactive);
        tabWatchlist.setTextColor(TAB_WATCHLIST.equals(tab) ? active : inactive);
        tabSeries.setTextColor(TAB_SERIES.equals(tab)       ? active : inactive);

        tabTBR.setBackgroundResource(TAB_TBR.equals(tab)           ? activeBg : inactiveBg);
        tabWatchlist.setBackgroundResource(TAB_WATCHLIST.equals(tab) ? activeBg : inactiveBg);
        tabSeries.setBackgroundResource(TAB_SERIES.equals(tab)       ? activeBg : inactiveBg);
    }

    private void loadData() {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(this);
            books  = db.savedBookDao().getAllBooksOrder();
            movies = db.movieDao().getAllMoviesOrder();
            shows  = db.showDao().getAllShowsOrder();
            runOnUiThread(this::rebind);
        }).start();
    }

    private void rebind() {
        List<ListEntry> items = new ArrayList<>();

        switch (currentTab) {
            case TAB_TBR:
                for (SavedBook b : books) {
                    String st = b.status != null ? b.status : "";
                    if ("PLANNING".equals(st) || "TBR".equals(st))
                        items.add(new ListEntry(b));
                }
                break;

            case TAB_WATCHLIST:
                for (SavedMovie m : movies) {
                    String st = m.status != null ? m.status : "";
                    if (m.isWatchlisted && !"WATCHED".equals(st))
                        items.add(new ListEntry(m));
                }
                for (SavedShow s : shows) {
                    if ("MOVIE".equals(s.type) && s.isWatchlisted
                            && (s.watchedDate == null || s.watchedDate.isEmpty()))
                        items.add(new ListEntry(s, true));
                }
                break;

            case TAB_SERIES:
                for (SavedShow s : shows) {
                    String wd = s.watchedDate != null ? s.watchedDate : "";
                    if ("SHOW".equals(s.type) && s.isWatchlisted && wd.isEmpty())
                        items.add(new ListEntry(s, false));
                }
                break;
        }

        adapter.setItems(items);

        int count = items.size();
        String label = TAB_TBR.equals(currentTab)        ? (count == 1 ? "book to read"   : "books to read")
                : TAB_WATCHLIST.equals(currentTab)  ? (count == 1 ? "movie to watch"  : "movies to watch")
                :                                     (count == 1 ? "series to watch"  : "series to watch");
        txtCount.setText(count + " " + label);
        txtEmptyState.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        String emptyMsg = TAB_TBR.equals(currentTab)
                ? "Your TBR list is empty.\nAdd books via the + button."
                : TAB_WATCHLIST.equals(currentTab)
                ? "Your watchlist is empty.\nAdd movies via the + button."
                : "Your series watchlist is empty.\nAdd shows via the + button.";
        txtEmptyState.setText(emptyMsg);
    }


    static class ListEntry {
        enum Kind { BOOK, MOVIE, SERIES }
        Kind   kind;
        String id;
        String title;
        String subtitle;
        String thumbnail;
        String statusLabel;
        boolean isShowTableMovie;

        ListEntry(SavedBook b) {
            kind       = Kind.BOOK;
            id         = b.bookId;
            title      = b.title  != null ? b.title  : "";
            subtitle   = b.author != null ? b.author : "";
            thumbnail  = b.thumbnail != null ? b.thumbnail : "";
            statusLabel = "Planning";
        }

        ListEntry(SavedMovie m) {
            kind       = Kind.MOVIE;
            id         = m.movieId;
            title      = m.title != null ? m.title : "";
            subtitle   = "";
            thumbnail  = m.thumbnail != null ? m.thumbnail : "";
            statusLabel = "Watchlisted";
        }

        ListEntry(SavedShow s, boolean isMovieType) {
            kind       = isMovieType ? Kind.MOVIE : Kind.SERIES;
            id         = String.valueOf(s.showId);
            title      = s.title != null ? s.title : "";
            subtitle   = "";
            thumbnail  = s.thumbnail != null ? s.thumbnail : "";
            statusLabel = "Watchlisted";
            isShowTableMovie = isMovieType;
        }
    }


    class MyListAdapter extends RecyclerView.Adapter<MyListAdapter.VH> {

        private List<ListEntry> data = new ArrayList<>();

        void setItems(List<ListEntry> list) {
            data = new ArrayList<>(list);
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_my_list, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            ListEntry entry = data.get(position);

            h.txtTitle.setText(entry.title);
            h.txtSubtitle.setText(entry.subtitle);
            h.txtStatus.setText(entry.statusLabel);

            String thumbUrl = buildThumbnailUrl(entry);
            if (!thumbUrl.isEmpty()) {
                Glide.with(h.imgCover.getContext())
                        .load(thumbUrl)
                        .placeholder(R.drawable.ic_placeholder_cover)
                        .error(R.drawable.ic_placeholder_cover)
                        .into(h.imgCover);
            } else {
                h.imgCover.setImageResource(R.drawable.ic_placeholder_cover);
            }

            h.checkDone.setChecked(false);
            h.checkDone.setOnClickListener(v -> {
                h.checkDone.setChecked(false); // reset visual immediately
                showStartDatePicker(entry);
            });

            h.btnDelete.setOnClickListener(v -> showDeleteDialog(entry, position));
            h.itemView.setOnClickListener(v -> openDetail(entry));
        }

        @Override public int getItemCount() { return data.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView imgCover, btnDelete;
            TextView  txtTitle, txtSubtitle, txtStatus;
            CheckBox  checkDone;

            VH(View v) {
                super(v);
                imgCover    = v.findViewById(R.id.imgMyListCover);
                txtTitle    = v.findViewById(R.id.txtMyListTitle);
                txtSubtitle = v.findViewById(R.id.txtMyListSubtitle);
                txtStatus   = v.findViewById(R.id.txtMyListStatus);
                checkDone   = v.findViewById(R.id.checkMyListDone);
                btnDelete   = v.findViewById(R.id.btnMyListDelete);
            }
        }
    }


    private void showStartDatePicker(ListEntry entry) {
        Calendar cal = Calendar.getInstance();
        int year  = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day   = cal.get(Calendar.DAY_OF_MONTH);

        String label = entry.kind == ListEntry.Kind.BOOK ? "Started reading" : "Started watching";

        DatePickerDialog picker = new DatePickerDialog(this,
                (view, y, m, d) -> {
                    String dateStr = String.format("%04d-%02d-%02d", y, m + 1, d);
                    saveStartDate(entry, dateStr);
                }, year, month, day);
        picker.setTitle(label + ": " + entry.title);
        picker.show();
    }

    private void saveStartDate(ListEntry entry, String dateStr) {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(this);
            switch (entry.kind) {
                case BOOK: {
                    SavedBook b = db.savedBookDao().getById(entry.id);
                    if (b != null) {
                        b.startDate = dateStr;
                        if ("PLANNING".equals(b.status) || "TBR".equals(b.status)) {
                            b.status = "READING";
                        }
                        db.savedBookDao().upsert(b);
                    }
                    break;
                }
                case MOVIE: {
                    if (entry.isShowTableMovie) {
                        int sid = 0;
                        try { sid = Integer.parseInt(entry.id); } catch (Exception ignored) {}
                        SavedShow s = db.showDao().getById(sid);
                        if (s != null) {
                            s.watchedDate   = dateStr; // use watchedDate as start date for shows table
                            s.isWatchlisted = false;
                            db.showDao().upsert(s);
                        }
                    } else {
                        SavedMovie m = db.movieDao().getById(entry.id);
                        if (m != null) {
                            m.firstWatchDate = dateStr;
                            m.isWatchlisted  = false;
                            db.movieDao().upsert(m);
                        }
                    }
                    break;
                }
                case SERIES: {
                    int sid = 0;
                    try { sid = Integer.parseInt(entry.id); } catch (Exception ignored) {}
                    SavedShow s = db.showDao().getById(sid);
                    if (s != null) {
                        s.watchedDate   = dateStr;
                        s.isWatchlisted = false;
                        db.showDao().upsert(s);
                    }
                    break;
                }
            }
            runOnUiThread(() -> showSeeChangesAlert(entry));
        }).start();
    }


    private void showSeeChangesAlert(ListEntry entry) {
        loadData(); // refresh list in background
        new AlertDialog.Builder(this)
                .setTitle("✓ Date saved!")
                .setMessage("\"" + entry.title + "\" has been updated.")
                .setPositiveButton("See Changes", (d, w) -> openDetail(entry))
                .setNegativeButton("Dismiss", (d, w) -> d.dismiss())
                .setCancelable(false)
                .show();
    }


    private void showDeleteDialog(ListEntry entry, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Remove from list?")
                .setMessage("\"" + entry.title + "\" will be removed from your list.")
                .setPositiveButton("Remove", (d, w) -> deleteEntry(entry))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteEntry(ListEntry entry) {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(this);
            switch (entry.kind) {
                case BOOK: {
                    SavedBook b = db.savedBookDao().getById(entry.id);
                    if (b != null) {
                        b.status = "";
                        db.savedBookDao().upsert(b);
                    }
                    break;
                }
                case MOVIE: {
                    if (entry.isShowTableMovie) {
                        int sid = 0;
                        try { sid = Integer.parseInt(entry.id); } catch (Exception ignored) {}
                        SavedShow s = db.showDao().getById(sid);
                        if (s != null) {
                            s.isWatchlisted = false;
                            db.showDao().upsert(s);
                        }
                    } else {
                        SavedMovie m = db.movieDao().getById(entry.id);
                        if (m != null) {
                            m.isWatchlisted = false;
                            db.movieDao().upsert(m);
                        }
                    }
                    break;
                }
                case SERIES: {
                    int sid = 0;
                    try { sid = Integer.parseInt(entry.id); } catch (Exception ignored) {}
                    SavedShow s = db.showDao().getById(sid);
                    if (s != null) {
                        s.isWatchlisted = false;
                        db.showDao().upsert(s);
                    }
                    break;
                }
            }
            runOnUiThread(() -> {
                Toast.makeText(this,
                        "\"" + entry.title + "\" removed from list.",
                        Toast.LENGTH_SHORT).show();
                loadData();
            });
        }).start();
    }


    private String buildThumbnailUrl(ListEntry entry) {
        if (entry.thumbnail == null || entry.thumbnail.isEmpty()) return "";
        switch (entry.kind) {
            case BOOK:
                return entry.thumbnail;
            case MOVIE:
            case SERIES:
                if (entry.thumbnail.startsWith("http")) return entry.thumbnail;
                return "https://image.tmdb.org/t/p/w185" + entry.thumbnail;
            default:
                return entry.thumbnail;
        }
    }

    private void openDetail(ListEntry entry) {
        switch (entry.kind) {
            case BOOK:   openBookDetail(entry);   break;
            case MOVIE:  openMovieDetail(entry);  break;
            case SERIES: openSeriesDetail(entry); break;
        }
    }

    private void openBookDetail(ListEntry entry) {
        new Thread(() -> {
            SavedBook b = AppDatabase.getDatabase(this).savedBookDao().getById(entry.id);
            if (b == null) return;
            BookModel book = new BookModel(b.title, b.author, b.thumbnail, b.description, b.genre);
            book.bookId = b.bookId;
            runOnUiThread(() -> {
                Intent i = new Intent(this, BookDetailsActivity.class);
                i.putExtra("book", book);
                startActivity(i);
            });
        }).start();
    }

    private void openMovieDetail(ListEntry entry) {
        if (entry.isShowTableMovie) {
            int sid = 0;
            try { sid = Integer.parseInt(entry.id); } catch (Exception ignored) {}
            Intent i = new Intent(this, ShowDetailsActivity.class);
            i.putExtra("tv_id", sid);
            startActivity(i);
            return;
        }
        new Thread(() -> {
            SavedMovie m = AppDatabase.getDatabase(this).movieDao().getById(entry.id);
            if (m == null) return;
            int mid = 0;
            try { mid = Integer.parseInt(m.movieId); } catch (Exception ignored) {}
            MovieModel movie = new MovieModel(mid, m.title, "", m.thumbnail, "");
            runOnUiThread(() -> {
                Intent i = new Intent(this, MovieDetailsActivity.class);
                i.putExtra("movie", movie);
                startActivity(i);
            });
        }).start();
    }

    private void openSeriesDetail(ListEntry entry) {
        int showId = 0;
        try { showId = Integer.parseInt(entry.id); } catch (Exception ignored) {}
        Intent i = new Intent(this, ShowDetailsActivity.class);
        i.putExtra("tv_id", showId);
        startActivity(i);
    }
}