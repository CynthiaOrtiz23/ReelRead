package com.rr.myapplication.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.rr.myapplication.R;
import com.rr.myapplication.calendar.CalendarDayAdapter;
import com.rr.myapplication.calendar.CalendarDayData;
import com.rr.myapplication.calendar.CalendarEntry;
import com.rr.myapplication.calendar.CalendarViewModel;
import com.rr.myapplication.calendar.DayLogAdapter;
import com.rr.myapplication.calendar.MonthYearPickerDialog;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;

public class CalendarFragment extends Fragment
        implements MonthYearPickerDialog.OnMonthYearSelectedListener {
    private CalendarViewModel vm;
    private CalendarDayAdapter gridAdapter;
    private TextView             txtMonth;

    private static final String[] MONTH_NAMES = {
            "January","February","March","April","May","June",
            "July","August","September","October","November","December"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);

        vm = new ViewModelProvider(this).get(CalendarViewModel.class);

        txtMonth = root.findViewById(R.id.txtMonth);
        txtMonth.setOnClickListener(v -> {
            int[] ym = vm.getYearMonth().getValue();
            if (ym == null) return;
            MonthYearPickerDialog.newInstance(ym[0], ym[1])
                    .show(getChildFragmentManager(), "month_year_picker");
        });

        RecyclerView recyclerCalendar = root.findViewById(R.id.recyclerCalendar);
        gridAdapter = new CalendarDayAdapter(this::onDayClick);

        GridLayoutManager glm = new GridLayoutManager(requireContext(), 7);
        recyclerCalendar.setLayoutManager(glm);
        recyclerCalendar.setAdapter(gridAdapter);
        recyclerCalendar.setHasFixedSize(true);

        root.findViewById(R.id.btnPrev).setOnClickListener(v -> vm.goToPrevMonth());
        root.findViewById(R.id.btnNext).setOnClickListener(v -> vm.goToNextMonth());

        vm.getYearMonth().observe(getViewLifecycleOwner(), ym -> refreshGrid());
        vm.calendarData.observe(getViewLifecycleOwner(), data -> refreshGrid());
    }
    @Override
    public void onMonthYearSelected(int year, int month) {
        vm.jumpToMonthYear(year, month);
    }


    private void refreshGrid() {
        int[] ym = vm.getYearMonth().getValue();
        Map<String, CalendarDayData> data = vm.calendarData.getValue();
        if (ym == null) return;

        txtMonth.setText(MONTH_NAMES[ym[1] - 1] + " " + ym[0]);
        gridAdapter.setData(ym[0], ym[1], data);
    }

    private void onDayClick(int year, int month, int day) {
        CalendarDayData dayData = vm.getDataForDay(year, month, day);
        showBottomSheet(year, month, day, dayData);
    }

    private void showBottomSheet(int year, int month, int day,
                                 @Nullable CalendarDayData dayData) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheetView = LayoutInflater.from(requireContext())
                .inflate(R.layout.bottom_sheet_day_log, null);
        dialog.setContentView(sheetView);

        TextView txtDate  = sheetView.findViewById(R.id.txtSheetDate);
        TextView txtCount = sheetView.findViewById(R.id.txtSheetCount);
        sheetView.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());

        Calendar c = Calendar.getInstance();
        c.set(year, month - 1, day);
        String dateLabel = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(c.getTime());
        txtDate.setText(dateLabel);

        int count = dayData != null ? dayData.entries.size() : 0;
        txtCount.setText(count == 0 ? "No entries"
                : count == 1 ? "1 entry"
                : count + " entries");

        RecyclerView recyclerDayLog = sheetView.findViewById(R.id.recyclerDayLog);
        DayLogAdapter logAdapter = new DayLogAdapter(entry -> {
            dialog.dismiss();
            navigateToDetail(entry);
        });
        recyclerDayLog.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerDayLog.setAdapter(logAdapter);
        logAdapter.setData(dayData);

        dialog.show();
    }

    private void navigateToDetail(CalendarEntry entry) {
    }
}
