package com.rr.myapplication.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.rr.myapplication.R;
import com.rr.myapplication.activities.BookDetailsActivity;
import com.rr.myapplication.activities.MovieDetailsActivity;
import com.rr.myapplication.activities.ShowDetailsActivity;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedMovie;
import com.rr.myapplication.library.LibraryAdapter;
import com.rr.myapplication.library.LibraryItem;
import com.rr.myapplication.library.LibraryViewModel;
import com.rr.myapplication.library.LibraryViewModel.SortMode;
import com.rr.myapplication.library.LibraryViewModel.Tab;
import com.rr.myapplication.model.BookModel;
import com.rr.myapplication.model.MovieModel;

import java.util.List;

public class LibraryFragment extends Fragment {

    // ── Views ──────────────────────────────────────────────────────────────
    private TextView txtLibraryCount;
    private EditText etSearch;
    private ImageView btnClearSearch;

    private TextView tabAll, tabBooks, tabMovies, tabSeries;
    private ImageView btnExport;

    private LinearLayout btnSort, btnFilterStatus;
    private TextView txtSortLabel, txtFilterLabel;
    private ImageView btnToggleGrid, btnToggleList;

    private View activeFilterScroll;
    private LinearLayout activeFilterChips;

    private RecyclerView recyclerLibrary;
    private LinearLayout emptyState;

    // ── Data ───────────────────────────────────────────────────────────────
    private LibraryViewModel viewModel;
    private LibraryAdapter adapter;

    // ── Inflate ────────────────────────────────────────────────────────────

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);
        bindViews(root);
        setupRecycler();
        setupViewModel();
        setupTabs();
        setupSearchBar();
        setupSortButton();
        setupFilterButton();
        setupViewToggle();
        setupExport();
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.loadAll();
    }

    private void bindViews(View root) {
        btnExport = root.findViewById(R.id.btnExport);
        txtLibraryCount = root.findViewById(R.id.txtLibraryCount);
        etSearch = root.findViewById(R.id.etSearch);
        btnClearSearch = root.findViewById(R.id.btnClearSearch);

        tabAll = root.findViewById(R.id.tabAll);
        tabBooks = root.findViewById(R.id.tabBooks);
        tabMovies = root.findViewById(R.id.tabMovies);
        tabSeries = root.findViewById(R.id.tabSeries);

        btnSort = root.findViewById(R.id.btnSort);
        btnFilterStatus = root.findViewById(R.id.btnFilterStatus);
        txtSortLabel = root.findViewById(R.id.txtSortLabel);
        txtFilterLabel = root.findViewById(R.id.txtFilterLabel);
        btnToggleGrid = root.findViewById(R.id.btnToggleGrid);
        btnToggleList = root.findViewById(R.id.btnToggleList);

        activeFilterScroll = root.findViewById(R.id.activeFilterScroll);
        activeFilterChips = root.findViewById(R.id.activeFilterChips);

        recyclerLibrary = root.findViewById(R.id.recyclerLibrary);
        emptyState = root.findViewById(R.id.emptyState);
    }

    private void setupRecycler() {
        adapter = new LibraryAdapter();
        adapter.setOnItemClickListener(this::openDetail);
        recyclerLibrary.setAdapter(adapter);
        setListLayout();
    }

    private void setListLayout() {
        recyclerLibrary.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter.setGridMode(false);
        btnToggleList.setBackgroundResource(R.color.dark_brown);
        btnToggleGrid.setBackgroundResource(R.color.white);
        btnToggleList.setColorFilter(getResources().getColor(R.color.cream, null));
        btnToggleGrid.setColorFilter(getResources().getColor(R.color.dark_brown, null));
    }

    private void setGridLayout() {
        recyclerLibrary.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        adapter.setGridMode(true);
        btnToggleGrid.setBackgroundResource(R.color.dark_brown);
        btnToggleList.setBackgroundResource(R.color.white);
        btnToggleGrid.setColorFilter(getResources().getColor(R.color.cream, null));
        btnToggleList.setColorFilter(getResources().getColor(R.color.dark_brown, null));
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(LibraryViewModel.class);

        viewModel.displayItems.observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
            int count = items.size();
            txtLibraryCount.setText(count + (count == 1 ? " entry" : " entries"));
            boolean empty = items.isEmpty();
            recyclerLibrary.setVisibility(empty ? View.GONE : View.VISIBLE);
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        });
    }


    private void setupTabs() {
        tabAll.setOnClickListener(v -> selectTab(Tab.ALL));
        tabBooks.setOnClickListener(v -> selectTab(Tab.BOOKS));
        tabMovies.setOnClickListener(v -> selectTab(Tab.MOVIES));
        tabSeries.setOnClickListener(v -> selectTab(Tab.SERIES));

        highlightTab(viewModel.getCurrentTab());
        updateFilterVisibility(viewModel.getCurrentTab());
    }

    private void selectTab(Tab tab) {
        viewModel.setTab(tab);
        highlightTab(tab);
        updateFilterVisibility(tab);
        txtFilterLabel.setText("All Status");
        refreshChips();
    }

    private void highlightTab(Tab activeTab) {
        resetTab(tabAll);
        resetTab(tabBooks);
        resetTab(tabMovies);
        resetTab(tabSeries);
        TextView active;
        switch (activeTab) {
            case BOOKS:
                active = tabBooks;
                break;
            case MOVIES:
                active = tabMovies;
                break;
            case SERIES:
                active = tabSeries;
                break;
            default:
                active = tabAll;
                break;
        }
        active.setBackgroundResource(R.color.dark_brown);
        active.setTextColor(getResources().getColor(R.color.cream, null));
    }

    private void resetTab(TextView tab) {
        tab.setBackgroundResource(R.color.cream);
        tab.setTextColor(getResources().getColor(R.color.dark_brown, null));
    }

    private void updateFilterVisibility(Tab tab) {
        btnFilterStatus.setVisibility(tab == Tab.ALL ? View.GONE : View.VISIBLE);
    }

    private void setupSearchBar() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                String q = s.toString();
                viewModel.setSearchQuery(q);
                btnClearSearch.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
            }
        });
        btnClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            etSearch.clearFocus();
        });
    }


    private void setupSortButton() {
        SortMode[] modes = SortMode.values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) labels[i] = modes[i].label;

        btnSort.setOnClickListener(v -> {
            int checked = viewModel.getSortMode().ordinal();
            new AlertDialog.Builder(requireContext())
                    .setTitle("Sort by")
                    .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                        viewModel.setSortMode(modes[which]);
                        txtSortLabel.setText(modes[which].label);
                        dialog.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }


    private void setupFilterButton() {
        btnFilterStatus.setOnClickListener(v -> {
            List<String> options = viewModel.getStatusOptionsForCurrentTab();
            if (options.isEmpty()) return;

            String[] arr = options.toArray(new String[0]);
            String current = viewModel.getStatusFilter();
            int checkedIndex = 0;
            for (int i = 0; i < arr.length; i++)
                if (arr[i].equalsIgnoreCase(current)) {
                    checkedIndex = i;
                    break;
                }

            new AlertDialog.Builder(requireContext())
                    .setTitle("Filter by status")
                    .setSingleChoiceItems(arr, checkedIndex, (dialog, which) -> {
                        viewModel.setStatusFilter(arr[which]);
                        txtFilterLabel.setText(arr[which]);
                        refreshChips();
                        dialog.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void refreshChips() {
        activeFilterChips.removeAllViews();
        String status = viewModel.getStatusFilter();
        boolean hasFilter = status != null && !status.equalsIgnoreCase("All Status");
        if (hasFilter) {
            activeFilterChips.addView(buildChip(status, () -> {
                viewModel.setStatusFilter("All Status");
                txtFilterLabel.setText("All Status");
                refreshChips();
            }));
        }
        activeFilterScroll.setVisibility(hasFilter ? View.VISIBLE : View.GONE);
    }

    private View buildChip(String label, Runnable onRemove) {
        LinearLayout chip = new LinearLayout(requireContext());
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setPadding(dp(10), dp(5), dp(10), dp(5));
        chip.setBackgroundResource(R.color.dark_brown);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8));
        chip.setLayoutParams(lp);

        TextView tv = new TextView(requireContext());
        tv.setText(label);
        tv.setTextSize(11);
        tv.setTextColor(getResources().getColor(R.color.cream, null));

        TextView close = new TextView(requireContext());
        close.setText("  ✕");
        close.setTextSize(11);
        close.setTextColor(getResources().getColor(R.color.cream, null));
        close.setOnClickListener(v -> onRemove.run());

        chip.addView(tv);
        chip.addView(close);
        return chip;
    }


    private void setupViewToggle() {
        btnToggleList.setOnClickListener(v -> setListLayout());
        btnToggleGrid.setOnClickListener(v -> setGridLayout());
    }

    private void openDetail(LibraryItem item) {

        if (item == null) return;

        switch (item.type) {

            case BOOK: {

                new Thread(() -> {

                    SavedBook saved = AppDatabase.getDatabase(requireContext())
                            .savedBookDao()
                            .getById(item.id);

                    if (saved == null) return;

                    BookModel book = new BookModel(
                            saved.title,
                            saved.author,
                            saved.thumbnail,
                            saved.description,
                            saved.genre
                    );

                    book.bookId = saved.bookId;

                    requireActivity().runOnUiThread(() -> {

                        Intent intent = new Intent(
                                requireContext(),
                                BookDetailsActivity.class
                        );

                        intent.putExtra("book", book);
                        startActivity(intent);

                    });

                }).start();

                break;
            }

            case MOVIE: {

                new Thread(() -> {

                    SavedMovie saved = AppDatabase.getDatabase(requireContext())
                            .movieDao()
                            .getById(item.id);

                    if (saved == null) return;

                    int movieId = 0;

                    try {
                        movieId = Integer.parseInt(saved.movieId);
                    } catch (Exception ignored) {
                    }

                    MovieModel movie = new MovieModel(
                            movieId,
                            saved.title,
                            "",
                            saved.thumbnail,
                            ""
                    );

                    // optional
                    movie.genres = "";

                    requireActivity().runOnUiThread(() -> {

                        Intent intent = new Intent(
                                requireContext(),
                                MovieDetailsActivity.class
                        );

                        intent.putExtra("movie", movie);
                        startActivity(intent);

                    });

                }).start();

                break;
            }

            case SERIES: {

                int tvId;

                try {
                    tvId = Integer.parseInt(item.id);
                } catch (NumberFormatException e) {
                    return;
                }

                Intent intent = new Intent(
                        requireContext(),
                        ShowDetailsActivity.class
                );

                intent.putExtra("tv_id", tvId);

                startActivity(intent);

                break;
            }
        }
    }
    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }

    private void setupExport() {
        btnExport.setOnClickListener(v -> {
            String[] options = {"Export current list as CSV",
                    "Export current list as JSON"};
            new AlertDialog.Builder(requireContext())
                    .setTitle("Options")
                    .setItems(options, (dialog, which) -> {
                        List<LibraryItem> items = viewModel.displayItems.getValue();
                        if (items == null || items.isEmpty()) {
                            Toast.makeText(requireContext(),
                                    "Nothing to export", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        boolean asCsv = (which == 0);
                        new Thread(() -> {
                            List<ExportRow> rows = buildExportRows(items);
                            String content = asCsv ? buildCsv(rows) : buildJson(rows);
                            String fileName = asCsv ? "library.csv" : "library.json";
                            String mime = asCsv ? "text/csv" : "application/json";
                            requireActivity().runOnUiThread(
                                    () -> shareText(content, fileName, mime));
                        }).start();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private static class ExportRow {
        String type;
        String title;
        String author;
        String genres;
        String status;
        String year;
        String rating;
        String notes;
    }

    private List<ExportRow> buildExportRows(List<LibraryItem> items) {
        AppDatabase db = AppDatabase.getDatabase(requireContext());
        List<ExportRow> rows = new java.util.ArrayList<>();

        for (LibraryItem item : items) {
            ExportRow row = new ExportRow();
            row.type = item.type.name();

            try {
                switch (item.type) {

                    case BOOK: {
                        SavedBook b = db.savedBookDao().getById(item.id);
                        if (b == null) continue;
                        row.title = b.title;
                        row.author = b.author;
                        row.genres = safeStr(b.genre);
                        row.status = safeStr(b.status);
                        row.notes = safeStr(b.note);
                        break;
                    }

                    case MOVIE: {
                        SavedMovie m = db.movieDao().getById(item.id);
                        if (m == null) continue;
                        row.title = m.title;
                        row.status = safeStr(m.status);
                        row.notes = safeStr(m.note);
                        break;
                    }

                    case SERIES: {
                        com.rr.myapplication.database.SavedShow s =
                                db.showDao().getById(Integer.parseInt(item.id));
                        if (s == null) continue;
                        row.title = s.title;
                        row.notes = safeStr(s.note);
                        break;
                    }
                }
            } catch (Exception ignored) {
                continue;
            }

            rows.add(row);
        }
        return rows;
    }

    private String buildCsv(List<ExportRow> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("Type,Title,Author / Director,Genres,Status,Year,Rating,Notes\n");
        for (ExportRow r : rows) {
            sb.append(csvCell(r.type)).append(',');
            sb.append(csvCell(r.title)).append(',');
            sb.append(csvCell(r.author)).append(',');
            sb.append(csvCell(r.genres)).append(',');
            sb.append(csvCell(r.status)).append(',');
            sb.append(csvCell(r.year)).append(',');
            sb.append(csvCell(r.rating)).append(',');
            sb.append(csvCell(r.notes)).append('\n');
        }
        return sb.toString();
    }

    private String csvCell(String value) {
        if (value == null) value = "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String buildJson(List<ExportRow> rows) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < rows.size(); i++) {
            ExportRow r = rows.get(i);
            sb.append("  {\n");
            sb.append("    \"type\": ").append(jsonStr(r.type)).append(",\n");
            sb.append("    \"title\": ").append(jsonStr(r.title)).append(",\n");
            sb.append("    \"author\": ").append(jsonStr(r.author)).append(",\n");
            sb.append("    \"genres\": ").append(jsonStr(r.genres)).append(",\n");
            sb.append("    \"status\": ").append(jsonStr(r.status)).append(",\n");
            sb.append("    \"year\": ").append(jsonStr(r.year)).append(",\n");
            sb.append("    \"rating\": ").append(jsonStr(r.rating)).append(",\n");
            sb.append("    \"notes\": ").append(jsonStr(r.notes)).append("\n");
            sb.append("  }");
            if (i < rows.size() - 1) sb.append(',');
            sb.append('\n');
        }
        sb.append("]");
        return sb.toString();
    }

    private String jsonStr(String value) {
        if (value == null) return "null";
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                + "\"";
    }

    private void shareText(String content, String fileName, String mimeType) {
        try {
            java.io.File file = new java.io.File(
                    requireContext().getExternalCacheDir(), fileName);
            try (java.io.FileWriter fw = new java.io.FileWriter(file)) {
                fw.write(content);
            }

            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".provider",
                    file);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType(mimeType);
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "My Library Export");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Export via…"));

        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String safeStr(String s) {
        return s != null ? s : "";
    }
}