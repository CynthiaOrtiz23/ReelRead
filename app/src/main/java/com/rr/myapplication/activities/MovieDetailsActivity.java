package com.rr.myapplication.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.google.android.flexbox.FlexboxLayout;
import org.json.JSONObject;

import com.bumptech.glide.Glide;
import com.rr.myapplication.R;
import com.rr.myapplication.adapter.WatchHistoryAdapter;
import com.rr.myapplication.database.MovieDao;
import com.rr.myapplication.database.MovieHistoryDao;
import com.rr.myapplication.database.MovieWatchHistory;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.model.WatchHistoryModel;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.model.MovieModel;

import android.widget.Button;
import android.widget.ImageButton;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.Dialog;
import android.widget.CheckBox;

import org.json.JSONArray;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MovieDetailsActivity extends AppCompatActivity {

    ImageView btnBack, btnMovieAdd, imgPoster;
    TextView txtTitle, txtYear, txtDescription;
    RatingBar movieRatingBar;
    EditText etNote;
    CardView cardWatched, cardRewatch, cardWatchlist, cardHistory;
    MovieModel movie;
    String watchedDate = "";
    String movieAPI = "80217f957628d332acc110add8c1f21c";
    CheckBox checkWatched;
    TextView txtWatchedDate;

    FlexboxLayout layoutGenres, layoutActors, layoutProducers;

    TextView txtDirector, txtDuration;
    ArrayList<WatchHistoryModel> watchedHistory = new ArrayList<>();
    boolean isWatchlisted = false;
    boolean existedInDb = false;
    private float    origRating      = 0f;
    private String   origNote        = "";
    private boolean  origWatchlisted = false;
    private int      origHistorySize = 0;

    private static final String DATE_FORMAT = "MMM dd, yyyy";
    private static final SimpleDateFormat SDF =
            new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_details);

        checkWatched = findViewById(R.id.checkWatched);
        cardWatchlist = findViewById(R.id.cardWatchlist);
        cardRewatch = findViewById(R.id.cardRewatch);
        cardHistory = findViewById(R.id.cardHistory);
        txtWatchedDate = findViewById(R.id.txtWatchedDate);

        cardRewatch.setEnabled(false);
        cardRewatch.setAlpha(0.4f);

        initViews();
        loadMovie();
        updateWatchlistUI();
        setupClicks();
    }


    private void initViews() {

        btnBack        = findViewById(R.id.btnBack);
        btnMovieAdd    = findViewById(R.id.btnMovieAdd);
        imgPoster      = findViewById(R.id.imgPoster);
        txtTitle       = findViewById(R.id.txtTitle);
        txtYear        = findViewById(R.id.txtYear);
        txtDescription = findViewById(R.id.txtDescription);
        movieRatingBar = findViewById(R.id.movieRatingBar);
        etNote         = findViewById(R.id.etNote);
        cardWatched    = findViewById(R.id.cardWatched);
        cardRewatch    = findViewById(R.id.cardRewatch);
        layoutGenres   = findViewById(R.id.layoutGenres);
        txtDirector    = findViewById(R.id.txtDirector);
        txtDuration    = findViewById(R.id.txtDuration);
        layoutActors   = findViewById(R.id.layoutActors);
        layoutProducers= findViewById(R.id.layoutProducers);

        btnBack.setOnClickListener(v -> handleBackPress());

        TextView txtRating = findViewById(R.id.txtRating);
        txtRating.setText("0 / 10");
        movieRatingBar.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            String display = (rating == Math.floor(rating))
                    ? ((int) rating) + " / 10"
                    : rating + " / 10";
            txtRating.setText(display);
        });

        attachWatchedListener();

        // ── Watchlist card ────────────────────────────────────────────────────
        cardWatchlist.setOnClickListener(v -> {
            if (!isWatchlisted) {
                isWatchlisted = true;
                updateWatchlistUI();
            } else {
                showWatchlistActionDialog();
            }
        });

        // ── Rewatch card ──────────────────────────────────────────────────────
        cardRewatch.setOnClickListener(v -> {
            if (watchedHistory.isEmpty()) return;

            String minDateStr = watchedHistory.get(0).getDate();

            openDatePicker(minDateStr, date -> {
                watchedHistory.add(new WatchHistoryModel(date, true));
                sortHistory();
                refreshWatchState();
            });
        });

        cardHistory.setOnClickListener(v -> openWatchHistoryDialog());
    }


    private void loadMovie() {

        movie = (MovieModel) getIntent().getSerializableExtra("movie");
        if (movie == null) return;

        txtTitle.setText(movie.title);
        txtDescription.setText(movie.overview);
        txtYear.setText(movie.releaseDate);

        Glide.with(this)
                .load("https://image.tmdb.org/t/p/w500" + movie.posterPath)
                .into(imgPoster);

        layoutGenres.removeAllViews();
        layoutActors.removeAllViews();
        layoutProducers.removeAllViews();

        addGenreCapsules(movie.genres);

        txtDirector.setText("Loading...");
        txtDuration.setText("Loading...");

        fetchMovieExtraDetails();

        MovieHistoryDao historyDao = AppDatabase.getDatabase(this).movieHistoryDao();
        watchedHistory.clear();
        List<MovieWatchHistory> dbList = historyDao.getHistory(String.valueOf(movie.movieId));
        if (dbList != null) {
            for (MovieWatchHistory e : dbList) {
                watchedHistory.add(new WatchHistoryModel(e.date, e.rewatch));
            }
        }
        sortHistory();
        refreshWatchState();


        MovieDao movieDao = AppDatabase.getDatabase(this).movieDao();
        SavedMovie savedMovie = movieDao.getById(String.valueOf(movie.movieId));

        if (savedMovie != null) {
            existedInDb = true;

            origRating      = savedMovie.rating;
            origNote        = savedMovie.note != null ? savedMovie.note : "";
            origWatchlisted = savedMovie.isWatchlisted;
            origHistorySize = watchedHistory.size();

            movieRatingBar.setRating(savedMovie.rating);
            TextView txtRating = findViewById(R.id.txtRating);
            float rating = savedMovie.rating;
            String display = (rating == Math.floor(rating))
                    ? ((int) rating) + " / 10"
                    : rating + " / 10";
            txtRating.setText(display);

            etNote.setText(savedMovie.note);

            checkWatched.setOnCheckedChangeListener(null);
            checkWatched.setChecked("WATCHED".equals(savedMovie.status));
            attachWatchedListener();

            isWatchlisted = savedMovie.isWatchlisted;
            updateWatchlistUI();

            if (watchedHistory.isEmpty()) {
                cardRewatch.setEnabled(false);
                cardRewatch.setAlpha(0.4f);
                txtWatchedDate.setText("Add date");
            } else {
                txtWatchedDate.setText(watchedHistory.get(0).getDate());
                cardRewatch.setEnabled(true);
                cardRewatch.setAlpha(1f);
            }
        }
    }

    private void setupClicks() {
        btnMovieAdd.setOnClickListener(v -> {
            if (movie == null) return;

            if (!hasChanges()) {
                Toast.makeText(this, "No changes made", Toast.LENGTH_SHORT).show();
                return;
            }

            String id = String.valueOf(movie.movieId);

            boolean hasWatchData = !watchedHistory.isEmpty();
            boolean hasRating    = movieRatingBar.getRating() > 0;
            boolean hasNote      = !etNote.getText().toString().trim().isEmpty();

            if ((hasRating || hasNote) && !hasWatchData) {
                Toast.makeText(this, "Please add a watch date before saving a rating or note", Toast.LENGTH_LONG).show();
                return;
            }

            if (!isWatchlisted && !hasWatchData && !hasRating && !hasNote) {
                new Thread(() -> {
                    if (existedInDb) {
                        AppDatabase.getDatabase(this).movieDao().deleteById(id);
                        AppDatabase.getDatabase(this).movieHistoryDao().deleteAll(id);
                    }
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Removed from library", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }).start();
                return;
            }

            SavedMovie entity    = new SavedMovie();
            entity.movieId       = id;
            entity.title         = movie.title;
            entity.thumbnail     = movie.posterPath;
            entity.rating        = movieRatingBar.getRating();
            entity.note          = etNote.getText().toString();
            entity.isWatchlisted = isWatchlisted;

            if (hasWatchData) {
                entity.firstWatchDate = watchedHistory.get(0).getDate();
                entity.lastWatchDate  = watchedHistory.get(watchedHistory.size() - 1).getDate();
                entity.watchCount     = watchedHistory.size();
                entity.status         = "WATCHED";
            } else {
                entity.firstWatchDate = "";
                entity.lastWatchDate  = "";
                entity.watchCount     = 0;
                entity.status         = "NOT_WATCHED";
            }

            List<WatchHistoryModel> historyCopy = new ArrayList<>(watchedHistory);

            new Thread(() -> {
                MovieDao        movieDao   = AppDatabase.getDatabase(this).movieDao();
                MovieHistoryDao historyDao = AppDatabase.getDatabase(this).movieHistoryDao();

                movieDao.upsert(entity);
                historyDao.deleteAll(id);
                for (WatchHistoryModel h : historyCopy) {
                    MovieWatchHistory e = new MovieWatchHistory();
                    e.movieId = id;
                    e.date    = h.getDate();
                    e.rewatch = h.isRewatch();
                    historyDao.insert(e);
                }

                runOnUiThread(() -> {
                    Toast.makeText(this, "Saved successfully", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }).start();
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Date picker helper
    // ─────────────────────────────────────────────────────────────────────────
    private interface DateCallback {
        void onDateSelected(String date);
    }

    private void openDatePicker(String minDateStr, DateCallback callback) {

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 23);
        today.set(Calendar.MINUTE, 59);
        today.set(Calendar.SECOND, 59);

        Calendar minCal = null;
        if (minDateStr != null && !minDateStr.isEmpty()) {
            try {
                Date minDate = SDF.parse(minDateStr);
                if (minDate != null) {
                    minCal = Calendar.getInstance();
                    minCal.setTime(minDate);
                }
            } catch (ParseException ignored) { }
        }

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, dayOfMonth);
                    callback.onDateSelected(SDF.format(selected.getTime()));
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)
        );

        picker.getDatePicker().setMaxDate(today.getTimeInMillis());
        if (minCal != null) {
            picker.getDatePicker().setMinDate(minCal.getTimeInMillis());
        }
        picker.show();
    }

    private void openWatchHistoryDialog() {

        Dialog dialog = new Dialog(this, R.style.WatchHistoryDialogStyle);
        dialog.setContentView(R.layout.dialog_watch_history);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(android.view.Gravity.BOTTOM);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().getAttributes().windowAnimations = R.style.DialogSlideAnim;
        }

        RecyclerView recyclerHistory  = dialog.findViewById(R.id.recyclerHistory);
        TextView     txtHistoryCount  = dialog.findViewById(R.id.txtHistoryCount);
        ImageButton  btnClose         = dialog.findViewById(R.id.btnClose);
        Button       btnAddDate       = dialog.findViewById(R.id.btnAddDate);

        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));

        final WatchHistoryAdapter[] adapter = new WatchHistoryAdapter[1];

        adapter[0] = new WatchHistoryAdapter(
                watchedHistory,

                // ── DELETE ────────────────────────────────────────────────────
                position -> {
                    WatchHistoryModel item = watchedHistory.get(position);
                    boolean isDeletingFirstWatch = !item.isRewatch();

                    String message = isDeletingFirstWatch
                            ? "Deleting the first watch date will also remove all rewatch entries. Continue?"
                            : "Remove this rewatch entry?";

                    new AlertDialog.Builder(this)
                            .setTitle("Delete Entry")
                            .setMessage(message)
                            .setPositiveButton("Delete", (d, w) -> {
                                if (isDeletingFirstWatch) {
                                    watchedHistory.clear();
                                    adapter[0].notifyDataSetChanged();
                                } else {
                                    watchedHistory.remove(position);
                                    adapter[0].notifyItemRemoved(position);
                                    adapter[0].notifyItemRangeChanged(position, watchedHistory.size());
                                }
                                updateHistoryCount(txtHistoryCount);
                                refreshWatchState();
                                if (watchedHistory.isEmpty()) dialog.dismiss();
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                },

                // ── EDIT ──────────────────────────────────────────────────────
                position -> {
                    WatchHistoryModel item = watchedHistory.get(position);

                    String minDate = item.isRewatch() && !watchedHistory.isEmpty()
                            ? watchedHistory.get(0).getDate()
                            : null;

                    openDatePicker(minDate, newDate -> {
                        if (item.isRewatch() && isDateBefore(newDate, watchedHistory.get(0).getDate())) {
                            Toast.makeText(this,
                                    "Rewatch date cannot be before the first watch date.",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        item.setDate(newDate);
                        sortHistory();
                        adapter[0].notifyDataSetChanged();
                        updateHistoryCount(txtHistoryCount);
                        refreshWatchState();
                    });
                }
        );

        recyclerHistory.setAdapter(adapter[0]);
        updateHistoryCount(txtHistoryCount);

        btnClose.setOnClickListener(v -> dialog.dismiss());

        btnAddDate.setOnClickListener(v -> {
            if (watchedHistory.isEmpty()) {
                Toast.makeText(this,
                        "Log a first watch date before adding a rewatch.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String minDate = watchedHistory.get(0).getDate();

            openDatePicker(minDate, date -> {
                new AlertDialog.Builder(this)
                        .setTitle("Add Watch Date")
                        .setMessage("Log \"" + date + "\" as a watch entry?")
                        .setPositiveButton("Add", (d, w) -> {
                            watchedHistory.add(new WatchHistoryModel(date, true));
                            sortHistory();
                            adapter[0].notifyDataSetChanged();
                            recyclerHistory.scrollToPosition(watchedHistory.size() - 1);
                            updateHistoryCount(txtHistoryCount);
                            refreshWatchState();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        });

        dialog.show();
    }

    private void sortHistory() {
        Collections.sort(watchedHistory, (a, b) -> {
            if (!a.isRewatch() && b.isRewatch()) return -1;
            if (a.isRewatch() && !b.isRewatch()) return 1;
            try {
                Date da = SDF.parse(a.getDate());
                Date db = SDF.parse(b.getDate());
                if (da != null && db != null) return da.compareTo(db);
            } catch (ParseException ignored) { }
            return 0;
        });
    }

    private boolean isDateBefore(String dateA, String dateB) {
        try {
            Date a = SDF.parse(dateA);
            Date b = SDF.parse(dateB);
            if (a != null && b != null) return a.before(b);
        } catch (ParseException ignored) { }
        return false;
    }

    private void updateHistoryCount(TextView label) {
        int n = watchedHistory.size();
        label.setText(n + (n == 1 ? " time watched" : " times watched"));
    }

    private void refreshWatchState() {
        if (watchedHistory.isEmpty()) {
            watchedDate = "";
            checkWatched.setOnCheckedChangeListener(null);
            checkWatched.setChecked(false);
            attachWatchedListener();
            txtWatchedDate.setText("Add date");
            cardRewatch.setEnabled(false);
            cardRewatch.setAlpha(0.4f);
            return;
        }

        watchedDate = watchedHistory.get(0).getDate();
        txtWatchedDate.setText(watchedDate);
        checkWatched.setOnCheckedChangeListener(null);
        checkWatched.setChecked(true);
        attachWatchedListener();
        cardRewatch.setEnabled(true);
        cardRewatch.setAlpha(1f);
    }


    private void attachWatchedListener() {
        checkWatched.setOnCheckedChangeListener((btn, isChecked) -> {

            if (isChecked) {
                checkWatched.setOnCheckedChangeListener(null);

                if (watchedHistory.isEmpty()) {
                    openDatePicker(null, date -> {
                        watchedDate = date;
                        txtWatchedDate.setText(date);
                        watchedHistory.clear();
                        watchedHistory.add(new WatchHistoryModel(date, false));
                        checkWatched.setChecked(true);
                        attachWatchedListener();
                        cardRewatch.setEnabled(true);
                        cardRewatch.setAlpha(1f);
                        if (isWatchlisted) {
                            isWatchlisted = false;
                            updateWatchlistUI();
                        }
                    });
                    checkWatched.setChecked(false);
                    attachWatchedListener();
                } else {
                    checkWatched.setChecked(true);
                    attachWatchedListener();
                }

            } else {
                checkWatched.setOnCheckedChangeListener(null);
                checkWatched.setChecked(false);

                int rewatchCount = watchedHistory.size() - 1;
                String msg = rewatchCount > 0
                        ? "Unchecking will remove the watch date and all " + rewatchCount
                        + " rewatch entr" + (rewatchCount == 1 ? "y" : "ies") + ". Continue?"
                        : "Remove the watch date?";

                new AlertDialog.Builder(btn.getContext())
                        .setTitle("Remove Watch Date")
                        .setMessage(msg)
                        .setPositiveButton("Remove", (d, w) -> {
                            txtWatchedDate.setText("Add date");
                            watchedHistory.clear();
                            watchedDate = "";
                            cardRewatch.setEnabled(false);
                            cardRewatch.setAlpha(0.4f);
                            attachWatchedListener();
                        })
                        .setNegativeButton("Cancel", (d, w) -> {
                            checkWatched.setChecked(true);
                            attachWatchedListener();
                        })
                        .setCancelable(false)
                        .show();
            }
        });
    }

    private void showWatchlistActionDialog() {
        new AlertDialog.Builder(this)
                .setTitle(movie != null ? movie.title : "Movie")
                .setItems(new String[]{"Mark as Watched", "Remove from Watchlist"}, (d, which) -> {

                    if (which == 1) {
                        // Remove from watchlist
                        isWatchlisted = false;
                        updateWatchlistUI();

                        boolean hasWatchData = !watchedHistory.isEmpty();
                        boolean hasRating    = movieRatingBar.getRating() > 0;
                        boolean hasNote      = !etNote.getText().toString().trim().isEmpty();

                        if (!hasWatchData && !hasRating && !hasNote) {
                            if (existedInDb) {
                                String id = String.valueOf(movie.movieId);
                                AppDatabase.getDatabase(this).movieDao().deleteById(id);
                                AppDatabase.getDatabase(this).movieHistoryDao().deleteAll(id);
                            }
                            Toast.makeText(this, "Removed from library", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                        return;
                    }

                    String minDate = watchedHistory.isEmpty() ? null
                            : watchedHistory.get(0).getDate();

                    openDatePicker(minDate, date -> {
                        boolean isRewatch = !watchedHistory.isEmpty();
                        watchedHistory.add(new WatchHistoryModel(date, isRewatch));
                        sortHistory();

                        checkWatched.setOnCheckedChangeListener(null);
                        checkWatched.setChecked(true);
                        attachWatchedListener();

                        refreshWatchState();
                        isWatchlisted = false;
                        updateWatchlistUI();
                    });
                })
                .show();
    }


    private void updateWatchlistUI() {
        if (isWatchlisted) {
            cardWatchlist.setCardBackgroundColor(android.graphics.Color.parseColor("#FFE7B3"));
        } else {
            cardWatchlist.setCardBackgroundColor(android.graphics.Color.parseColor("#FFF8EC"));
        }
    }

    private void addGenreCapsules(String genres) {
        layoutGenres.removeAllViews();
        if (genres == null || genres.isEmpty()) return;

        for (String genre : genres.split(",")) {
            TextView chip = new TextView(this);
            chip.setText(genre.trim());
            chip.setTextSize(11);
            chip.setTextColor(android.graphics.Color.parseColor("#2C1810"));
            chip.setPadding(26, 12, 26, 12);
            chip.setBackgroundResource(R.drawable.bg_genre_capsule);
            android.widget.LinearLayout.LayoutParams params =
                    new android.widget.LinearLayout.LayoutParams(
                            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 12, 12);
            chip.setLayoutParams(params);
            layoutGenres.addView(chip);
        }
    }

    // TMDB API───────────────────────────────────────────────

    private void fetchMovieExtraDetails() {

        if (movie == null || movie.movieId <= 0) {
            Log.e("TMDB", "Invalid movie or movieId");
            return;
        }

        String url = "https://api.themoviedb.org/3/movie/"
                + movie.movieId
                + "?api_key=" + movieAPI
                + "&append_to_response=credits"
                + "&language=en-US";

        com.android.volley.toolbox.StringRequest request =
                new com.android.volley.toolbox.StringRequest(
                        com.android.volley.Request.Method.GET,
                        url,

                        response -> {
                            try {
                                Log.d("TMDB_RESPONSE", response);
                                JSONObject object = new JSONObject(response);

                                if (object.has("status_code")) {
                                    String msg = object.optString("status_message", "Unknown error");
                                    Log.e("TMDB_API_ERROR", msg);
                                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                                    return;
                                }

                                int runtime = object.optInt("runtime", 0);
                                txtDuration.setText((runtime / 60) + "h " + (runtime % 60) + "m");

                                String overview    = object.optString("overview", "");
                                String releaseDate = object.optString("release_date", "");
                                if (!overview.isEmpty())    txtDescription.setText(overview);
                                if (!releaseDate.isEmpty()) txtYear.setText(releaseDate);

                                // GENRES
                                layoutGenres.removeAllViews();
                                JSONArray genresArray = object.optJSONArray("genres");
                                if (genresArray != null) {
                                    for (int i = 0; i < genresArray.length(); i++) {
                                        JSONObject genre = genresArray.optJSONObject(i);
                                        if (genre == null) continue;
                                        TextView chip = (TextView) getLayoutInflater().inflate(
                                                R.layout.chip_item, layoutGenres, false);
                                        chip.setText(genre.optString("name", "Unknown"));
                                        layoutGenres.addView(chip);
                                    }
                                }

                                // CREDITS
                                JSONObject credits = object.optJSONObject("credits");
                                JSONArray cast = null, crew = null;
                                if (credits != null) {
                                    cast = credits.optJSONArray("cast");
                                    crew = credits.optJSONArray("crew");
                                }

                                // DIRECTOR
                                String director = "Unknown";
                                if (crew != null) {
                                    for (int i = 0; i < crew.length(); i++) {
                                        JSONObject item = crew.optJSONObject(i);
                                        if (item == null) continue;
                                        if ("Director".equalsIgnoreCase(item.optString("job"))) {
                                            director = item.optString("name", "Unknown");
                                            break;
                                        }
                                    }
                                }
                                txtDirector.setText(director);

                                // ACTORS
                                layoutActors.removeAllViews();
                                if (cast != null) {
                                    int limit = Math.min(cast.length(), 10);
                                    for (int i = 0; i < limit; i++) {
                                        JSONObject actor = cast.optJSONObject(i);
                                        if (actor == null) continue;
                                        View chipView = getLayoutInflater().inflate(
                                                R.layout.chip_item, layoutActors, false);
                                        ((TextView) chipView.findViewById(R.id.chipItem))
                                                .setText(actor.optString("name", "Unknown"));
                                        layoutActors.addView(chipView);
                                    }
                                }

                                // PRODUCERS
                                layoutProducers.removeAllViews();
                                if (crew != null) {
                                    for (int i = 0; i < crew.length(); i++) {
                                        JSONObject item = crew.optJSONObject(i);
                                        if (item == null) continue;
                                        String job = item.optString("job");
                                        if ("Producer".equalsIgnoreCase(job)
                                                || "Executive Producer".equalsIgnoreCase(job)) {
                                            View chipView = getLayoutInflater().inflate(
                                                    R.layout.chip_item, layoutProducers, false);
                                            ((TextView) chipView.findViewById(R.id.chipItem))
                                                    .setText(item.optString("name", "Unknown"));
                                            layoutProducers.addView(chipView);
                                        }
                                    }
                                }

                            } catch (Exception e) {
                                Log.e("TMDB_PARSE_ERROR", "Parsing failed", e);
                                Toast.makeText(this, "Parsing failed: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show();
                            }
                        },

                        error -> {
                            error.printStackTrace();
                            Log.e("TMDB_ERROR", error.toString());
                            Toast.makeText(this, "Network/API error", Toast.LENGTH_SHORT).show();
                        }
                );

        com.android.volley.toolbox.Volley.newRequestQueue(this).add(request);
    }

    // Unsaved-changes guard
    private boolean hasChanges() {
        if (!existedInDb) {
            boolean hasWatchData = !watchedHistory.isEmpty();
            boolean hasRating    = movieRatingBar.getRating() > 0;
            boolean hasNote      = !etNote.getText().toString().trim().isEmpty();
            return hasWatchData || hasRating || hasNote || isWatchlisted;
        }
        float   curRating  = movieRatingBar.getRating();
        String  curNote    = etNote.getText().toString();
        boolean curWL      = isWatchlisted;
        int     curHistory = watchedHistory.size();
        return curRating != origRating
                || !curNote.equals(origNote)
                || curWL != origWatchlisted
                || curHistory != origHistorySize;
    }

    private void handleBackPress() {
        if (!hasChanges()) { finish(); return; }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Unsaved Changes")
                .setMessage("You have unsaved changes. What would you like to do?")
                .setPositiveButton("Save",   (d, w) -> btnMovieAdd.performClick())
                .setNegativeButton("Leave",  (d, w) -> finish())
                .setNeutralButton("Cancel",  null)
                .show();
    }

    @Override
    public void onBackPressed() {
        handleBackPress();
    }

}