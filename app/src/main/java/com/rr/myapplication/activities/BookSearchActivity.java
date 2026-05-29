package com.rr.myapplication.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.rr.myapplication.R;
import com.rr.myapplication.adapter.BookAdapter;
import com.rr.myapplication.model.BookModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;

public class BookSearchActivity extends AppCompatActivity {

    RecyclerView recyclerBooks;
    EditText etSearchBook;
    TextView txtEmpty;
    ImageView btnBack;
    ArrayList<BookModel> bookList;
    BookAdapter adapter;
    RequestQueue queue;

    String API_KEY = "AIzaSyAgD02_baS-DHcLWSGPoVmFe9E9EF96RTI";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_book_search);
        initViews();
        setupRecycler();
        setupClicks();
    }

    private void initViews() {
        recyclerBooks = findViewById(R.id.recyclerBooks);
        etSearchBook  = findViewById(R.id.etSearchBook);
        txtEmpty      = findViewById(R.id.txtEmpty);
        btnBack       = findViewById(R.id.btnBack);
        queue         = Volley.newRequestQueue(this);
    }

    private void setupRecycler() {
        bookList = new ArrayList<>();
        adapter  = new BookAdapter(bookList);
        recyclerBooks.setLayoutManager(new LinearLayoutManager(this));
        recyclerBooks.setAdapter(adapter);
    }

    private void setupClicks() {
        btnBack.setOnClickListener(v -> finish());

        etSearchBook.addTextChangedListener(new android.text.TextWatcher() {
            private final android.os.Handler handler = new android.os.Handler();
            private Runnable workRunnable;

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(android.text.Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (workRunnable != null) handler.removeCallbacks(workRunnable);
                workRunnable = () -> {
                    String query = s.toString().trim();
                    if (query.isEmpty()) {
                        bookList.clear();
                        adapter.notifyDataSetChanged();
                        txtEmpty.setVisibility(View.GONE);
                    } else {
                        searchBooks(query);
                    }
                };
                handler.postDelayed(workRunnable, 500);
            }
        });
    }

    private void searchBooks(String query) {
        try {
            bookList.clear();
            adapter.notifyDataSetChanged();
            txtEmpty.setVisibility(View.GONE);

            String encoded = URLEncoder.encode(query, "UTF-8");
            String url = "https://www.googleapis.com/books/v1/volumes?q="
                    + encoded + "&maxResults=20&key=" + API_KEY;

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.GET, url, null,
                    response -> {
                        try {
                            JSONArray items = response.optJSONArray("items");
                            if (items == null || items.length() == 0) {
                                txtEmpty.setVisibility(View.VISIBLE);
                                return;
                            }

                            for (int i = 0; i < items.length(); i++) {
                                JSONObject item       = items.getJSONObject(i);
                                JSONObject volumeInfo = item.getJSONObject("volumeInfo");

                                String bookId = item.optString("id", "");

                                String title  = volumeInfo.optString("title", "No Title");
                                String author = "Unknown Author";
                                JSONArray authors = volumeInfo.optJSONArray("authors");
                                if (authors != null && authors.length() > 0)
                                    author = authors.getString(0);

                                String thumbnail = "";
                                JSONObject imageLinks = volumeInfo.optJSONObject("imageLinks");
                                if (imageLinks != null) {
                                    if (imageLinks.has("thumbnail"))
                                        thumbnail = imageLinks.optString("thumbnail");
                                    else if (imageLinks.has("smallThumbnail"))
                                        thumbnail = imageLinks.optString("smallThumbnail");
                                }
                                if (thumbnail != null)
                                    thumbnail = thumbnail.replace("http://", "https://");

                                String description = volumeInfo.optString("description",
                                        "No description available");

                                String genre = "Unknown";
                                JSONArray categories = volumeInfo.optJSONArray("categories");
                                if (categories != null && categories.length() > 0) {
                                    LinkedHashSet<String> cleanGenres = new LinkedHashSet<>();
                                    for (int x = 0; x < categories.length(); x++) {
                                        String raw = categories.optString(x);
                                        if (raw == null) continue;
                                        for (String part : raw.split("/")) {
                                            String cleaned = part.trim();
                                            if (!cleaned.isEmpty()) cleanGenres.add(cleaned);
                                        }
                                    }
                                    genre = String.join(", ", cleanGenres);
                                }

                                BookModel book = new BookModel(title, author, thumbnail,
                                        description, genre);
                                book.bookId = bookId;

                                bookList.add(book);
                            }
                            adapter.notifyDataSetChanged();

                        } catch (Exception e) {
                            e.printStackTrace();
                            txtEmpty.setVisibility(View.VISIBLE);
                        }
                    },
                    error -> {
                        Log.e("BOOK_ERROR", error.toString());
                        txtEmpty.setVisibility(View.VISIBLE);
                    }
            );
            queue.add(request);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}