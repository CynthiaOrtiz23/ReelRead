package com.rr.myapplication.model;

public class WatchHistoryModel {

    private String date;
    private boolean rewatch;

    public WatchHistoryModel(String date, boolean rewatch) {
        this.date = date;
        this.rewatch = rewatch;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public boolean isRewatch() {
        return rewatch;
    }

    public void setRewatch(boolean rewatch) {
        this.rewatch = rewatch;
    }
}