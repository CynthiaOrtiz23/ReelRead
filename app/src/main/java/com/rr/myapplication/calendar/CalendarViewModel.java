package com.rr.myapplication.calendar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.Calendar;
import java.util.Map;

public class CalendarViewModel extends AndroidViewModel {

    private final CalendarRepository repo;
    private final MutableLiveData<int[]> yearMonth = new MutableLiveData<>(); // ← add field
    public final LiveData<Map<String, CalendarDayData>> calendarData;

    public CalendarViewModel(@NonNull Application app) {
        super(app);
        repo = CalendarRepository.getInstance(app);
        calendarData = repo.getCalendarData();

        Calendar now = Calendar.getInstance();
        yearMonth.setValue(new int[]{now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1});
    }

    public MutableLiveData<int[]> getYearMonth() { return yearMonth; } // ← single, returns MutableLiveData

    public void goToPrevMonth() { shiftMonth(-1); }
    public void goToNextMonth() { shiftMonth(+1); }

    private void shiftMonth(int delta) {
        int[] ym = yearMonth.getValue();
        if (ym == null) return;
        Calendar c = Calendar.getInstance();
        c.set(ym[0], ym[1] - 1, 1);
        c.add(Calendar.MONTH, delta);
        yearMonth.setValue(new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1});
    }

    public CalendarDayData getDataForDay(int year, int month, int day) {
        Map<String, CalendarDayData> map = calendarData.getValue();
        if (map == null) return null;
        String key = String.format("%04d-%02d-%02d", year, month, day);
        return map.get(key);
    }

    public void jumpToMonthYear(int year, int month) {
        yearMonth.setValue(new int[]{year, month});
    }
}