package com.rr.myapplication.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.rr.myapplication.R;
import com.rr.myapplication.adapter.EpisodeAdapter;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.EpisodeDao;
import com.rr.myapplication.database.WatchedEpisode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SeasonActivity extends AppCompatActivity
        implements EpisodeAdapter.EpisodeCallback {

    private static final String DATE_FORMAT = "MMM dd, yyyy";
    private static final SimpleDateFormat SDF =
            new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());

    private ProgressBar  progressBar;
    private TextView     txtProgressLabel;
    private TextView     txtSeasonTitle;
    private TextView     btnSelectAll;
    private EditText     etStartDate;
    private EditText     etEndDate;
    private RecyclerView recycler;

    private EpisodeDao   episodeDao;
    private RequestQueue queue;

    private int    tvId;
    private int    seasonNumber;
    private int    episodeCount;
    private final java.util.Map<Integer, String> origEpisodeState = new java.util.HashMap<>();
    private String startDate = "";
    private String endDate   = "";

    private EpisodeAdapter adapter;
    private final List<EpisodeAdapter.EpisodeItem> items = new ArrayList<>();

    private static final String API_KEY = "80217f957628d332acc110add8c1f21c";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_season);

        tvId         = getIntent().getIntExtra("tv_id",         -1);
        seasonNumber = getIntent().getIntExtra("season_number",  1);
        episodeCount = getIntent().getIntExtra("episode_count",  0);

        episodeDao = AppDatabase.getDatabase(this).episodeDao();
        queue      = Volley.newRequestQueue(this);

        initViews();
        loadSeasonEpisodes();
    }

    private void initViews() {
        txtSeasonTitle   = findViewById(R.id.txtSeasonTitle);
        btnSelectAll     = findViewById(R.id.btnSelectAll);
        progressBar      = findViewById(R.id.progressBar);
        txtProgressLabel = findViewById(R.id.txtProgressLabel);
        etStartDate      = findViewById(R.id.etStartDate);
        etEndDate        = findViewById(R.id.etEndDate);
        recycler         = findViewById(R.id.recyclerEpisodes);

        txtSeasonTitle.setText("Season " + seasonNumber);

        findViewById(R.id.btnBack).setOnClickListener(v -> handleBackPress());
        btnSelectAll.setOnClickListener(v -> toggleSelectAll());
        etStartDate.setOnClickListener(v -> openStartDatePicker());
        etEndDate.setOnClickListener(v   -> openEndDatePicker());

        // Optional clear buttons — only wired if they exist in the layout
        View btnClearStart = findViewById(R.id.btnClearStart);
        View btnClearEnd   = findViewById(R.id.btnClearEnd);
        if (btnClearStart != null) {
            btnClearStart.setOnClickListener(v -> {
                startDate = "";
                etStartDate.setText("");
                setEpisodeDateInTemp(1, "");
                setEpisodeDateInItemsList(1, "", false);
                adapter.notifyDataSetChanged();
            });
        }
        if (btnClearEnd != null) {
            btnClearEnd.setOnClickListener(v -> {
                endDate = "";
                etEndDate.setText("");
                setEpisodeDateInTemp(episodeCount, "");
                setEpisodeDateInItemsList(episodeCount, "", false);
                adapter.notifyDataSetChanged();
            });
        }

        adapter = new EpisodeAdapter(items, this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
    }

    private void loadSeasonEpisodes() {
        String url = "https://api.themoviedb.org/3/tv/"
                + tvId + "/season/" + seasonNumber
                + "?api_key=" + API_KEY;

        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        JSONArray episodes = response.optJSONArray("episodes");

                        List<int[]>    epNums = new ArrayList<>();
                        List<String[]> epMeta = new ArrayList<>();

                        if (episodes != null) {
                            for (int i = 0; i < episodes.length(); i++) {
                                JSONObject ep = episodes.getJSONObject(i);
                                int    epNum  = ep.optInt("episode_number", i + 1);
                                String name   = ep.optString("name", "Episode " + epNum);
                                String air    = ep.optString("air_date", "");
                                epNums.add(new int[]{epNum});
                                epMeta.add(new String[]{name, air});
                            }
                        }

                        new Thread(() -> {
                            List<WatchedEpisode> dbRows =
                                    episodeDao.getWatchedForSeason(tvId, seasonNumber);

                            runOnUiThread(() -> {
                                items.clear();
                                for (int i = 0; i < epNums.size(); i++) {
                                    int    epNum = epNums.get(i)[0];
                                    String name  = epMeta.get(i)[0];
                                    String air   = epMeta.get(i)[1];

                                    WatchedEpisode tempEntry = findInTemp(epNum);
                                    WatchedEpisode dbEntry   = findInList(dbRows, epNum);

                                    EpisodeAdapter.EpisodeItem item = new EpisodeAdapter.EpisodeItem();
                                    item.episodeNumber = epNum;
                                    item.episodeName   = name;
                                    item.airDate       = air;

                                    if (tempEntry != null) {
                                        item.watched     = tempEntry.watched;
                                        item.watchedDate = tempEntry.watchedDate;
                                    } else if (dbEntry != null) {
                                        item.watched     = dbEntry.watched;
                                        item.watchedDate = dbEntry.watchedDate;
                                    } else {
                                        item.watched     = false;
                                        item.watchedDate = null;
                                    }

                                    items.add(item);
                                }

                                adapter.notifyDataSetChanged();
                                updateProgress();
                                updateSelectAllLabel();
                                syncHeaderDatesFromItems();
                            });
                        }).start();

                    } catch (Exception e) {
                        Toast.makeText(this, "Failed to load episodes", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show()
        );

        queue.add(req);
    }

    @Override
    public void onEpisodeChecked(EpisodeAdapter.EpisodeItem item, boolean checked) {
        item.watched = checked;

        if (!checked) {
            item.watchedDate = null;
            putInTemp(item);

            if (item.episodeNumber == 1) {
                startDate = "";
                etStartDate.setText("");
            }
            if (item.episodeNumber == episodeCount) {
                endDate = "";
                etEndDate.setText("");
            }

            updateProgress();
            updateSelectAllLabel();
            adapter.notifyDataSetChanged();
            return;
        }

        if (item.episodeNumber == 1) {
            openDatePicker(date -> {
                item.watchedDate = date;
                putInTemp(item);
                startDate = date;
                etStartDate.setText(date);
                updateProgress();
                updateSelectAllLabel();
                adapter.notifyDataSetChanged();
            });
            return;
        }

        if (item.episodeNumber == episodeCount) {
            openDatePicker(date -> {
                item.watchedDate = date;
                putInTemp(item);
                endDate = date;
                etEndDate.setText(date);
                updateProgress();
                updateSelectAllLabel();
                adapter.notifyDataSetChanged();
            });
            return;
        }

        item.watchedDate = "";
        putInTemp(item);
        updateProgress();
        updateSelectAllLabel();
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onEpisodeLongPress(EpisodeAdapter.EpisodeItem item) {
        Calendar today = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar sel = Calendar.getInstance();
                    sel.set(year, month, day);
                    item.watchedDate = SDF.format(sel.getTime());
                    item.watched     = true;
                    putInTemp(item);

                    if (item.episodeNumber == 1) {
                        startDate = item.watchedDate;
                        etStartDate.setText(startDate);
                    }
                    if (item.episodeNumber == episodeCount) {
                        endDate = item.watchedDate;
                        etEndDate.setText(endDate);
                    }

                    adapter.notifyDataSetChanged();
                    updateProgress();
                    updateSelectAllLabel();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));

        picker.getDatePicker().setMaxDate(today.getTimeInMillis());
        picker.setTitle("Watched date – " + item.episodeName);
        picker.show();
    }

    private void toggleSelectAll() {
        if (allWatched()) {
            for (EpisodeAdapter.EpisodeItem item : items) {
                item.watched     = false;
                item.watchedDate = null;
                putInTemp(item);
            }
            startDate = "";
            endDate   = "";
            etStartDate.setText("");
            etEndDate.setText("");
            adapter.notifyDataSetChanged();
            updateProgress();
            updateSelectAllLabel();
            Toast.makeText(this, "Season unmarked", Toast.LENGTH_SHORT).show();
            return;
        }
        openStartDatePickerForSelectAll();
    }

    private void openStartDatePickerForSelectAll() {
        Calendar today = Calendar.getInstance();
        new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(year, month, day);
                    startDate = SDF.format(cal.getTime());
                    etStartDate.setText(startDate);
                    openEndDatePickerForSelectAll();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void openEndDatePickerForSelectAll() {
        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(year, month, day);
                    endDate = SDF.format(cal.getTime());
                    etEndDate.setText(endDate);
                    markEntireSeasonWatched();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));

        if (!startDate.isEmpty()) {
            try {
                Date start = SDF.parse(startDate);
                if (start != null) picker.getDatePicker().setMinDate(start.getTime());
            } catch (Exception ignored) {}
        }
        picker.getDatePicker().setMaxDate(today.getTimeInMillis());
        picker.show();
    }

    private void markEntireSeasonWatched() {
        for (EpisodeAdapter.EpisodeItem item : items) {
            item.watched = true;
            if      (item.episodeNumber == 1)            item.watchedDate = startDate;
            else if (item.episodeNumber == episodeCount) item.watchedDate = endDate;
            else                                         item.watchedDate = "";
            putInTemp(item);
        }
        adapter.notifyDataSetChanged();
        updateProgress();
        updateSelectAllLabel();
        Toast.makeText(this, "Season marked as watched", Toast.LENGTH_SHORT).show();
    }

    private void openStartDatePicker() {
        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar sel = Calendar.getInstance();
                    sel.set(year, month, day);
                    startDate = SDF.format(sel.getTime());
                    etStartDate.setText(startDate);
                    setEpisodeDateInTemp(1, startDate);
                    setEpisodeDateInItemsList(1, startDate, true);
                    updateProgress();
                    updateSelectAllLabel();
                    adapter.notifyDataSetChanged();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));

        if (!endDate.isEmpty()) {
            try {
                Date end = SDF.parse(endDate);
                if (end != null) picker.getDatePicker().setMaxDate(end.getTime());
            } catch (Exception ignored) {}
        }
        picker.show();
    }

    private void openEndDatePicker() {
        if (startDate.isEmpty()) {
            openStartDateThenEndDatePicker();
            return;
        }

        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar sel = Calendar.getInstance();
                    sel.set(year, month, day);
                    endDate = SDF.format(sel.getTime());
                    etEndDate.setText(endDate);
                    markEntireSeasonWatched();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));

        picker.getDatePicker().setMaxDate(today.getTimeInMillis());
        try {
            Date start = SDF.parse(startDate);
            if (start != null) picker.getDatePicker().setMinDate(start.getTime());
        } catch (Exception ignored) {}
        picker.show();
    }

    private void openStartDateThenEndDatePicker() {
        Calendar today = Calendar.getInstance();
        new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(year, month, day);
                    startDate = SDF.format(cal.getTime());
                    etStartDate.setText(startDate);

                    DatePickerDialog endPicker = new DatePickerDialog(this,
                            (v2, y2, m2, d2) -> {
                                Calendar cal2 = Calendar.getInstance();
                                cal2.set(y2, m2, d2);
                                endDate = SDF.format(cal2.getTime());
                                etEndDate.setText(endDate);
                                markEntireSeasonWatched();
                            },
                            today.get(Calendar.YEAR),
                            today.get(Calendar.MONTH),
                            today.get(Calendar.DAY_OF_MONTH));

                    try {
                        Date start = SDF.parse(startDate);
                        if (start != null) endPicker.getDatePicker().setMinDate(start.getTime());
                    } catch (Exception ignored) {}
                    endPicker.getDatePicker().setMaxDate(today.getTimeInMillis());
                    endPicker.show();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)).show();
    }

    private interface DateCallback { void onDatePicked(String date); }

    private void openDatePicker(DateCallback callback) {
        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(year, month, day);
                    callback.onDatePicked(SDF.format(cal.getTime()));
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMaxDate(today.getTimeInMillis());
        picker.show();
    }

    private void putInTemp(EpisodeAdapter.EpisodeItem item) {
        List<WatchedEpisode> temp = ShowDetailsActivity.tempEpisodes;
        for (WatchedEpisode ep : temp) {
            if (ep.showId == tvId
                    && ep.seasonNumber == seasonNumber
                    && ep.episodeNumber == item.episodeNumber) {
                ep.watched     = item.watched;
                ep.watchedDate = item.watchedDate;
                ep.episodeName = item.episodeName;
                ep.airDate     = item.airDate;
                return;
            }
        }
        WatchedEpisode we = new WatchedEpisode();
        we.showId        = tvId;
        we.seasonNumber  = seasonNumber;
        we.episodeNumber = item.episodeNumber;
        we.episodeName   = item.episodeName;
        we.airDate       = item.airDate;
        we.watched       = item.watched;
        we.watchedDate   = item.watchedDate;
        temp.add(we);
    }

    private void setEpisodeDateInTemp(int epNumber, String date) {
        List<WatchedEpisode> temp = ShowDetailsActivity.tempEpisodes;
        for (WatchedEpisode ep : temp) {
            if (ep.showId == tvId
                    && ep.seasonNumber == seasonNumber
                    && ep.episodeNumber == epNumber) {
                ep.watchedDate = date;
                if (!date.isEmpty()) ep.watched = true;
                return;
            }
        }
        String epName  = "";
        String airDate = "";
        for (EpisodeAdapter.EpisodeItem item : items) {
            if (item.episodeNumber == epNumber) {
                epName  = item.episodeName != null ? item.episodeName : "";
                airDate = item.airDate     != null ? item.airDate     : "";
                break;
            }
        }
        WatchedEpisode we = new WatchedEpisode();
        we.showId        = tvId;
        we.seasonNumber  = seasonNumber;
        we.episodeNumber = epNumber;
        we.episodeName   = epName;
        we.airDate       = airDate;
        we.watched       = !date.isEmpty();
        we.watchedDate   = date;
        temp.add(we);
    }

    private void setEpisodeDateInItemsList(int epNumber, String date, boolean markWatched) {
        for (EpisodeAdapter.EpisodeItem item : items) {
            if (item.episodeNumber == epNumber) {
                item.watchedDate = date;
                if (markWatched && !date.isEmpty()) item.watched = true;
                break;
            }
        }
    }

    private WatchedEpisode findInTemp(int epNum) {
        for (WatchedEpisode ep : ShowDetailsActivity.tempEpisodes) {
            if (ep.showId == tvId
                    && ep.seasonNumber == seasonNumber
                    && ep.episodeNumber == epNum) {
                return ep;
            }
        }
        return null;
    }

    private WatchedEpisode findInList(List<WatchedEpisode> list, int epNum) {
        for (WatchedEpisode e : list) {
            if (e.episodeNumber == epNum) return e;
        }
        return null;
    }

    private void syncHeaderDatesFromItems() {
        for (EpisodeAdapter.EpisodeItem item : items) {
            if (item.episodeNumber == 1
                    && item.watched
                    && item.watchedDate != null
                    && !item.watchedDate.isEmpty()) {
                startDate = item.watchedDate;
                etStartDate.setText(startDate);
            }
            if (item.episodeNumber == episodeCount
                    && item.watched
                    && item.watchedDate != null
                    && !item.watchedDate.isEmpty()) {
                endDate = item.watchedDate;
                etEndDate.setText(endDate);
            }
        }
    }

    private void updateProgress() {
        int total   = items.size();
        int watched = 0;
        for (EpisodeAdapter.EpisodeItem item : items) {
            if (item.watched) watched++;
        }
        progressBar.setMax(Math.max(total, 1));
        progressBar.setProgress(watched);
        txtProgressLabel.setText(watched + "/" + total);
    }

    private boolean allWatched() {
        for (EpisodeAdapter.EpisodeItem item : items) {
            if (!item.watched) return false;
        }
        return !items.isEmpty();
    }

    private void updateSelectAllLabel() {
        btnSelectAll.setText(allWatched() ? "Deselect All" : "Select All");
    }
    private boolean hasChanges() {
        if (origEpisodeState.isEmpty()) return false;
        for (EpisodeAdapter.EpisodeItem item : items) {
            String orig = origEpisodeState.get(item.episodeNumber);
            String cur  = item.watched + ":" + (item.watchedDate != null ? item.watchedDate : "");
            if (!cur.equals(orig)) return true;
        }
        return false;
    }

    private void revertChanges() {
        for (EpisodeAdapter.EpisodeItem item : items) {
            String orig = origEpisodeState.get(item.episodeNumber);
            if (orig == null) continue;
            String[] parts = orig.split(":", 2);
            boolean wasWatched = Boolean.parseBoolean(parts[0]);
            String  wasDate    = parts.length > 1 ? parts[1] : "";
            item.watched     = wasWatched;
            item.watchedDate = wasDate;
            putInTemp(item);
        }
    }

    private void handleBackPress() {
        if (!hasChanges()) { finish(); return; }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Unsaved Changes")
                .setMessage("You have unsaved changes. What would you like to do?")
                .setPositiveButton("Save",  (d, w) -> finish())
                .setNegativeButton("Leave", (d, w) -> { revertChanges(); finish(); })
                .setNeutralButton("Cancel", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        handleBackPress();
    }

}