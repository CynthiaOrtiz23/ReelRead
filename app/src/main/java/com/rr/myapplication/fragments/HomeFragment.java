package com.rr.myapplication.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.rr.myapplication.activities.EditProfileActivity;


import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.rr.myapplication.R;
import com.rr.myapplication.activities.BookDetailsActivity;
import com.rr.myapplication.activities.LoginActivity;
import com.rr.myapplication.activities.MovieDetailsActivity;
import com.rr.myapplication.activities.MyListsActivity;
import com.rr.myapplication.activities.ShowDetailsActivity;
import com.rr.myapplication.calendar.MonthYearPickerDialog;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.MovieWatchHistory;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.database.SavedShow;
import com.rr.myapplication.database.WatchedEpisode;
import com.rr.myapplication.model.BookModel;
import com.rr.myapplication.model.HomeViewModel;
import com.rr.myapplication.model.MovieModel;
import com.rr.myapplication.model.User;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment
        implements MonthYearPickerDialog.OnMonthYearSelectedListener {

    private HomeViewModel vm;
    private View root;

    private boolean monthExpanded = true;
    private boolean yearExpanded = true;
    private boolean trackingExpanded = true;
    private boolean recentExpanded = true;

    private final ActivityResultLauncher<Intent> editProfileLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    loadUserProfile();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        vm = new ViewModelProvider(requireActivity()).get(HomeViewModel.class);

        setupCollapsibles();
        setupMyListButtons();

        View btnMenu = view.findViewById(R.id.btnMenu);
        if (btnMenu != null) {
            btnMenu.setOnClickListener(v -> showProfileMenu(btnMenu));
        }

        TextView tvGreeting = view.findViewById(R.id.txtGreeting);
        if (tvGreeting != null) tvGreeting.setText(getGreeting());

        vm.data.observe(getViewLifecycleOwner(), d -> {
            if (d == null) return;
            bindHeader(d);
            bindMyListCounts(d);
            bindMonthCard(d);
            bindYearCard(d);
            bindCurrentlyTracking(d);
            bindRecentActivity(d);
        });

        loadUserProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        vm.refresh();
    }

    @Override
    public void onMonthYearSelected(int year, int month1Based) {
        vm.setPickedMonthYear(year, month1Based - 1);
    }

    // User profile────────────────────────────────────────────────────────────────────────

    private void loadUserProfile() {
        SharedPreferences prefs = requireActivity()
                .getSharedPreferences("USER_SESSION", Context.MODE_PRIVATE);
        int userId = prefs.getInt("userId", 0);
        if (userId == 0) return;

        new Thread(() -> {
            User user = AppDatabase.getUserDatabase(requireContext()).userDao().getById(userId);
            if (user == null || !isAdded()) return;

            String name = (user.getDisplayName() != null && !user.getDisplayName().isEmpty())
                    ? user.getDisplayName() : user.getUsername();
            String uri = user.getProfilePicUri();

            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;


                TextView tvGreeting = root.findViewById(R.id.txtGreeting);
                if (tvGreeting != null) tvGreeting.setText(getGreeting());


                TextView tvName = root.findViewById(R.id.txtDisplayName);
                if (tvName != null) tvName.setText(name);


                ImageView avatar = root.findViewById(R.id.imgAvatar);
                if (avatar != null) {
                    Glide.with(HomeFragment.this)
                            .load((uri == null || uri.isEmpty())
                                    ? R.drawable.ic_profile_placeholder : Uri.parse(uri))
                            .placeholder(R.drawable.ic_profile_placeholder)
                            .error(R.drawable.ic_profile_placeholder)
                            .transform(new CircleCrop())
                            .into(avatar);

                    avatar.setClickable(true);
                    avatar.setFocusable(true);
                    avatar.setOnClickListener(v ->
                            editProfileLauncher.launch(new Intent(requireContext(), EditProfileActivity.class)));
                }
            });
        }).start();
    }

    private void showProfileMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.menu_profile, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_profile) {
                editProfileLauncher.launch(new Intent(requireContext(), EditProfileActivity.class));
                return true;
            } else if (id == R.id.action_settings) {
                Toast.makeText(requireContext(), "Settings coming soon", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.action_logout) {
                logout();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void logout() {
        requireActivity()
                .getSharedPreferences("USER_SESSION", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        com.rr.myapplication.database.AppDatabase.reset();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning,";
        if (hour < 18) return "Good afternoon,";
        return "Good evening,";
    }

    private void bindHeader(HomeViewModel.HomeData d) {
        int totalBooks = 0;
        for (SavedBook b : d.books)
            if ("COMPLETED".equals(b.status)) totalBooks++;

        int totalMovies = 0;
        for (SavedMovie m : d.movies)
            if ("WATCHED".equals(m.status)) totalMovies++;
        for (SavedShow s : d.shows)
            if ("MOVIE".equals(s.type) && !s.isDropped
                    && s.rewatchedDate != null && !s.rewatchedDate.isEmpty())
                totalMovies++;

        int totalSeries = 0;
        for (SavedShow s : d.shows)
            if ("SHOW".equals(s.type) && !s.isDropped
                    && s.rewatchedDate != null && !s.rewatchedDate.isEmpty())
                totalSeries++;

        setText(R.id.txtTotalBooks, String.valueOf(totalBooks));
        setText(R.id.txtTotalMovies, String.valueOf(totalMovies));
        setText(R.id.txtTotalSeries, String.valueOf(totalSeries));
    }


    private void bindMyListCounts(HomeViewModel.HomeData d) {
        int tbr = 0;
        for (SavedBook b : d.books) {
            String st = b.status != null ? b.status : "";
            if ("PLANNING".equals(st) || "TBR".equals(st)) tbr++;
        }

        int watchlist = 0;
        for (SavedMovie m : d.movies) {
            String st = m.status != null ? m.status : "";
            if (m.isWatchlisted && !"WATCHED".equals(st)) watchlist++;
        }
        // FIX: was checking watchedDate (start date) instead of rewatchedDate (finish date).
        // A show-movie is "watched" when rewatchedDate is set, not watchedDate.
        for (SavedShow s : d.shows) {
            if ("MOVIE".equals(s.type) && s.isWatchlisted
                    && (s.rewatchedDate == null || s.rewatchedDate.isEmpty()))
                watchlist++;
        }

        int series = 0;
        for (SavedShow s : d.shows) {
            if ("SHOW".equals(s.type) && s.isWatchlisted && !s.isDropped
                    && (s.watchedDate == null || s.watchedDate.isEmpty()))
                series++;
        }

        setText(R.id.txtTBRCount, tbr + (tbr == 1 ? " book" : " books"));
        setText(R.id.txtWatchlistCount, watchlist + (watchlist == 1 ? " title" : " titles"));
        setText(R.id.txtSeriesCount, series + (series == 1 ? " series" : " series"));
    }

    private void setupMyListButtons() {
        View btnTBR = root.findViewById(R.id.btnTBR);
        View btnWatchlist = root.findViewById(R.id.btnWatchlist);
        View btnSeries = root.findViewById(R.id.btnSeriesList);
        if (btnTBR != null) btnTBR.setOnClickListener(v -> openMyLists("TBR"));
        if (btnWatchlist != null) btnWatchlist.setOnClickListener(v -> openMyLists("WATCHLIST"));
        if (btnSeries != null) btnSeries.setOnClickListener(v -> openMyLists("SERIES"));
    }

    private void openMyLists(String tab) {
        Intent i = new Intent(requireContext(), MyListsActivity.class);
        i.putExtra("tab", tab);
        startActivity(i);
    }

    private void bindMonthCard(HomeViewModel.HomeData d) {
        int month = vm.getPickedMonth();
        int year = vm.getPickedYear();

        TextView txtPickMonth = root.findViewById(R.id.txtPickMonth);
        if (txtPickMonth != null) {
            txtPickMonth.setText(monthLabel(month, year));
            txtPickMonth.setOnClickListener(v -> showPicker());
        }

        int bookCount = 0;
        for (SavedBook b : d.books)
            if ("COMPLETED".equals(b.status) && matchesMonthYear(b.endDate, month, year))
                bookCount++;

        int movieCount = 0;
        for (MovieWatchHistory mh : d.watchHistory)
            if (matchesMonthYear(mh.date, month, year)) movieCount++;

        int epCount = 0;
        for (WatchedEpisode ep : d.episodes)
            if (ep.watched && matchesMonthYear(ep.watchedDate, month, year)) epCount++;

        setText(R.id.txtMonthBooks, String.valueOf(bookCount));
        setText(R.id.txtMonthMovies, String.valueOf(movieCount));
        setText(R.id.txtMonthSeries, String.valueOf(epCount));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Yearly Overview

    private void bindYearCard(HomeViewModel.HomeData d) {
        int year = vm.getPickedYear();

        TextView txtPickYear = root.findViewById(R.id.txtPickYear);
        if (txtPickYear != null) {
            txtPickYear.setText(String.valueOf(year));
            txtPickYear.setClickable(false);
            txtPickYear.setOnClickListener(null);
        }

        int yearBooks = 0;
        for (SavedBook b : d.books)
            if ("COMPLETED".equals(b.status) && yearOf(b.endDate) == year) yearBooks++;

        int yearMovies = 0;
        for (MovieWatchHistory mh : d.watchHistory)
            if (yearOf(mh.date) == year) yearMovies++;

        int yearSeries = 0;
        for (SavedShow s : d.shows)
            if ("SHOW".equals(s.type) && !s.isDropped
                    && s.rewatchedDate != null && !s.rewatchedDate.isEmpty()
                    && yearOf(s.rewatchedDate) == year)
                yearSeries++;

        int maxVal = Math.max(1, Math.max(yearBooks, Math.max(yearMovies, yearSeries)));

        setText(R.id.txtYearBooks, String.valueOf(yearBooks));
        setText(R.id.txtYearMovies, String.valueOf(yearMovies));
        setText(R.id.txtYearSeries, String.valueOf(yearSeries));

        setProgress(R.id.progressBooks, maxVal, yearBooks);
        setProgress(R.id.progressMovies, maxVal, yearMovies);
        setProgress(R.id.progressSeries, maxVal, yearSeries);
    }

    private void showPicker() {
        MonthYearPickerDialog.newInstance(vm.getPickedYear(), vm.getPickedMonth() + 1)
                .show(getChildFragmentManager(), "home_month_year_picker");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Currently Tracking
    private void bindCurrentlyTracking(HomeViewModel.HomeData d) {
        SavedBook activeBook = null;
        for (SavedBook b : d.books) {
            if ("READING".equals(b.status)) {
                if (activeBook == null
                        || compareDatesDesc(b.startDate, activeBook.startDate) < 0)
                    activeBook = b;
            }
        }

        SavedMovie activeMovie = null;
        for (SavedMovie m : d.movies) {
            String st = m.status != null ? m.status : "";
            if (m.isWatchlisted && !"WATCHED".equals(st)) {
                activeMovie = m;
                break;
            }
        }

        SavedShow activeShowMovie = null;
        if (activeMovie == null) {
            for (SavedShow s : d.shows) {
                if ("MOVIE".equals(s.type) && s.isWatchlisted && !s.isDropped
                        && (s.rewatchedDate == null || s.rewatchedDate.isEmpty())) {
                    activeShowMovie = s;
                    break;
                }
            }
        }

        SavedShow activeSeries = null;
        for (SavedShow s : d.shows) {
            if ("SHOW".equals(s.type) && !s.isDropped
                    && s.watchedDate != null && !s.watchedDate.isEmpty()
                    && (s.rewatchedDate == null || s.rewatchedDate.isEmpty())) {
                activeSeries = s;
                break;
            }
        }

        final SavedBook fBook = activeBook;
        final SavedMovie fActiveMovie = activeMovie;
        final SavedShow fShowMovie = activeShowMovie;
        final SavedShow fSeries = activeSeries;

        bindTrackingRow(
                R.id.rowCurrentBook, R.id.imgCurrentBook, R.id.txtCurrentBook,
                fBook != null ? fBook.title : null,
                fBook != null ? fBook.thumbnail : null,
                false,
                fBook != null ? v -> openBookDetail(fBook) : null
        );

        String movieTitle = fActiveMovie != null ? fActiveMovie.title
                : fShowMovie != null ? fShowMovie.title : null;
        String moviePoster = fActiveMovie != null ? buildPosterUrl(fActiveMovie.thumbnail)
                : fShowMovie != null ? buildPosterUrl(fShowMovie.thumbnail) : null;

        View.OnClickListener movieClick = null;
        if (fActiveMovie != null) {
            movieClick = v -> openMovieDetail(fActiveMovie);
        } else if (fShowMovie != null) {
            movieClick = v -> {
                Intent i = new Intent(requireContext(), ShowDetailsActivity.class);
                i.putExtra("tv_id", fShowMovie.showId);
                startActivity(i);
            };
        }

        bindTrackingRow(
                R.id.rowCurrentMovie, R.id.imgCurrentMovie, R.id.txtCurrentMovie,
                movieTitle, moviePoster, false, movieClick
        );

        // Series row
        bindTrackingRow(
                R.id.rowCurrentSeries, R.id.imgCurrentSeries, R.id.txtCurrentSeries,
                fSeries != null ? fSeries.title : null,
                fSeries != null ? buildPosterUrl(fSeries.thumbnail) : null,
                false,
                fSeries != null ? v -> {
                    Intent i = new Intent(requireContext(), ShowDetailsActivity.class);
                    i.putExtra("tv_id", fSeries.showId);
                    startActivity(i);
                } : null
        );
    }

    private void bindTrackingRow(int rowId, int imgId, int txtId,
                                 String title, String imageUrl,
                                 boolean isTmdb,
                                 View.OnClickListener click) {
        View row = root.findViewById(rowId);
        ImageView img = root.findViewById(imgId);
        TextView txt = root.findViewById(txtId);
        if (row == null || img == null || txt == null) return;

        if (title != null) {
            txt.setText(title);
            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_profile_placeholder)
                        .error(R.drawable.ic_profile_placeholder)
                        .into(img);
            } else {
                img.setImageResource(R.drawable.ic_profile_placeholder);
            }
            row.setClickable(click != null);
            row.setFocusable(click != null);
            row.setOnClickListener(click);
        } else {
            if (txtId == R.id.txtCurrentBook) txt.setText("No active book");
            else if (txtId == R.id.txtCurrentMovie) txt.setText("No active movie");
            else txt.setText("No active series");
            img.setImageDrawable(null);
            row.setClickable(false);
            row.setFocusable(false);
            row.setOnClickListener(null);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Recent Activity
    private void bindRecentActivity(HomeViewModel.HomeData d) {
        List<RecentEntry> entries = new ArrayList<>();

        for (SavedBook b : d.books) {
            if ("COMPLETED".equals(b.status) && b.endDate != null && !b.endDate.isEmpty()) {
                final SavedBook fb = b;
                entries.add(new RecentEntry(parseDate(b.endDate),
                        "📖  " + b.title, "Finished book",
                        v -> openBookDetail(fb)));
            }
        }
        for (MovieWatchHistory mh : d.watchHistory) {
            if (mh.date != null && !mh.date.isEmpty()) {
                SavedMovie fm = findMovieById(d.movies, mh.movieId);
                SavedShow fs = (fm == null) ? findShowMovieById(d.shows, mh.movieId) : null;

                String title = fm != null ? fm.title
                        : fs != null ? fs.title : "Movie";

                View.OnClickListener click = null;
                if (fm != null) {
                    final SavedMovie ffm = fm;
                    click = v -> openMovieDetail(ffm);
                } else if (fs != null) {
                    final int sid = fs.showId;
                    click = v -> {
                        Intent i = new Intent(requireContext(), ShowDetailsActivity.class);
                        i.putExtra("tv_id", sid);
                        startActivity(i);
                    };
                }

                entries.add(new RecentEntry(parseDate(mh.date),
                        (mh.rewatch ? "🔄  " : "🎬  ") + title,
                        mh.rewatch ? "Rewatched" : "Watched",
                        click));
            }
        }
        for (SavedShow s : d.shows) {
            if ("MOVIE".equals(s.type) && !s.isDropped
                    && s.rewatchedDate != null && !s.rewatchedDate.isEmpty()) {
                final int sid = s.showId;
                entries.add(new RecentEntry(parseDate(s.rewatchedDate),
                        "🎬  " + s.title, "Watched",
                        v -> {
                            Intent i = new Intent(requireContext(), ShowDetailsActivity.class);
                            i.putExtra("tv_id", sid);
                            startActivity(i);
                        }));
            }
        }

        for (SavedShow s : d.shows) {
            if ("SHOW".equals(s.type)
                    && s.rewatchedDate != null && !s.rewatchedDate.isEmpty()) {
                final int sid = s.showId;
                entries.add(new RecentEntry(parseDate(s.rewatchedDate),
                        "📺  " + s.title, "Finished series",
                        v -> {
                            Intent i = new Intent(requireContext(), ShowDetailsActivity.class);
                            i.putExtra("tv_id", sid);
                            startActivity(i);
                        }));
            }
        }

        entries.sort((a, b) -> {
            if (a.date == null && b.date == null) return 0;
            if (a.date == null) return 1;
            if (b.date == null) return -1;
            return b.date.compareTo(a.date);
        });

        LinearLayout container = root.findViewById(R.id.recentActivityContainer);
        TextView txtEmpty = root.findViewById(R.id.txtEmptyRecent);
        if (container == null || txtEmpty == null) return;

        while (container.getChildCount() > 1) container.removeViewAt(1);

        if (entries.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }
        txtEmpty.setVisibility(View.GONE);

        float dp = requireContext().getResources().getDisplayMetrics().density;
        int shown = Math.min(5, entries.size());
        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH);

        for (int i = 0; i < shown; i++) {
            RecentEntry entry = entries.get(i);

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = (int) (10 * dp);
            row.setLayoutParams(rowLp);
            if (entry.click != null) {
                row.setClickable(true);
                row.setFocusable(true);
                row.setOnClickListener(entry.click);
            }

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(entry.label);
            tvTitle.setTextSize(14f);
            tvTitle.setTextColor(0xFF3B2A1A);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(tvTitle);

            TextView tvSub = new TextView(requireContext());
            String dateStr = entry.date != null ? sdf.format(entry.date) : "";
            tvSub.setText(entry.sub + (dateStr.isEmpty() ? "" : "  ·  " + dateStr));
            tvSub.setTextSize(11f);
            tvSub.setTextColor(0xFFA08060);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = (int) (2 * dp);
            tvSub.setLayoutParams(subLp);
            row.addView(tvSub);

            if (i < shown - 1) {
                View div = new View(requireContext());
                LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, (int) (1 * dp));
                divLp.topMargin = (int) (10 * dp);
                div.setLayoutParams(divLp);
                div.setBackgroundColor(0xFFF0EBE3);
                row.addView(div);
            }

            container.addView(row);
        }
    }

    private static class RecentEntry {
        Date date;
        String label, sub;
        View.OnClickListener click;

        RecentEntry(Date d, String l, String s, View.OnClickListener c) {
            date = d;
            label = l;
            sub = s;
            click = c;
        }
    }


    private void setupCollapsibles() {
        setupSection(R.id.headerMonth, R.id.bodyMonth, R.id.arrowMonth,
                () -> monthExpanded, v -> monthExpanded = v);
        setupSection(R.id.headerYear, R.id.bodyYear, R.id.arrowYear,
                () -> yearExpanded, v -> yearExpanded = v);
        setupSection(R.id.headerTracking, R.id.bodyTracking, R.id.arrowTracking,
                () -> trackingExpanded, v -> trackingExpanded = v);
        setupSection(R.id.headerRecent, R.id.bodyRecent, R.id.arrowRecent,
                () -> recentExpanded, v -> recentExpanded = v);
    }

    @FunctionalInterface
    interface BoolGetter {
        boolean get();
    }

    @FunctionalInterface
    interface BoolSetter {
        void set(boolean v);
    }

    private void setupSection(int headerId, int bodyId, int arrowId,
                              BoolGetter getter, BoolSetter setter) {
        View header = root.findViewById(headerId);
        View body = root.findViewById(bodyId);
        ImageView arrow = root.findViewById(arrowId);
        if (header == null || body == null) return;

        header.setOnClickListener(v -> {
            boolean now = !getter.get();
            setter.set(now);
            body.setVisibility(now ? View.VISIBLE : View.GONE);
            if (arrow != null) arrow.setRotation(now ? 0f : 180f);
        });
        body.setVisibility(getter.get() ? View.VISIBLE : View.GONE);
        if (arrow != null) arrow.setRotation(getter.get() ? 0f : 180f);
    }

    private void openBookDetail(SavedBook b) {
        BookModel book = new BookModel(b.title, b.author, b.thumbnail, b.description, b.genre);
        book.bookId = b.bookId;
        Intent i = new Intent(requireContext(), BookDetailsActivity.class);
        i.putExtra("book", book);
        startActivity(i);
    }

    private void openMovieDetail(SavedMovie m) {
        int mid = 0;
        try {
            mid = Integer.parseInt(m.movieId);
        } catch (Exception ignored) {
        }
        MovieModel movie = new MovieModel(mid, m.title, "", m.thumbnail, "");
        Intent i = new Intent(requireContext(), MovieDetailsActivity.class);
        i.putExtra("movie", movie);
        startActivity(i);
    }

    private void setText(int id, String text) {
        TextView tv = root.findViewById(id);
        if (tv != null) tv.setText(text);
    }

    private void setProgress(int id, int max, int progress) {
        ProgressBar pb = root.findViewById(id);
        if (pb != null) {
            pb.setMax(max);
            pb.setProgress(progress);
        }
    }

    private String buildPosterUrl(String path) {
        if (path == null || path.isEmpty()) return null;
        if (path.startsWith("http")) return path;
        return "https://image.tmdb.org/t/p/w185" + path;
    }


    private SavedMovie findMovieById(List<SavedMovie> movies, String id) {
        for (SavedMovie m : movies)
            if (m.movieId != null && m.movieId.equals(id)) return m;
        return null;
    }

    private SavedShow findShowMovieById(List<SavedShow> shows, String movieId) {
        for (SavedShow s : shows)
            if ("MOVIE".equals(s.type) && String.valueOf(s.showId).equals(movieId)) return s;
        return null;
    }

    private boolean matchesMonthYear(String dateStr, int month, int year) {
        Date d = parseDate(dateStr);
        if (d == null) return false;
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month;
    }

    private int yearOf(String dateStr) {
        Date d = parseDate(dateStr);
        if (d == null) return -1;
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.YEAR);
    }

    private int compareDatesDesc(String a, String b) {
        Date da = parseDate(a), db = parseDate(b);
        if (da == null && db == null) return 0;
        if (da == null) return 1;
        if (db == null) return -1;
        return db.compareTo(da);
    }

    private Date parseDate(String s) {
        if (s == null || s.isEmpty()) return null;
        for (String fmt : new String[]{"MMM dd, yyyy", "MMM d, yyyy", "yyyy-MM-dd", "yyyy-M-d"}) {
            try {
                Date d = new SimpleDateFormat(fmt, Locale.ENGLISH).parse(s);
                if (d != null) return d;
            } catch (ParseException ignored) {
            }
        }
        return null;
    }

    private String monthLabel(int month0, int year) {
        String[] names = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        return names[month0] + " " + year;
    }
}
