package com.rr.myapplication.calendar;

import java.util.List;
import java.util.Map;

public class CalendarDayData {

    public final List<CalendarEntry> entries;
    public final Map<String, Integer> logCounts;

    public CalendarDayData(List<CalendarEntry> entries, Map<String, Integer> logCounts) {
        this.entries   = entries;
        this.logCounts = logCounts;
    }

    public int getLogCount(String itemId, List<CalendarEntry.TagType> tagTypes) {
        Integer c = logCounts.get(itemId);
        return c != null ? c : 1;
    }
}