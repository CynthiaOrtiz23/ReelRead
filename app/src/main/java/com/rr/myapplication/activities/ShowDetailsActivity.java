package com.rr.myapplication.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.flexbox.FlexboxLayout;
import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.EpisodeDao;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.database.ShowDao;
import com.rr.myapplication.database.WatchedEpisode;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ShowDetailsActivity extends AppCompatActivity {

    private static final String DATE_FORMAT = "MMM dd, yyyy";
    private static final SimpleDateFormat SDF =
            new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());

    ImageView     btnBack, btnShowAdd, imgCover;
    TextView      txtTitle, txtDirector, txtYear, txtDescription;
    TextView      txtSeasons, txtEpisodes, txtShowRank;
    RatingBar     showRatingBar;
    EditText      etNote, etStartDate, etEndDate;
    LinearLayout  seasonContainer;
    FlexboxLayout layoutGenres, layoutActors, layoutProducers;
    TextView btnStatusWatchlist, btnStatusWatching, btnStatusFinished, btnStatusDropped;
    boolean isWatchlisted = false;
    boolean isDropped     = false;

    ShowDao      dao;
    EpisodeDao   episodeDao;
    RequestQueue queue;
    int          tvId     = -1;
    String       posterPath = "";
    String       API_KEY    = "80217f957628d332acc110add8c1f21c";

    String startDate = "";
    String endDate   = "";
    float   origRating      = 0f;
    String  origNote        = "";
    String  origStartDate   = "";
    String  origEndDate     = "";
    boolean origWatchlisted = false;
    boolean origDropped     = false;
    List<String> origEpisodeKeys = new ArrayList<>();

    boolean loadComplete = false;

    private final ArrayList<SeasonRow> seasonRows = new ArrayList<>();
    public static final ArrayList<WatchedEpisode> tempEpisodes = new ArrayList<>();

    private static class SeasonRow {
        int         seasonNumber;
        int         episodeCount;
        ProgressBar progressBar;
        TextView    txtProgress;
        CheckBox    checkBox;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_show_details);

        dao        = AppDatabase.getDatabase(this).showDao();
        episodeDao = AppDatabase.getDatabase(this).episodeDao();
        queue      = Volley.newRequestQueue(this);

        tvId = getIntent().getIntExtra("tv_id", -1);
        if (tvId <= 0) {
            Toast.makeText(this, "Show failed to load", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        tempEpisodes.clear();

        initViews();
        loadShowDetails();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAllSeasonProgress();
    }

    private void initViews() {
        btnBack         = findViewById(R.id.btnBack);
        btnShowAdd      = findViewById(R.id.btnAdd);
        imgCover        = findViewById(R.id.imgCover);
        txtTitle        = findViewById(R.id.txtTitle);
        txtDirector     = findViewById(R.id.txtDirector);
        txtYear         = findViewById(R.id.txtYear);
        txtDescription  = findViewById(R.id.txtDescription);
        txtSeasons      = findViewById(R.id.txtSeasons);
        txtEpisodes     = findViewById(R.id.txtEpisodes);
        txtShowRank     = findViewById(R.id.txtShowRank);
        showRatingBar   = findViewById(R.id.showRatingBar);
        etNote          = findViewById(R.id.etNote);
        etStartDate     = findViewById(R.id.etStartDate);
        etEndDate       = findViewById(R.id.etEndDate);
        seasonContainer = findViewById(R.id.seasonContainer);
        layoutGenres    = findViewById(R.id.layoutGenres);
        layoutActors    = findViewById(R.id.layoutActors);
        layoutProducers = findViewById(R.id.layoutProducers);
        btnStatusWatchlist = findViewById(R.id.btnStatusWatchlist);
        btnStatusWatching  = findViewById(R.id.btnStatusWatching);
        btnStatusFinished  = findViewById(R.id.btnStatusFinished);
        btnStatusDropped   = findViewById(R.id.btnStatusDropped);

        ImageView btnClearStart = findViewById(R.id.btnClearStart);
        ImageView btnClearEnd   = findViewById(R.id.btnClearEnd);

        txtShowRank.setText("0 / 10");

        btnBack.setOnClickListener(v -> handleBackPress());
        btnShowAdd.setOnClickListener(v -> saveShow());

        showRatingBar.setOnRatingBarChangeListener((bar, rating, fromUser) ->
                txtShowRank.setText(
                        (rating == Math.floor(rating) ? (int) rating : rating) + " / 10"));

        btnStatusWatchlist.setOnClickListener(v -> {
            if (!isWatchlisted) {
                if (!startDate.isEmpty()) {
                    Toast.makeText(this,
                            "Remove the start date before adding to watchlist.",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                isWatchlisted = true;
                refreshStatusUI();
            } else {
                showWatchlistActionDialog();
            }
        });

        btnStatusDropped.setOnClickListener(v -> {
            isDropped = !isDropped;
            refreshStatusUI();
        });

        btnClearStart.setOnClickListener(v -> {
            startDate = "";
            endDate   = "";
            etStartDate.setText("");
            etEndDate.setText("");
            refreshStatusUI();
        });

        btnClearEnd.setOnClickListener(v -> {
            endDate = "";
            etEndDate.setText("");
            refreshStatusUI();
        });

        etStartDate.setOnClickListener(v -> openStartDatePicker());
        etEndDate.setOnClickListener(v   -> openEndDatePicker());

        refreshStatusUI();
    }

    private boolean hasActualChanges() {
        if (!loadComplete) return false;

        if (showRatingBar.getRating() != origRating)       return true;
        if (!etNote.getText().toString().equals(origNote)) return true;
        if (!startDate.equals(origStartDate))              return true;
        if (!endDate.equals(origEndDate))                  return true;
        if (isWatchlisted != origWatchlisted)              return true;
        if (isDropped     != origDropped)                  return true;

        List<String> currentKeys = buildEpisodeKeys();
        if (currentKeys.size() != origEpisodeKeys.size()) return true;
        for (String key : currentKeys) {
            if (!origEpisodeKeys.contains(key)) return true;
        }
        return false;
    }

    private List<String> buildEpisodeKeys() {
        List<String> keys = new ArrayList<>();
        for (WatchedEpisode ep : tempEpisodes) {
            if (ep.watched) {
                keys.add(ep.showId + "|" + ep.seasonNumber + "|" + ep.episodeNumber);
            }
        }
        return keys;
    }

    private void snapshotOriginal() {
        origRating      = showRatingBar.getRating();
        origNote        = etNote.getText().toString();
        origStartDate   = startDate;
        origEndDate     = endDate;
        origWatchlisted = isWatchlisted;
        origDropped     = isDropped;
        origEpisodeKeys = buildEpisodeKeys();
        loadComplete    = true;
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    private void saveShow() {
        if (!hasActualChanges()) {
            Toast.makeText(this, "No changes made", Toast.LENGTH_SHORT).show();
            return;
        }

        // Require a start date if the user has added a rating or a note
        boolean hasRating = showRatingBar.getRating() > 0;
        boolean hasNote   = !etNote.getText().toString().trim().isEmpty();
        if ((hasRating || hasNote) && startDate.isEmpty()) {
            Toast.makeText(this, "Please add a start date before saving a rating or note", Toast.LENGTH_LONG).show();
            return;
        }

        SavedShow saved = new SavedShow();
        saved.showId        = tvId;
        saved.title         = txtTitle.getText().toString();
        saved.thumbnail     = posterPath;
        saved.type          = "SHOW";
        saved.note          = etNote.getText().toString();
        saved.rating        = showRatingBar.getRating();
        saved.watchedDate   = startDate;
        saved.rewatchedDate = endDate;
        saved.isWatchlisted = isWatchlisted;
        saved.isDropped     = isDropped;

        try {
            String s = txtSeasons.getText().toString().replaceAll("[^0-9]", "");
            String e = txtEpisodes.getText().toString().replaceAll("[^0-9]", "");
            saved.totalSeasons  = s.isEmpty() ? 0 : Integer.parseInt(s);
            saved.totalEpisodes = e.isEmpty() ? 0 : Integer.parseInt(e);
        } catch (Exception ignored) {}

        new Thread(() -> {
            for (WatchedEpisode ep : tempEpisodes) {
                if (ep.episodeNumber == 1 && ep.watched
                        && (ep.watchedDate == null || ep.watchedDate.isEmpty())) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "Season " + ep.seasonNumber + " Episode 1 requires a start date",
                            Toast.LENGTH_LONG).show());
                    return;
                }
                int total = getEpisodeCountForSeason(ep.seasonNumber);
                if (ep.episodeNumber == total && ep.watched
                        && (ep.watchedDate == null || ep.watchedDate.isEmpty())) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "Season " + ep.seasonNumber + " last episode requires a finish date",
                            Toast.LENGTH_LONG).show());
                    return;
                }
            }

            dao.upsert(saved);
            episodeDao.upsertAll(tempEpisodes);
            tempEpisodes.clear();

            runOnUiThread(() -> {
                Toast.makeText(this, "Show Saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        }).start();
    }

    private int getEpisodeCountForSeason(int seasonNumber) {
        for (SeasonRow row : seasonRows) {
            if (row.seasonNumber == seasonNumber) return row.episodeCount;
        }
        return 0;
    }


    private void loadShowDetails() {
        String url = "https://api.themoviedb.org/3/tv/" + tvId
                + "?api_key=" + API_KEY + "&append_to_response=credits";

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        txtTitle.setText(response.optString("name", "Unknown Show"));
                        txtDescription.setText(response.optString("overview", "No description."));
                        txtYear.setText(response.optString("first_air_date", ""));

                        int totalSeasons  = response.optInt("number_of_seasons",  0);
                        int totalEpisodes = response.optInt("number_of_episodes", 0);
                        txtSeasons.setText(String.valueOf(totalSeasons));
                        txtEpisodes.setText(String.valueOf(totalEpisodes));

                        // Genres
                        JSONArray genresArr = response.optJSONArray("genres");
                        layoutGenres.removeAllViews();
                        if (genresArr != null) {
                            for (int i = 0; i < genresArr.length(); i++) {
                                JSONObject g = genresArr.getJSONObject(i);
                                View chip = getLayoutInflater()
                                        .inflate(R.layout.chip_item, layoutGenres, false);
                                ((TextView) chip.findViewById(R.id.chipItem))
                                        .setText(g.optString("name", "Unknown"));
                                layoutGenres.addView(chip);
                            }
                        }

                        // Poster
                        String poster = response.optString("poster_path", "");
                        if (!poster.isEmpty()) {
                            posterPath = poster;
                            Glide.with(this)
                                    .load("https://image.tmdb.org/t/p/w500" + poster)
                                    .placeholder(R.drawable.ic_launcher_background)
                                    .into(imgCover);
                        }

                        // Credits
                        JSONObject credits = response.optJSONObject("credits");
                        if (credits != null) {
                            JSONArray crew = credits.optJSONArray("crew");
                            String director = "Unknown";
                            if (crew != null) {
                                for (int i = 0; i < crew.length(); i++) {
                                    JSONObject m = crew.getJSONObject(i);
                                    if ("Director".equalsIgnoreCase(m.optString("job"))) {
                                        director = m.optString("name", "Unknown");
                                        break;
                                    }
                                }
                            }
                            txtDirector.setText(director);

                            JSONArray cast = credits.optJSONArray("cast");
                            layoutActors.removeAllViews();
                            if (cast != null) {
                                int limit = Math.min(cast.length(), 8);
                                for (int i = 0; i < limit; i++) {
                                    JSONObject actor = cast.getJSONObject(i);
                                    View chip = getLayoutInflater()
                                            .inflate(R.layout.chip_item, layoutActors, false);
                                    ((TextView) chip.findViewById(R.id.chipItem))
                                            .setText(actor.optString("name", "Unknown"));
                                    layoutActors.addView(chip);
                                }
                            }

                            layoutProducers.removeAllViews();
                            if (crew != null) {
                                for (int i = 0; i < crew.length(); i++) {
                                    JSONObject m = crew.getJSONObject(i);
                                    String job = m.optString("job");
                                    if ("Producer".equalsIgnoreCase(job)
                                            || "Executive Producer".equalsIgnoreCase(job)) {
                                        View chip = getLayoutInflater()
                                                .inflate(R.layout.chip_item, layoutProducers, false);
                                        ((TextView) chip.findViewById(R.id.chipItem))
                                                .setText(m.optString("name", "Unknown"));
                                        layoutProducers.addView(chip);
                                    }
                                }
                            }
                        }

                        // Seasons
                        JSONArray seasons = response.optJSONArray("seasons");
                        seasonContainer.removeAllViews();
                        seasonRows.clear();
                        if (seasons != null) {
                            for (int i = 0; i < seasons.length(); i++) {
                                JSONObject s  = seasons.getJSONObject(i);
                                int seasonNum = s.optInt("season_number", 0);
                                int epCount   = s.optInt("episode_count",  0);
                                if (seasonNum == 0) continue;
                                addSeasonView(seasonNum, epCount);
                            }
                        }

                        new Thread(() -> {
                            SavedShow existing = dao.getById(tvId);

                            List<WatchedEpisode> savedEpisodes =
                                    episodeDao.getEpisodesForShow(tvId);
                            if (savedEpisodes != null) {
                                for (WatchedEpisode ep : savedEpisodes) {
                                    boolean alreadyInTemp = false;
                                    for (WatchedEpisode t : tempEpisodes) {
                                        if (t.showId == ep.showId
                                                && t.seasonNumber == ep.seasonNumber
                                                && t.episodeNumber == ep.episodeNumber) {
                                            alreadyInTemp = true;
                                            break;
                                        }
                                    }
                                    if (!alreadyInTemp) tempEpisodes.add(ep);
                                }
                            }

                            runOnUiThread(() -> {
                                if (existing != null) {
                                    showRatingBar.setRating(existing.rating);
                                    txtShowRank.setText(
                                            (existing.rating == Math.floor(existing.rating)
                                                    ? (int) existing.rating : existing.rating) + " / 10");
                                    if (existing.note != null) etNote.setText(existing.note);

                                    startDate = existing.watchedDate   != null ? existing.watchedDate   : "";
                                    endDate   = existing.rewatchedDate != null ? existing.rewatchedDate : "";
                                    if (!startDate.isEmpty()) etStartDate.setText(startDate);
                                    if (!endDate.isEmpty())   etEndDate.setText(endDate);

                                    isWatchlisted = existing.isWatchlisted;
                                    isDropped     = existing.isDropped;
                                }
                                refreshStatusUI();
                                refreshAllSeasonProgress();

                                snapshotOriginal();
                            });
                        }).start();

                    } catch (Exception e) {
                        Log.e("SHOW_DETAILS", "Parse error", e);
                        Toast.makeText(this, "Failed to load show details", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show()
        );

        queue.add(request);
    }


    private void addSeasonView(int seasonNumber, int episodeCount) {
        View view = getLayoutInflater()
                .inflate(R.layout.item_season, seasonContainer, false);

        TextView    txtSeason   = view.findViewById(R.id.txtSeason);
        TextView    txtProgress = view.findViewById(R.id.txtProgress);
        ProgressBar progressBar = view.findViewById(R.id.seasonProgressBar);
        CheckBox    checkBox    = view.findViewById(R.id.checkboxSeason);

        txtSeason.setText("Season " + seasonNumber);
        progressBar.setMax(episodeCount);

        SeasonRow row = new SeasonRow();
        row.seasonNumber = seasonNumber;
        row.episodeCount = episodeCount;
        row.progressBar  = progressBar;
        row.txtProgress  = txtProgress;
        row.checkBox     = checkBox;
        seasonRows.add(row);

        attachCheckboxListener(row);

        view.setOnClickListener(v -> {
            Intent intent = new Intent(this, SeasonActivity.class);
            intent.putExtra("tv_id",         tvId);
            intent.putExtra("season_number", seasonNumber);
            intent.putExtra("episode_count", episodeCount);
            startActivity(intent);
        });

        seasonContainer.addView(view);
    }

    private void attachCheckboxListener(SeasonRow row) {
        row.checkBox.setOnCheckedChangeListener(null);
        row.checkBox.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isChecked) {
                pickSeasonDates(row.seasonNumber, row.episodeCount, (start, end) -> {
                    for (int ep = 1; ep <= row.episodeCount; ep++) {
                        String date = (ep == 1) ? start
                                : (ep == row.episodeCount) ? end
                                : "";
                        updateTempEpisode(row.seasonNumber, ep, true, date);
                    }
                    row.progressBar.setProgress(row.episodeCount);
                    row.txtProgress.setText(row.episodeCount + "/" + row.episodeCount);
                    Toast.makeText(this,
                            "Start date set on Episode 1\nFinish date set on Episode " + row.episodeCount,
                            Toast.LENGTH_LONG).show();
                });
            } else {
                for (int ep = 1; ep <= row.episodeCount; ep++) {
                    updateTempEpisode(row.seasonNumber, ep, false, "");
                }
                row.progressBar.setProgress(0);
                row.txtProgress.setText("0/" + row.episodeCount);
                Toast.makeText(this, "Season progress cleared", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void refreshAllSeasonProgress() {
        if (seasonRows.isEmpty()) return;
        for (SeasonRow row : seasonRows) {
            int watched = 0;
            for (WatchedEpisode ep : tempEpisodes) {
                if (ep.showId == tvId
                        && ep.seasonNumber == row.seasonNumber
                        && ep.watched) {
                    watched++;
                }
            }
            final int finalWatched = watched;
            row.progressBar.setProgress(finalWatched);
            row.txtProgress.setText(finalWatched + "/" + row.episodeCount);
            row.checkBox.setOnCheckedChangeListener(null);
            row.checkBox.setChecked(finalWatched == row.episodeCount && row.episodeCount > 0);
            attachCheckboxListener(row);
        }
    }

    // ── Date pickers ──────────────────────────────────────────────────────────

    private void openStartDatePicker() {
        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar sel = Calendar.getInstance();
                    sel.set(year, month, day);
                    startDate = SDF.format(sel.getTime());
                    etStartDate.setText(startDate);
                    refreshStatusUI();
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
        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar sel = Calendar.getInstance();
                    sel.set(year, month, day);
                    endDate = SDF.format(sel.getTime());
                    etEndDate.setText(endDate);
                    refreshStatusUI();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));

        picker.getDatePicker().setMaxDate(today.getTimeInMillis());
        if (!startDate.isEmpty()) {
            try {
                Date start = SDF.parse(startDate);
                if (start != null) picker.getDatePicker().setMinDate(start.getTime());
            } catch (Exception ignored) {}
        }
        picker.show();
    }

    private interface SeasonDateCallback {
        void onDatesPicked(String startDate, String endDate);
    }

    private void pickSeasonDates(int seasonNumber, int episodeCount,
                                 SeasonDateCallback callback) {
        Calendar today = Calendar.getInstance();
        DatePickerDialog startPicker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar startCal = Calendar.getInstance();
                    startCal.set(year, month, day);
                    String start = SDF.format(startCal.getTime());

                    DatePickerDialog endPicker = new DatePickerDialog(this,
                            (v2, y2, m2, d2) -> {
                                Calendar endCal = Calendar.getInstance();
                                endCal.set(y2, m2, d2);
                                callback.onDatesPicked(start, SDF.format(endCal.getTime()));
                            },
                            today.get(Calendar.YEAR),
                            today.get(Calendar.MONTH),
                            today.get(Calendar.DAY_OF_MONTH));

                    endPicker.getDatePicker().setMinDate(startCal.getTimeInMillis());
                    endPicker.show();
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));

        startPicker.show();
    }

    private void updateTempEpisode(int season, int episode,
                                   boolean watched, String watchedDate) {
        for (WatchedEpisode ep : tempEpisodes) {
            if (ep.showId == tvId
                    && ep.seasonNumber == season
                    && ep.episodeNumber == episode) {
                ep.watched     = watched;
                ep.watchedDate = watchedDate;
                return;
            }
        }
        WatchedEpisode ep = new WatchedEpisode();
        ep.showId        = tvId;
        ep.seasonNumber  = season;
        ep.episodeNumber = episode;
        ep.watched       = watched;
        ep.watchedDate   = watchedDate;
        tempEpisodes.add(ep);
    }

    private void setStatus(String status) {
        btnStatusWatchlist.setBackgroundResource(R.drawable.bg_filter_unselected);
        btnStatusWatchlist.setTextColor(0xFF3E3630);
        btnStatusDropped.setBackgroundResource(R.drawable.bg_filter_unselected);
        btnStatusDropped.setTextColor(0xFF3E3630);
        btnStatusWatching.setBackgroundResource(R.drawable.bg_filter_unselected);
        btnStatusWatching.setTextColor(0xFF3E3630);
        btnStatusFinished.setBackgroundResource(R.drawable.bg_filter_unselected);
        btnStatusFinished.setTextColor(0xFF3E3630);

        TextView selected = status.equals("WATCHLIST") ? btnStatusWatchlist
                : status.equals("WATCHING")  ? btnStatusWatching
                : status.equals("FINISHED")  ? btnStatusFinished
                : btnStatusDropped;
        selected.setBackgroundResource(R.drawable.bg_filter_selected);
        selected.setTextColor(0xFFFFFFFF);

        syncButtonLocks();
    }

    private void syncButtonLocks() {
        boolean hasStart = !startDate.isEmpty();
        boolean hasEnd   = !endDate.isEmpty();

        btnStatusWatching.setClickable(hasStart);
        btnStatusWatching.setFocusable(hasStart);
        btnStatusWatching.setAlpha(hasStart ? 1f : 0.35f);
        btnStatusWatching.setOnClickListener(hasStart ? v -> setStatus("WATCHING") : null);

        btnStatusFinished.setClickable(hasStart && hasEnd);
        btnStatusFinished.setFocusable(hasStart && hasEnd);
        btnStatusFinished.setAlpha(hasStart && hasEnd ? 1f : 0.35f);
        btnStatusFinished.setOnClickListener(hasStart && hasEnd ? v -> setStatus("FINISHED") : null);
    }

    private void refreshStatusUI() {
        if (!startDate.isEmpty() && isWatchlisted) isWatchlisted = false;

        boolean isWatching = !startDate.isEmpty() && endDate.isEmpty() && !isDropped;
        boolean isFinished = !startDate.isEmpty() && !endDate.isEmpty();

        applyStatusButton(btnStatusWatchlist, isWatchlisted, true);
        applyStatusButton(btnStatusDropped,   isDropped,     true);
        applyStatusButton(btnStatusWatching,  isWatching,    !startDate.isEmpty());
        applyStatusButton(btnStatusFinished,  isFinished,    !startDate.isEmpty() && !endDate.isEmpty());

        syncButtonLocks();
    }

    private void applyStatusButton(TextView btn, boolean active, boolean clickable) {
        btn.setClickable(clickable);
        btn.setFocusable(clickable);
        if (active) {
            btn.setBackgroundResource(R.drawable.bg_filter_selected);
            btn.setTextColor(0xFFFFFFFF);
            btn.setAlpha(1f);
        } else {
            btn.setBackgroundResource(R.drawable.bg_filter_unselected);
            btn.setTextColor(0xFF3E3630);
            btn.setAlpha(clickable ? 1f : 0.35f);
        }
    }

    private void showWatchlistActionDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(txtTitle != null ? txtTitle.getText().toString() : "Show")
                .setItems(new String[]{"Start Watching (pick date)", "Remove from Watchlist"}, (d, which) -> {
                    if (which == 1) {
                        isWatchlisted = false;
                        refreshStatusUI();
                        return;
                    }
                    openStartDatePicker();
                })
                .show();
    }

    // ── Back ──────────────────────────────────────────────────────────────────
    private void handleBackPress() {
        if (!hasActualChanges()) { finish(); return; }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Unsaved Changes")
                .setMessage("Do you want to save before leaving?")
                .setPositiveButton("Save",  (d, w) -> saveShow())
                .setNegativeButton("Leave", (d, w) -> finish())
                .setNeutralButton("Cancel", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        handleBackPress();
    }
}