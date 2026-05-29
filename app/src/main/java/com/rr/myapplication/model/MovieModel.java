package com.rr.myapplication.model;

import java.io.Serializable;
import java.util.List;

public class MovieModel implements Serializable {

    public int movieId;
    public String title;
    public String overview;
    public String genres;
    public String posterPath;
    public String releaseDate;

    public MovieModel(
            int movieId,
            String title,
            String overview,
            String posterPath,
            String releaseDate
    ) {
        this.movieId = movieId;
        this.title = title;
        this.overview = overview;
        this.posterPath = posterPath;
        this.releaseDate = releaseDate;
    }
}