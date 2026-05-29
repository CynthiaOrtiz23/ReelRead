package com.rr.myapplication.model;

public class TvModel {

    public int showId;

    public String name;
    public String overview;
    public String posterPath;
    public String firstAirDate;

    public TvModel(
            int showId,
            String name,
            String overview,
            String posterPath,
            String firstAirDate
    ) {
        this.showId = showId;
        this.name = name;
        this.overview = overview;
        this.posterPath = posterPath;
        this.firstAirDate = firstAirDate;
    }
}