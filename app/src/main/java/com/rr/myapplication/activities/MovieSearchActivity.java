package com.rr.myapplication.activities;

import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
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
import com.rr.myapplication.adapter.MovieAdapter;
import com.rr.myapplication.adapter.TvAdapter;
import com.rr.myapplication.model.MovieModel;
import com.rr.myapplication.model.TvModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;

public class MovieSearchActivity extends AppCompatActivity {

    RecyclerView recycler;
    EditText etSearch;
    TextView txtEmpty;

    Button btnMovies, btnTv;
    ImageView btnBack;

    ArrayList<MovieModel> movieList;
    ArrayList<TvModel> tvList;

    MovieAdapter movieAdapter;
    TvAdapter tvAdapter;

    RequestQueue queue;

    boolean isMovieMode = true;

    String API_KEY = "80217f957628d332acc110add8c1f21c";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_movie_search);

        initViews();
        setupRecycler();
        setupClicks();
    }

    private void initViews() {

        recycler = findViewById(R.id.recycler);
        etSearch = findViewById(R.id.etSearch);
        txtEmpty = findViewById(R.id.txtEmpty);

        btnMovies = findViewById(R.id.btnMovies);
        btnTv = findViewById(R.id.btnTv);

        btnBack = findViewById(R.id.btnBack);

        queue = Volley.newRequestQueue(this);
    }

    private void setupRecycler() {

        movieList = new ArrayList<>();
        tvList = new ArrayList<>();

        movieAdapter = new MovieAdapter(this, movieList);
        tvAdapter = new TvAdapter(this, tvList);

        recycler.setLayoutManager(new LinearLayoutManager(this));

        recycler.setAdapter(movieAdapter);
    }

    private void setupClicks() {

        btnBack.setOnClickListener(v -> finish());

        btnMovies.setOnClickListener(v -> {

            isMovieMode = true;

            recycler.setAdapter(movieAdapter);

            setActive(btnMovies, btnTv);

            performSearch();
        });

        btnTv.setOnClickListener(v -> {

            isMovieMode = false;

            recycler.setAdapter(tvAdapter);

            setActive(btnTv, btnMovies);

            performSearch();
        });

        etSearch.addTextChangedListener(new TextWatcher() {

            private final Handler handler = new Handler();
            private Runnable runnable;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

                handler.removeCallbacks(runnable);

                runnable = () -> performSearch();

                handler.postDelayed(runnable, 500);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        etSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);

        etSearch.setOnEditorActionListener((v, actionId, event) -> {

            boolean isEnter =
                    event != null
                            && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                            && event.getAction() == KeyEvent.ACTION_DOWN;

            boolean isSearch =
                    actionId == EditorInfo.IME_ACTION_SEARCH;

            if (isEnter || isSearch) {

                performSearch();
                return true;
            }

            return false;
        });
    }

    private void performSearch() {

        String query = etSearch.getText().toString().trim();

        if (query.isEmpty()) {
            return;
        }

        searchTMDB(query);
    }

    private void searchTMDB(String query) {

        try {

            movieList.clear();
            tvList.clear();

            movieAdapter.notifyDataSetChanged();
            tvAdapter.notifyDataSetChanged();

            txtEmpty.setVisibility(View.GONE);

            String encoded = URLEncoder.encode(query, "UTF-8");

            String type = isMovieMode ? "movie" : "tv";

            String url =
                    "https://api.themoviedb.org/3/search/"
                            + type
                            + "?api_key="
                            + API_KEY
                            + "&query="
                            + encoded;

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.GET,
                    url,
                    null,

                    response -> {

                        try {

                            JSONArray results = response.getJSONArray("results");

                            if (results.length() == 0) {
                                txtEmpty.setVisibility(View.VISIBLE);
                                return;
                            }

                            for (int i = 0; i < results.length(); i++) {

                                JSONObject obj = results.getJSONObject(i);

                                int id = obj.getInt("id");

                                String overview =
                                        obj.optString(
                                                "overview",
                                                "No description available"
                                        );

                                String posterPath =
                                        obj.optString("poster_path", "");

                                double rating =
                                        obj.optDouble("vote_average", 0);

                                if (isMovieMode) {

                                    String title =
                                            obj.optString(
                                                    "title",
                                                    "No Title"
                                            );

                                    String releaseDate =
                                            obj.optString(
                                                    "release_date",
                                                    "Unknown"
                                            );

                                    MovieModel movie = new MovieModel(
                                            id,
                                            title,
                                            overview,
                                            posterPath,
                                            releaseDate
                                    );

                                    movieList.add(movie);

                                } else {

                                    String name =
                                            obj.optString(
                                                    "name",
                                                    "No Title"
                                            );

                                    String firstAirDate =
                                            obj.optString(
                                                    "first_air_date",
                                                    "Unknown"
                                            );

                                    TvModel tv = new TvModel(
                                            id,
                                            name,
                                            overview,
                                            posterPath,
                                            firstAirDate
                                    );

                                    tvList.add(tv);
                                }
                            }

                            if (isMovieMode) {
                                movieAdapter.notifyDataSetChanged();
                            } else {
                                tvAdapter.notifyDataSetChanged();
                            }

                        } catch (Exception e) {

                            e.printStackTrace();
                            txtEmpty.setVisibility(View.VISIBLE);
                        }
                    },

                    error -> {

                        Log.e("TMDB_ERROR", error.toString());

                        txtEmpty.setVisibility(View.VISIBLE);
                    }
            );

            queue.add(request);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setActive(Button active, Button inactive) {

        active.setBackgroundResource(R.drawable.bg_filter_selected);
        active.setTextColor(getResources().getColor(android.R.color.white));

        inactive.setBackgroundResource(R.drawable.bg_filter_unselected);
        inactive.setTextColor(getResources().getColor(R.color.dark_brown));
    }
}