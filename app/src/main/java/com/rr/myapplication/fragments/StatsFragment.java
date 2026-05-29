package com.rr.myapplication.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.MovieWatchHistory;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.database.WatchedEpisode;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class StatsFragment extends Fragment {

    private int selectedYear = Calendar.getInstance().get(Calendar.YEAR);

    private static final String[] MONTHS = {
            "Jan","Feb","Mar","Apr","May","Jun",
            "Jul","Aug","Sep","Oct","Nov","Dec"
    };

    private static final String[] GENRE_COLORS = {
            "#6B4F3A", "#8B6914", "#2D6A4F", "#1A5CA8",
            "#7B3F6E", "#B03A2E", "#4A7B6F", "#8B5E3C"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);

        TextView txtStatsYear = root.findViewById(R.id.txtStatsYear);
        txtStatsYear.setText(selectedYear == -1 ? "All ▾" : selectedYear + " ▾");
        txtStatsYear.setOnClickListener(v -> showYearPicker(root));

        loadStats(root);
    }

    private void loadStats(View root) {
        Executors.newSingleThreadExecutor().execute(() -> {
            if (!isAdded()) return;
            AppDatabase db = AppDatabase.getDatabase(requireContext());

            List<SavedBook>         books        = db.savedBookDao().getAllBooksOrder();
            List<SavedMovie>        movies       = db.movieDao().getAllMoviesOrder();
            List<SavedShow>         shows        = db.showDao().getAllShowsOrder();
            List<MovieWatchHistory> watchHistory = db.movieHistoryDao().getAllWatchHistorySync();
            List<WatchedEpisode>    episodes     = getAllWatchedEpisodesSync(db, shows);

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                setTextViewInt(root, R.id.txtStatTotalBooks,  countBooksWithStatus(books, "COMPLETED"));
                setTextViewInt(root, R.id.txtStatTotalMovies, countMoviesWatched(movies));
                setTextViewInt(root, R.id.txtStatTotalSeries, countFinishedShows(shows));

                bindActivityChart(root, books, watchHistory, episodes);
                bindBooksCard(root, books);
                bindGenreCard(root, books, movies, shows);
                bindMoviesCard(root, movies, watchHistory);
                bindSeriesCard(root, shows, episodes);
                bindRatingDistCard(root, books, movies, shows, watchHistory);
                bindRecordsCard(root, books, watchHistory, episodes);
            });
        });
    }

    private void bindActivityChart(View root,
                                   List<SavedBook> books,
                                   List<MovieWatchHistory> watchHistory,
                                   List<WatchedEpisode> episodes) {

        FrameLayout frame = root.findViewById(R.id.barChartFrame);
        frame.removeAllViews();

        float density = requireContext().getResources().getDisplayMetrics().density;

        if (selectedYear == -1) {
            root.<TextView>findViewById(R.id.txtActivityLogTitle).setText("Yearly Log");
            root.<TextView>findViewById(R.id.txtActivityLogSubtitle).setText("Entries finished per year");
            root.<TextView>findViewById(R.id.txtMonthlyYear).setText("All");

            int currentYear = Calendar.getInstance().get(Calendar.YEAR);
            int minYear = currentYear;
            for (SavedBook b : books)
                if ("COMPLETED".equals(b.status)) { int y = yearOf(b.endDate); if (y > 0 && y < minYear) minYear = y; }
            for (MovieWatchHistory mh : watchHistory)
            { int y = yearOf(mh.date); if (y > 0 && y < minYear) minYear = y; }
            for (WatchedEpisode ep : episodes)
                if (ep.watched) { int y = yearOf(ep.watchedDate); if (y > 0 && y < minYear) minYear = y; }

            int numYears = Math.max(1, currentYear - minYear + 1);
            int[] counts = new int[numYears];
            for (SavedBook b : books)
                if ("COMPLETED".equals(b.status)) { int y = yearOf(b.endDate); if (y >= minYear && y <= currentYear) counts[y - minYear]++; }
            for (MovieWatchHistory mh : watchHistory)
            { int y = yearOf(mh.date); if (y >= minYear && y <= currentYear) counts[y - minYear]++; }
            for (WatchedEpisode ep : episodes)
                if (ep.watched) { int y = yearOf(ep.watchedDate); if (y >= minYear && y <= currentYear) counts[y - minYear]++; }

            int maxVal = 1;
            for (int c : counts) if (c > maxVal) maxVal = c;
            int bestIdx = 0;
            for (int i = 1; i < numYears; i++) if (counts[i] > counts[bestIdx]) bestIdx = i;

            int colW  = (int)(34f * density);
            int maxPx = (int)(100f * density);

            HorizontalScrollView hsv = new HorizontalScrollView(requireContext());
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
            hsv.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            LinearLayout container = new LinearLayout(requireContext());
            container.setOrientation(LinearLayout.HORIZONTAL);
            container.setGravity(Gravity.BOTTOM);
            container.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));

            for (int i = 0; i < numYears; i++) {
                int year = minYear + i;
                addBarColumn(container, String.valueOf(year), counts[i], maxVal, maxPx,
                        colW, (int)(4f * density), density,
                        year == Calendar.getInstance().get(Calendar.YEAR));
            }

            hsv.addView(container);
            frame.addView(hsv);

            int total = 0; for (int c : counts) total += c;
            root.<TextView>findViewById(R.id.txtBestMonthCallout).setText(
                    total > 0
                            ? "🏆 " + (minYear + bestIdx) + " was your best year with "
                            + counts[bestIdx] + " item" + (counts[bestIdx] == 1 ? "" : "s")
                            : "No activity logged yet");
            root.<TextView>findViewById(R.id.txtYearTotal).setText(total + " total overall");

        } else {
            root.<TextView>findViewById(R.id.txtActivityLogTitle).setText("Monthly Log");
            root.<TextView>findViewById(R.id.txtActivityLogSubtitle).setText("Entries finished per month");
            root.<TextView>findViewById(R.id.txtMonthlyYear).setText(String.valueOf(selectedYear));

            int[] counts = new int[12];
            for (SavedBook b : books)
                if ("COMPLETED".equals(b.status)) { int m = monthOf(b.endDate, selectedYear); if (m >= 0) counts[m]++; }
            for (MovieWatchHistory mh : watchHistory)
            { int m = monthOf(mh.date, selectedYear); if (m >= 0) counts[m]++; }
            for (WatchedEpisode ep : episodes)
                if (ep.watched) { int m = monthOf(ep.watchedDate, selectedYear); if (m >= 0) counts[m]++; }

            int maxVal = 1;
            for (int c : counts) if (c > maxVal) maxVal = c;
            int bestMonth = 0;
            for (int i = 1; i < 12; i++) if (counts[i] > counts[bestMonth]) bestMonth = i;

            int maxPx = (int)(100f * density);
            String[] labels = {"J","F","M","A","M","J","J","A","S","O","N","D"};

            LinearLayout container = new LinearLayout(requireContext());
            container.setOrientation(LinearLayout.HORIZONTAL);
            container.setGravity(Gravity.BOTTOM);
            container.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            for (int i = 0; i < 12; i++) {
                LinearLayout col = new LinearLayout(requireContext());
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                col.setLayoutParams(colLp);

                TextView valTv = new TextView(requireContext());
                valTv.setText(counts[i] > 0 ? String.valueOf(counts[i]) : "");
                valTv.setTextSize(7.5f);
                valTv.setTextColor(Color.parseColor("#6B4F3A"));
                valTv.setGravity(Gravity.CENTER);
                col.addView(valTv);

                View bar = new View(requireContext());
                int barH  = counts[i] == 0 ? (int)(2 * density) : (int)(maxPx * (float)counts[i] / maxVal);
                LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, barH);
                barLp.setMarginStart((int)(3 * density));
                barLp.setMarginEnd((int)(3 * density));
                bar.setLayoutParams(barLp);
                bar.setBackgroundColor(Color.parseColor("#6B4F3A"));
                bar.setAlpha(counts[i] == 0 ? 0.12f : 0.3f + 0.7f * (float)counts[i] / maxVal);
                col.addView(bar);

                TextView lblTv = new TextView(requireContext());
                lblTv.setText(labels[i]);
                lblTv.setTextSize(8.5f);
                lblTv.setTextColor(Color.parseColor("#A08060"));
                lblTv.setGravity(Gravity.CENTER);
                lblTv.setPadding(0, (int)(3 * density), 0, 0);
                col.addView(lblTv);

                container.addView(col);
            }

            frame.addView(container);

            int yearTotal = 0;
            for (int c : counts) yearTotal += c;
            root.<TextView>findViewById(R.id.txtBestMonthCallout).setText(yearTotal > 0
                    ? "🏆 " + MONTHS[bestMonth] + " was your most active month with "
                    + counts[bestMonth] + " item" + (counts[bestMonth] == 1 ? "" : "s")
                    : "No activity logged for " + selectedYear);
            root.<TextView>findViewById(R.id.txtYearTotal).setText(yearTotal + " total in " + selectedYear);
        }
    }

    private void addBarColumn(LinearLayout container, String label, int count,
                              int maxVal, int maxPx, int colW, int margin,
                              float density, boolean highlight) {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                colW + margin, LinearLayout.LayoutParams.MATCH_PARENT);
        colLp.setMarginEnd(margin);
        col.setLayoutParams(colLp);

        TextView valTv = new TextView(requireContext());
        valTv.setText(count > 0 ? String.valueOf(count) : "");
        valTv.setTextSize(7.5f);
        valTv.setTextColor(Color.parseColor("#6B4F3A"));
        valTv.setGravity(Gravity.CENTER);
        col.addView(valTv);

        View bar = new View(requireContext());
        int barH = count == 0 ? (int)(3 * density) : (int)(maxPx * (float)count / maxVal);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(colW, barH);
        bar.setLayoutParams(barLp);
        bar.setBackgroundColor(Color.parseColor(highlight ? "#C08B5C" : "#6B4F3A"));
        if (!highlight) bar.setAlpha(count == 0 ? 0.12f : 0.35f + 0.65f * (float)count / maxVal);
        col.addView(bar);

        TextView lblTv = new TextView(requireContext());
        lblTv.setText(label);
        lblTv.setTextSize(7.5f);
        lblTv.setTextColor(Color.parseColor(highlight ? "#6B4F3A" : "#A08060"));
        lblTv.setGravity(Gravity.CENTER);
        lblTv.setPadding(0, (int)(3 * density), 0, 0);
        col.addView(lblTv);

        container.addView(col);
    }

    private void bindBooksCard(View root, List<SavedBook> books) {
        int completed = 0, reading = 0, planning = 0, dropped = 0;
        float ratingSum = 0f; int ratingCount = 0;

        for (SavedBook b : books) {
            String s = b.status == null ? "" : b.status;

            if ("COMPLETED".equals(s)) {
                boolean inYear = selectedYear == -1 || yearOf(b.endDate) == selectedYear;
                if (inYear) { completed++; if (b.rating > 0) { ratingSum += b.rating; ratingCount++; } }
            } else if ("DROPPED".equals(s)) {
                boolean inYear = selectedYear == -1 || yearOf(b.endDate) == selectedYear;
                if (inYear) dropped++;
            } else {
                if ("READING".equals(s))  reading++;
                if ("PLANNING".equals(s)) planning++;
            }
        }

        setTextViewInt(root, R.id.txtBooksRead,    completed);
        setTextViewInt(root, R.id.txtBooksReading,  reading);
        setTextViewInt(root, R.id.txtBooksTBR,      planning);
        setTextViewInt(root, R.id.txtBooksDNF,      dropped);
        root.<TextView>findViewById(R.id.txtBooksAvgRating).setText(ratingCount > 0
                ? String.format(Locale.ROOT, "%.1f ★", ratingSum / ratingCount) : "—");
    }

    private void bindGenreCard(View root, List<SavedBook> books,
                               List<SavedMovie> movies, List<SavedShow> shows) {
        Map<String, Integer> genreMap = new HashMap<>();
        int totalGenreEntries = 0;

        // ── Books ─────────────────────────────────────────────────────────────
        for (SavedBook b : books) {
            if (b.genre == null || b.genre.trim().isEmpty()) continue;
            String s = b.status == null ? "" : b.status;
            boolean inYear;
            if ("COMPLETED".equals(s) || "DROPPED".equals(s)) {
                inYear = selectedYear == -1 || yearOf(b.endDate) == selectedYear;
            } else {
                inYear = true; // READING / PLANNING — current state, always show
            }
            if (!inYear) continue;
            totalGenreEntries += addGenres(b.genre, genreMap);
        }

        // ── Movies ────────────────────────────────────────────────────────────
        for (SavedMovie m : movies) {
            if (m.genres == null || m.genres.trim().isEmpty()) continue;
            boolean inYear;
            if (selectedYear == -1) {
                inYear = "WATCHED".equals(m.status) || m.isWatchlisted;
            } else {
                // For year mode: a movie counts if it was watched in that year.
                // We approximate using firstWatchDate / lastWatchDate stored on the entity.
                inYear = yearOf(m.firstWatchDate) == selectedYear
                        || yearOf(m.lastWatchDate)  == selectedYear
                        || m.isWatchlisted; // watchlisted = current state, always show
            }
            if (!inYear) continue;
            totalGenreEntries += addGenres(m.genres, genreMap);
        }

        // ── Shows ─────────────────────────────────────────────────────────────
        for (SavedShow s : shows) {
            if (!"SHOW".equals(s.type)) continue;
            if (s.genres == null || s.genres.trim().isEmpty()) continue;
            boolean hasStart = s.watchedDate   != null && !s.watchedDate.isEmpty();
            boolean hasEnd   = s.rewatchedDate != null && !s.rewatchedDate.isEmpty();
            boolean inYear;
            if (s.isDropped) {
                inYear = selectedYear == -1 || yearOf(s.watchedDate) == selectedYear;
            } else if (hasStart && hasEnd) {
                inYear = selectedYear == -1 || yearOf(s.rewatchedDate) == selectedYear;
            } else {
                inYear = true; // currently watching or watchlisted
            }
            if (!inYear) continue;
            totalGenreEntries += addGenres(s.genres, genreMap);
        }

        final int totalGenreBooks = totalGenreEntries; // keep variable name for rest of method

        LinearLayout genreContainer = root.findViewById(R.id.genreDistContainer);
        genreContainer.removeAllViews();

        TextView txtFavGenre    = root.findViewById(R.id.txtFavGenre);
        TextView txtGenreCount  = root.findViewById(R.id.txtGenreCount);

        View genreCardBody   = root.findViewById(R.id.genreCardBody);
        TextView chevron     = root.findViewById(R.id.txtGenreChevron);
        View genreHeader     = root.findViewById(R.id.genreCardHeader);

        boolean isExpanded = (chevron.getRotation() == 0f);

        genreHeader.setOnClickListener(v -> {
            boolean expanded = genreCardBody.getVisibility() == View.VISIBLE;
            if (expanded) {
                genreCardBody.setVisibility(View.GONE);
                chevron.animate().rotation(180f).setDuration(200).start();
            } else {
                genreCardBody.setVisibility(View.VISIBLE);
                chevron.animate().rotation(0f).setDuration(200).start();
            }
        });

        if (genreMap.isEmpty()) {
            txtFavGenre.setText("—");
            txtGenreCount.setText("0 genres");
            return;
        }

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(genreMap.entrySet());
        sorted.sort((a, b2) -> b2.getValue() - a.getValue());
        if (sorted.size() > 8) sorted = sorted.subList(0, 8);

        int maxCount = sorted.get(0).getValue();
        String favGenre = sorted.get(0).getKey();

        txtFavGenre.setText("🏆 " + favGenre);
        txtGenreCount.setText(genreMap.size() + " genre" + (genreMap.size() == 1 ? "" : "s"));

        float density = requireContext().getResources().getDisplayMetrics().density;
        int colorIdx = 0;

        for (Map.Entry<String, Integer> entry : sorted) {
            String genre = entry.getKey();
            int count    = entry.getValue();
            float pct    = totalGenreBooks > 0 ? (count * 100f / totalGenreBooks) : 0f;

            String colorHex = GENRE_COLORS[colorIdx % GENRE_COLORS.length];
            colorIdx++;

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = (int)(10 * density);
            row.setLayoutParams(rowLp);

            LinearLayout topLine = new LinearLayout(requireContext());
            topLine.setOrientation(LinearLayout.HORIZONTAL);
            topLine.setGravity(Gravity.CENTER_VERTICAL);
            topLine.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(
                    (int)(8 * density), (int)(8 * density));
            dotLp.setMarginEnd((int)(8 * density));
            dot.setLayoutParams(dotLp);
            dot.setBackgroundColor(Color.parseColor(colorHex));
            topLine.addView(dot);

            TextView genreTv = new TextView(requireContext());
            genreTv.setText(genre);
            genreTv.setTextSize(12f);
            genreTv.setTextColor(Color.parseColor("#4A3728"));
            LinearLayout.LayoutParams genreLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            genreTv.setLayoutParams(genreLp);
            topLine.addView(genreTv);

            TextView countTv = new TextView(requireContext());
            countTv.setText(count + "  ");
            countTv.setTextSize(12f);
            countTv.setTypeface(null, android.graphics.Typeface.BOLD);
            countTv.setTextColor(Color.parseColor("#4A3728"));
            topLine.addView(countTv);

            TextView pctTv = new TextView(requireContext());
            pctTv.setText(String.format(Locale.ROOT, "%.0f%%", pct));
            pctTv.setTextSize(11f);
            pctTv.setTextColor(Color.parseColor("#A08060"));
            topLine.addView(pctTv);

            row.addView(topLine);

            LinearLayout barTrack = new LinearLayout(requireContext());
            barTrack.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (int)(8 * density));
            trackLp.topMargin = (int)(5 * density);
            barTrack.setLayoutParams(trackLp);
            barTrack.setBackgroundColor(Color.parseColor("#F0EBE3"));

            View fillBar = new View(requireContext());
            float fraction = maxCount > 0 ? (float) count / maxCount : 0f;
            LinearLayout.LayoutParams fillLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, fraction);
            fillBar.setLayoutParams(fillLp);
            fillBar.setBackgroundColor(Color.parseColor(colorHex));
            barTrack.addView(fillBar);

            View remainder = new View(requireContext());
            remainder.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f - fraction));
            barTrack.addView(remainder);

            row.addView(barTrack);
            genreContainer.addView(row);
        }
    }

    // ── MOVIES CARD  ─────────────────────────────────────────
    private void bindMoviesCard(View root,
                                List<SavedMovie> movies,
                                List<MovieWatchHistory> watchHistory) {
        int watchlist = 0;
        for (SavedMovie m : movies) { if (m.isWatchlisted) watchlist++; }

        int watched = 0, rewatch = 0;
        float ratingSum = 0f; int ratingCount = 0;

        for (MovieWatchHistory mh : watchHistory) {
            boolean inYear = selectedYear == -1 || yearOf(mh.date) == selectedYear;
            if (inYear) {
                watched++;
                if (mh.rewatch) rewatch++;
            }
        }
        if (selectedYear == -1) {
            watched = 0;
            for (SavedMovie m : movies) if ("WATCHED".equals(m.status)) watched++;
        }

        if (selectedYear == -1) {
            for (SavedMovie m : movies) {
                if (m.rating > 0 && "WATCHED".equals(m.status)) { ratingSum += m.rating; ratingCount++; }
            }
        } else {
            java.util.Set<String> movieIdsInYear = new java.util.HashSet<>();
            for (MovieWatchHistory mh : watchHistory) {
                if (yearOf(mh.date) == selectedYear) movieIdsInYear.add(mh.movieId);
            }
            for (SavedMovie m : movies) {
                if (m.rating > 0 && movieIdsInYear.contains(m.movieId)) { ratingSum += m.rating; ratingCount++; }
            }
        }

        setTextViewInt(root, R.id.txtMoviesWatched,   watched);
        setTextViewInt(root, R.id.txtMoviesWatchlist,  watchlist);
        setTextViewInt(root, R.id.txtMoviesRewatch,    rewatch);
        root.<TextView>findViewById(R.id.txtMoviesAvgRating).setText(ratingCount > 0
                ? String.format(Locale.ROOT, "%.1f ★", ratingSum / ratingCount) : "—");
    }

    // ── SERIES CARD  ─────────────────────────────────────────
    private void bindSeriesCard(View root,
                                List<SavedShow> shows,
                                List<WatchedEpisode> episodes) {
        int watching = 0, planToWatch = 0;
        int finished = 0, dropped = 0, totalSeasons = 0;
        float ratingSum = 0f; int ratingCount = 0;

        for (SavedShow s : shows) {
            if (!"SHOW".equals(s.type)) continue;

            boolean hasStart = s.watchedDate != null && !s.watchedDate.isEmpty();
            boolean hasEnd   = s.rewatchedDate != null && !s.rewatchedDate.isEmpty();

            if (s.isDropped) {
                boolean inYear = selectedYear == -1 || yearOf(s.watchedDate) == selectedYear;
                if (inYear) dropped++;
            } else if (hasStart && hasEnd) {
                boolean inYear = selectedYear == -1 || yearOf(s.rewatchedDate) == selectedYear;
                if (inYear) {
                    finished++;
                    if (s.rating > 0) { ratingSum += s.rating; ratingCount++; }
                    totalSeasons += s.totalSeasons;
                }
            } else if (hasStart) {
                watching++;
            } else if (s.isWatchlisted && !hasStart) {
                planToWatch++;
            }
        }

        int watchedEpCount = 0;
        for (WatchedEpisode ep : episodes) {
            if (!ep.watched) continue;
            boolean inYear = selectedYear == -1 || yearOf(ep.watchedDate) == selectedYear;
            if (inYear) watchedEpCount++;
        }

        setTextViewInt(root, R.id.txtSeriesWatching,    watching);
        setTextViewInt(root, R.id.txtSeriesFinished,    finished);
        setTextViewInt(root, R.id.txtSeriesPlanToWatch, planToWatch);
        setTextViewInt(root, R.id.txtSeriesDropped,     dropped);
        setTextViewInt(root, R.id.txtTotalEpisodes,     watchedEpCount);
        setTextViewInt(root, R.id.txtTotalSeasons,      totalSeasons);
        root.<TextView>findViewById(R.id.txtSeriesAvgRating).setText(ratingCount > 0
                ? String.format(Locale.ROOT, "%.1f ★", ratingSum / ratingCount) : "—");
    }

    // ── RATING DISTRIBUTION CARD  ───────────────────────────
    private void bindRatingDistCard(View root,
                                    List<SavedBook> books,
                                    List<SavedMovie> movies,
                                    List<SavedShow> shows,
                                    List<MovieWatchHistory> watchHistory) {
        int[] dist = new int[21];
        int totalRated = 0; float totalSum = 0f;

        for (SavedBook b : books) {
            if (b.rating <= 0) continue;
            boolean inYear = selectedYear == -1 || ("COMPLETED".equals(b.status) && yearOf(b.endDate) == selectedYear);
            if (!inYear) continue;
            int i = Math.round(b.rating * 2);
            if (i >= 1 && i <= 20) { dist[i]++; totalRated++; totalSum += b.rating; }
        }

        if (selectedYear == -1) {
            for (SavedMovie m : movies) {
                if (m.rating <= 0) continue;
                int i = Math.round(m.rating * 2);
                if (i >= 1 && i <= 20) { dist[i]++; totalRated++; totalSum += m.rating; }
            }
        } else {
            boolean anyMovieInYear = false;
            for (MovieWatchHistory mh : watchHistory) {
                if (yearOf(mh.date) == selectedYear) { anyMovieInYear = true; break; }
            }
            if (anyMovieInYear) {
                for (SavedMovie m : movies) {
                    if (m.rating <= 0 || !"WATCHED".equals(m.status)) continue;
                    int i = Math.round(m.rating * 2);
                    if (i >= 1 && i <= 20) { dist[i]++; totalRated++; totalSum += m.rating; }
                }
            }
        }

        for (SavedShow s : shows) {
            if (s.rating <= 0) continue;
            boolean inYear = selectedYear == -1 || yearOf(s.rewatchedDate) == selectedYear;
            if (!inYear) continue;
            int i = Math.round(s.rating * 2);
            if (i >= 1 && i <= 20) { dist[i]++; totalRated++; totalSum += s.rating; }
        }

        setTextViewInt(root, R.id.txtRatedCount, totalRated);
        root.<TextView>findViewById(R.id.txtOverallAvg).setText(totalRated > 0
                ? String.format(Locale.ROOT, "%.2f / 10", totalSum / totalRated) : "—");

        LinearLayout container = root.findViewById(R.id.ratingDistContainer);
        container.removeAllViews();

        int maxDist = 1;
        for (int i = 1; i <= 20; i++) if (dist[i] > maxDist) maxDist = dist[i];

        float density = requireContext().getResources().getDisplayMetrics().density;

        for (int idx = 20; idx >= 1; idx--) {
            float starVal = idx / 2.0f;

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = (int)(3 * density);
            row.setLayoutParams(rowLp);

            TextView label = new TextView(requireContext());
            label.setText(starVal == (int)starVal
                    ? String.format(Locale.ROOT, "%.0f★", starVal)
                    : String.format(Locale.ROOT, "%.1f★", starVal));
            label.setTextSize(10f);
            label.setTextColor(Color.parseColor("#8B7355"));
            label.setLayoutParams(new LinearLayout.LayoutParams((int)(40 * density),
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(label);

            View bar = new View(requireContext());
            int barWidth = dist[idx] == 0 ? (int)(2 * density)
                    : (int)(150 * density * (float)dist[idx] / maxDist);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(barWidth, (int)(10 * density));
            barLp.setMarginStart((int)(4 * density));
            bar.setLayoutParams(barLp);
            bar.setBackgroundColor(Color.parseColor("#6B4F3A"));
            bar.setAlpha(dist[idx] == 0 ? 0.1f : 0.25f + 0.75f * (float)dist[idx] / maxDist);
            row.addView(bar);

            if (dist[idx] > 0) {
                TextView count = new TextView(requireContext());
                count.setText("  " + dist[idx]);
                count.setTextSize(10f);
                count.setTextColor(Color.parseColor("#8B7355"));
                row.addView(count);
            }
            container.addView(row);
        }
    }

    // ── JOURNAL RECORDS CARD  ─────────────────────────────────
    private void bindRecordsCard(View root,
                                 List<SavedBook> books,
                                 List<MovieWatchHistory> watchHistory,
                                 List<WatchedEpisode> episodes) {
        Map<String, Integer> monthBuckets = new HashMap<>();

        for (SavedBook b : books)
            if ("COMPLETED".equals(b.status)) addDateToBucket(monthBuckets, b.endDate);
        for (MovieWatchHistory mh : watchHistory) addDateToBucket(monthBuckets, mh.date);
        for (WatchedEpisode ep : episodes)
            if (ep.watched) addDateToBucket(monthBuckets, ep.watchedDate);

        String bestKey = null; int bestCount = 0;
        for (Map.Entry<String, Integer> e : monthBuckets.entrySet())
            if (e.getValue() > bestCount) { bestCount = e.getValue(); bestKey = e.getKey(); }

        TextView txtBestMonth    = root.findViewById(R.id.txtRecordBestMonth);
        TextView txtBestMonthSub = root.findViewById(R.id.txtRecordBestMonthSub);
        if (bestKey != null) {
            String[] p = bestKey.split("-");
            txtBestMonth.setText(bestCount + " item" + (bestCount == 1 ? "" : "s"));
            txtBestMonthSub.setText(MONTHS[Integer.parseInt(p[1]) - 1] + " " + p[0]);
        } else {
            txtBestMonth.setText("—");
            txtBestMonthSub.setText("No data yet");
        }

        int streak = longestStreak(monthBuckets);
        root.<TextView>findViewById(R.id.txtRecordStreak)
                .setText(streak + (streak == 1 ? " month" : " months"));

        String firstDate = findFirstDate(books, watchHistory, episodes);
        String lastDate  = findLastDate(books, watchHistory, episodes);

        root.<TextView>findViewById(R.id.txtRecordFirstEntry)
                .setText(firstDate != null ? formatDisplayDate(firstDate) : "—");

        if (firstDate != null && lastDate != null) {
            long days = daysBetween(firstDate, lastDate);
            root.<TextView>findViewById(R.id.txtRecordDaysTracking)
                    .setText(days + " day" + (days == 1 ? "" : "s"));
        } else {
            root.<TextView>findViewById(R.id.txtRecordDaysTracking).setText("—");
        }
    }

    private void setTextViewInt(View root, int id, int value) {
        TextView tv = root.findViewById(id);
        if (tv != null) tv.setText(String.valueOf(value));
    }

    private int yearOf(String dateStr) {
        Date d = parseDate(dateStr);
        if (d == null) return -1;
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.YEAR);
    }

    private int monthOf(String dateStr, int year) {
        if (dateStr == null || dateStr.isEmpty()) return -1;
        for (String fmt : new String[]{"MMM dd, yyyy", "MMM d, yyyy"}) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(fmt, Locale.ENGLISH);
                Date d = sdf.parse(dateStr);
                if (d != null) {
                    Calendar c = Calendar.getInstance(); c.setTime(d);
                    return c.get(Calendar.YEAR) == year ? c.get(Calendar.MONTH) : -1;
                }
            } catch (ParseException ignored) {}
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-M-d", Locale.ROOT);
            Date d = sdf.parse(dateStr);
            if (d != null) {
                Calendar c = Calendar.getInstance(); c.setTime(d);
                return c.get(Calendar.YEAR) == year ? c.get(Calendar.MONTH) : -1;
            }
        } catch (ParseException ignored) {}
        return -1;
    }

    private void addDateToBucket(Map<String, Integer> map, String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return;
        Date d = parseDate(dateStr); if (d == null) return;
        Calendar c = Calendar.getInstance(); c.setTime(d);
        String key = c.get(Calendar.YEAR) + "-"
                + String.format(Locale.ROOT, "%02d", c.get(Calendar.MONTH) + 1);
        map.put(key, map.getOrDefault(key, 0) + 1);
    }

    private Date parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        for (String fmt : new String[]{"MMM dd, yyyy", "MMM d, yyyy", "yyyy-M-d", "yyyy-MM-dd"}) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(fmt, Locale.ENGLISH);
                Date d = sdf.parse(dateStr); if (d != null) return d;
            } catch (ParseException ignored) {}
        }
        return null;
    }

    private int longestStreak(Map<String, Integer> buckets) {
        if (buckets.isEmpty()) return 0;
        List<String> keys = new ArrayList<>(buckets.keySet());
        Collections.sort(keys);
        int max = 1, cur = 1;
        for (int i = 1; i < keys.size(); i++) {
            cur = isNextMonth(keys.get(i - 1), keys.get(i)) ? cur + 1 : 1;
            if (cur > max) max = cur;
        }
        return max;
    }

    private boolean isNextMonth(String a, String b) {
        try {
            String[] pa = a.split("-"), pb = b.split("-");
            int ya = Integer.parseInt(pa[0]), ma = Integer.parseInt(pa[1]);
            int yb = Integer.parseInt(pb[0]), mb = Integer.parseInt(pb[1]);
            return (ya == yb && mb == ma + 1) || (yb == ya + 1 && ma == 12 && mb == 1);
        } catch (Exception e) { return false; }
    }

    private String findFirstDate(List<SavedBook> books, List<MovieWatchHistory> history, List<WatchedEpisode> episodes) {
        String earliest = null;
        for (SavedBook b : books)            if ("COMPLETED".equals(b.status)) earliest = minDate(earliest, b.endDate);
        for (MovieWatchHistory mh : history) earliest = minDate(earliest, mh.date);
        for (WatchedEpisode ep : episodes)   if (ep.watched) earliest = minDate(earliest, ep.watchedDate);
        return earliest;
    }

    private String findLastDate(List<SavedBook> books, List<MovieWatchHistory> history, List<WatchedEpisode> episodes) {
        String latest = null;
        for (SavedBook b : books)            if ("COMPLETED".equals(b.status)) latest = maxDate(latest, b.endDate);
        for (MovieWatchHistory mh : history) latest = maxDate(latest, mh.date);
        for (WatchedEpisode ep : episodes)   if (ep.watched) latest = maxDate(latest, ep.watchedDate);
        return latest;
    }

    private String minDate(String a, String b) {
        if (a == null || a.isEmpty()) return (b == null || b.isEmpty()) ? null : b;
        if (b == null || b.isEmpty()) return a;
        Date da = parseDate(a), db = parseDate(b);
        if (da == null) return b; if (db == null) return a;
        return da.before(db) ? a : b;
    }

    private String maxDate(String a, String b) {
        if (a == null || a.isEmpty()) return (b == null || b.isEmpty()) ? null : b;
        if (b == null || b.isEmpty()) return a;
        Date da = parseDate(a), db = parseDate(b);
        if (da == null) return b; if (db == null) return a;
        return da.after(db) ? a : b;
    }

    private long daysBetween(String from, String to) {
        Date d1 = parseDate(from), d2 = parseDate(to);
        if (d1 == null || d2 == null) return 0;
        return Math.abs(d2.getTime() - d1.getTime()) / (1000L * 60 * 60 * 24);
    }

    private String formatDisplayDate(String dateStr) {
        Date d = parseDate(dateStr);
        if (d == null) return dateStr;
        return new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).format(d);
    }

    private int countBooksWithStatus(List<SavedBook> books, String status) {
        int n = 0; for (SavedBook b : books) if (status.equals(b.status)) n++; return n;
    }

    private int countMoviesWatched(List<SavedMovie> movies) {
        int n = 0; for (SavedMovie m : movies) if ("WATCHED".equals(m.status)) n++; return n;
    }

    private int countFinishedShows(List<SavedShow> shows) {
        int n = 0;
        for (SavedShow s : shows) {
            if (!"SHOW".equals(s.type)) continue;
            boolean hasStart = s.watchedDate != null && !s.watchedDate.isEmpty();
            boolean hasEnd   = s.rewatchedDate != null && !s.rewatchedDate.isEmpty();
            if (!s.isDropped && hasStart && hasEnd) n++;
        }
        return n;
    }

    private List<WatchedEpisode> getAllWatchedEpisodesSync(AppDatabase db, List<SavedShow> shows) {
        List<WatchedEpisode> all = new ArrayList<>();
        for (SavedShow s : shows)
            if ("SHOW".equals(s.type)) all.addAll(db.episodeDao().getAllForShow(s.showId));
        return all;
    }

    // ── YEAR PICKER ───────────────────────────────────────────────────────────
    private void showYearPicker(View root) {
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        int startYear   = 2015;
        int numYears    = currentYear - startYear + 1;

        String[] items = new String[numYears + 1];
        items[0] = "All";
        for (int i = 0; i < numYears; i++) items[i + 1] = String.valueOf(currentYear - i);

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Select Year")
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        selectedYear = -1;
                        root.<TextView>findViewById(R.id.txtStatsYear).setText("All ▾");
                    } else {
                        selectedYear = currentYear - (which - 1);
                        root.<TextView>findViewById(R.id.txtStatsYear).setText(selectedYear + " ▾");
                    }
                    loadStats(root);
                })
                .show();
    }

    private int addGenres(String genreStr, Map<String, Integer> map) {
        if (genreStr == null || genreStr.trim().isEmpty()) return 0;
        int added = 0;
        for (String part : genreStr.split(",")) {
            String g = part.trim();
            if (g.isEmpty()) continue;
            // Normalise: first letter upper, rest lower
            g = g.substring(0, 1).toUpperCase() + g.substring(1).toLowerCase();
            map.put(g, map.getOrDefault(g, 0) + 1);
            added++;
        }
        return added;
    }

}