package com.rr.myapplication.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.flexbox.FlexboxLayout;
import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.database.SavedBook;
import com.rr.myapplication.database.SavedBookDao;
import com.rr.myapplication.model.BookModel;

import java.util.Calendar;

public class BookDetailsActivity extends AppCompatActivity {

    ImageView btnBack, btnBookAdd, imgCover, clearStartDate, clearEndDate;
    TextView  txtTitle, txtAuthor, txtDescription, txtrating;
    RatingBar ratingBar;
    EditText  etStartDate, etEndDate, etNote;
    Button    btnStatus;
    FlexboxLayout layoutGenres;

    SavedBookDao dao;
    BookModel    book;

    String  selectedStatus = null;
    boolean loadComplete = false;
    boolean hasChanges   = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_details);

        dao = AppDatabase.getDatabase(this).savedBookDao();

        initViews();
        loadBook();
        setupDates();
        setupClearButtons();
    }

    private void initViews() {
        btnBack        = findViewById(R.id.btnBack);
        btnBookAdd     = findViewById(R.id.btnBookAdd);
        imgCover       = findViewById(R.id.imgCover);
        txtTitle       = findViewById(R.id.txtTitle);
        txtAuthor      = findViewById(R.id.txtAuthor);
        txtDescription = findViewById(R.id.txtDescription);
        layoutGenres   = findViewById(R.id.layoutGenres);
        ratingBar      = findViewById(R.id.ratingBar);
        txtrating      = findViewById(R.id.txtrating);
        etStartDate    = findViewById(R.id.etStartDate);
        etEndDate      = findViewById(R.id.etEndDate);
        etNote         = findViewById(R.id.etNote);
        clearStartDate = findViewById(R.id.btnClearStart);
        clearEndDate   = findViewById(R.id.btnClearEnd);
        btnStatus      = findViewById(R.id.btnStatus);

        txtrating.setText("0.0 / 10");
        ratingBar.setStepSize(0.5f);

        // FIX: only mark dirty after load is complete, so initial population is ignored
        ratingBar.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            txtrating.setText(String.format("%.1f / 10", rating));
            if (loadComplete) hasChanges = true;
        });

        btnBookAdd.setOnClickListener(v -> saveBook());
        btnBack.setOnClickListener(v -> handleBackPress());
        btnStatus.setOnClickListener(v -> showStatusDialog());
    }

    // ── Status  ────────────────────────────────────────────────────────
    private String normalizeStatus(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        switch (raw.toUpperCase()) {
            case "READING":   return "READING";
            case "COMPLETED": return "COMPLETED";
            case "DROPPED":   return "DROPPED";
            default:          return "PLANNING";
        }
    }

    private void applyStatusButton(String status) {
        if (status == null) { btnStatus.setText("Select Status"); return; }
        switch (status) {
            case "READING":   btnStatus.setText("📖 Reading");   break;
            case "COMPLETED": btnStatus.setText("✅ Completed"); break;
            case "DROPPED":   btnStatus.setText("❌ Dropped");   break;
            default:          btnStatus.setText("📚 TBR");       break;
        }
    }

    // ── Load ──────────────────────────────────────────────────────────────────
    private void loadBook() {
        book = (BookModel) getIntent().getSerializableExtra("book");
        if (book == null) return;

        txtTitle.setText(book.title);
        txtAuthor.setText(book.author);

        String safeBookId = (book.bookId != null && !book.bookId.isEmpty())
                ? book.bookId
                : book.title + "_" + book.author;

        new Thread(() -> {
            SavedBook existingBook = dao.getBookByBookId(safeBookId);
            runOnUiThread(() -> {
                if (existingBook != null) {
                    ratingBar.setRating(existingBook.rating);
                    txtrating.setText(String.format("%.1f / 10", existingBook.rating));
                    etNote.setText(existingBook.note);
                    etStartDate.setText(existingBook.startDate != null ? existingBook.startDate : "");
                    etEndDate.setText(existingBook.endDate     != null ? existingBook.endDate   : "");
                    selectedStatus = normalizeStatus(existingBook.status);
                } else {
                    selectedStatus = null;
                }
                applyStatusButton(selectedStatus);

                loadComplete = true;
            });
        }).start();

        layoutGenres.removeAllViews();
        String rawGenres = book.genre == null ? "" : book.genre;
        java.util.LinkedHashSet<String> uniqueGenres = new java.util.LinkedHashSet<>();
        for (String g : rawGenres.split(",|/")) {
            String cleaned = g.trim();
            if (!cleaned.isEmpty()) uniqueGenres.add(cleaned);
        }
        for (String genre : uniqueGenres) {
            TextView chip = (TextView) getLayoutInflater()
                    .inflate(R.layout.chip_item, layoutGenres, false);
            chip.setText(genre.toUpperCase());
            layoutGenres.addView(chip);
        }

        String fullDescription = (book.description == null || book.description.isEmpty())
                ? "No description available"
                : book.description;

        if (fullDescription.length() > 250) {
            String shortText = fullDescription.substring(0, 250);
            setCollapsedDescription(shortText, fullDescription);
            txtDescription.setOnClickListener(v -> {
                if (txtDescription.getText().toString().contains("See More")) {
                    setExpandedDescription(shortText, fullDescription);
                } else {
                    setCollapsedDescription(shortText, fullDescription);
                }
            });
        } else {
            txtDescription.setText(fullDescription);
        }

        Glide.with(this).load(book.thumbnail).into(imgCover);
    }

    private void setCollapsedDescription(String shortText, String full) {
        android.text.SpannableString s = new android.text.SpannableString(shortText + "... See More");
        s.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.dark_brown)),
                s.length() - 8, s.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        txtDescription.setText(s);
    }

    private void setExpandedDescription(String shortText, String full) {
        android.text.SpannableString s = new android.text.SpannableString(full + "\n\nSee Less");
        s.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.dark_brown)),
                s.length() - 8, s.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        txtDescription.setText(s);
    }

    // ── Dates ─────────────────────────────────────────────────────────────────
    private void setupDates() {
        etStartDate.setOnClickListener(v -> showStartDatePicker());
        etEndDate.setOnClickListener(v -> showEndDatePicker());
    }

    private void showStartDatePicker() {
        Calendar c = Calendar.getInstance();
        DatePickerDialog d = new DatePickerDialog(this,
                (view, y, m, day) -> {
                    etStartDate.setText(String.format("%04d-%02d-%02d", y, m + 1, day));
                    if (!etEndDate.getText().toString().isEmpty()) validateDatesOrClearEnd();
                    updateStatusFromDates();
                    hasChanges = true;
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        d.show();
    }

    private void showEndDatePicker() {
        if (etStartDate.getText().toString().isEmpty()) {
            Toast.makeText(this, "Select a start date first", Toast.LENGTH_SHORT).show();
            return;
        }
        Calendar c = Calendar.getInstance();
        DatePickerDialog d = new DatePickerDialog(this,
                (view, y, m, day) -> {
                    etEndDate.setText(String.format("%04d-%02d-%02d", y, m + 1, day));
                    updateStatusFromDates();
                    hasChanges = true;
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        try {
            String[] s = etStartDate.getText().toString().split("-");
            Calendar start = Calendar.getInstance();
            start.set(Integer.parseInt(s[0]), Integer.parseInt(s[1]) - 1, Integer.parseInt(s[2]));
            d.getDatePicker().setMinDate(start.getTimeInMillis());
        } catch (Exception ignored) {}
        d.show();
    }

    private void setupClearButtons() {
        clearStartDate.setOnClickListener(v -> {
            etStartDate.setText("");
            etEndDate.setText("");
            updateStatusFromDates();
            hasChanges = true;
        });
        clearEndDate.setOnClickListener(v -> {
            etEndDate.setText("");
            updateStatusFromDates();
            hasChanges = true;
        });
    }

    // ── Status ────────────────────────────────────────────────────────────────

    private void updateStatusFromDates() {
        if ("DROPPED".equals(selectedStatus)) return;

        String start = etStartDate.getText().toString().trim();
        String end   = etEndDate.getText().toString().trim();

        if (!start.isEmpty() && !end.isEmpty()) {
            selectedStatus = "COMPLETED";
        } else if (!start.isEmpty()) {
            selectedStatus = "READING";
        } else {
            if (selectedStatus != null) selectedStatus = "PLANNING";
        }
        applyStatusButton(selectedStatus);
    }

    private void showStatusDialog() {
        String[] labels = { "📚 TBR", "📖 Reading", "✅ Completed", "❌ Dropped" };
        String[] values = { "PLANNING", "READING", "COMPLETED", "DROPPED" };

        int current = 0;
        if (selectedStatus != null) {
            for (int i = 0; i < values.length; i++) {
                if (values[i].equals(selectedStatus)) { current = i; break; }
            }
        }

        final int[] pick = { current };

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Reading Status")
                .setSingleChoiceItems(labels, current, (dialog, which) -> pick[0] = which)
                .setPositiveButton("OK", (dialog, which) -> {
                    selectedStatus = values[pick[0]];
                    applyStatusButton(selectedStatus);

                    String today = String.format("%04d-%02d-%02d",
                            Calendar.getInstance().get(Calendar.YEAR),
                            Calendar.getInstance().get(Calendar.MONTH) + 1,
                            Calendar.getInstance().get(Calendar.DAY_OF_MONTH));

                    switch (selectedStatus) {
                        case "PLANNING":
                            etStartDate.setText("");
                            etEndDate.setText("");
                            break;
                        case "READING":
                            if (etStartDate.getText().toString().isEmpty())
                                etStartDate.setText(today);
                            etEndDate.setText("");
                            break;
                        case "COMPLETED":
                            if (etStartDate.getText().toString().isEmpty())
                                etStartDate.setText(today);
                            etEndDate.setText(today);
                            break;
                        case "DROPPED":
                            if (etStartDate.getText().toString().isEmpty())
                                etStartDate.setText(today);
                            etEndDate.setText("");
                            break;
                    }
                    hasChanges = true;
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    private void saveBook() {
        if (!hasChanges) {
            Toast.makeText(this, "No changes made", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean hasRating = ratingBar.getRating() > 0;
        boolean hasNote   = !etNote.getText().toString().trim().isEmpty();
        if ((hasRating || hasNote) && etStartDate.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Please add a start date before saving a rating or note", Toast.LENGTH_LONG).show();
            return;
        }

        if (!validateDates()) return;

        String safeBookId = (book.bookId != null && !book.bookId.isEmpty())
                ? book.bookId
                : book.title + "_" + book.author;

        new Thread(() -> {
            SavedBook saved = dao.getBookByBookId(safeBookId);
            if (saved == null) {
                saved = new SavedBook();
                saved.bookId = safeBookId;
            }

            saved.title       = book.title;
            saved.author      = book.author;
            saved.thumbnail   = book.thumbnail;
            saved.description = book.description;
            saved.genre       = book.genre;
            saved.rating      = ratingBar.getRating();
            saved.note        = etNote.getText().toString();
            saved.startDate   = etStartDate.getText().toString();
            saved.endDate     = etEndDate.getText().toString();
            saved.status      = (selectedStatus != null) ? selectedStatus : "PLANNING";

            dao.upsert(saved);

            final SavedBook finalSaved = saved;
            runOnUiThread(() -> {
                hasChanges = false;
                Toast.makeText(this, "Book saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        }).start();
    }

    // ── Validation ────────────────────────────────────────────────────────────
    private boolean validateDates() {
        String start = etStartDate.getText().toString().trim();
        String end   = etEndDate.getText().toString().trim();
        if (end.isEmpty()) return true;
        try {
            String[] s = start.split("-"), e = end.split("-");
            Calendar startCal = Calendar.getInstance(), endCal = Calendar.getInstance(),
                    now = Calendar.getInstance();
            startCal.set(Integer.parseInt(s[0]), Integer.parseInt(s[1]) - 1, Integer.parseInt(s[2]));
            endCal.set(Integer.parseInt(e[0]),   Integer.parseInt(e[1]) - 1, Integer.parseInt(e[2]));
            if (startCal.after(now) || endCal.after(now)) {
                Toast.makeText(this, "Future dates not allowed", Toast.LENGTH_SHORT).show();
                return false;
            }
            if (endCal.before(startCal)) {
                Toast.makeText(this, "End date cannot be before start date", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (Exception ignored) { return false; }
        return true;
    }

    private void validateDatesOrClearEnd() {
        if (!validateDates()) etEndDate.setText("");
    }

    private void handleBackPress() {
        if (!hasChanges) { finish(); return; }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Unsaved Changes")
                .setMessage("Do you want to save before leaving?")
                .setPositiveButton("Save",  (d, w) -> saveBook())
                .setNegativeButton("Leave", (d, w) -> finish())
                .setNeutralButton("Cancel", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        handleBackPress();
    }
}