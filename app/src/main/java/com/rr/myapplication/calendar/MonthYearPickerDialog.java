package com.rr.myapplication.calendar;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.NumberPicker;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.rr.myapplication.R;

public class MonthYearPickerDialog extends DialogFragment {

    public interface OnMonthYearSelectedListener {
        void onMonthYearSelected(int year, int month);
    }

    private static final String[] MONTHS = {
            "January","February","March","April","May","June",
            "July","August","September","October","November","December"
    };

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;

    private OnMonthYearSelectedListener listener;

    public static MonthYearPickerDialog newInstance(int year, int month1Based) {
        MonthYearPickerDialog d = new MonthYearPickerDialog();
        Bundle args = new Bundle();
        args.putInt("year", year);
        args.putInt("month", month1Based);
        d.setArguments(args);
        return d;
    }

    @Override
    public void onAttach(@NonNull Context ctx) {
        super.onAttach(ctx);
        if (getParentFragment() instanceof OnMonthYearSelectedListener) {
            listener = (OnMonthYearSelectedListener) getParentFragment();
        } else if (ctx instanceof OnMonthYearSelectedListener) {
            listener = (OnMonthYearSelectedListener) ctx;
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        int initYear  = getArguments().getInt("year");
        int initMonth = getArguments().getInt("month");

        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_month_year_picker, null);

        NumberPicker monthPicker = view.findViewById(R.id.monthPicker);
        NumberPicker yearPicker  = view.findViewById(R.id.yearPicker);

        monthPicker.setMinValue(1);
        monthPicker.setMaxValue(12);
        monthPicker.setDisplayedValues(MONTHS);
        monthPicker.setValue(initMonth);
        monthPicker.setWrapSelectorWheel(true);

        yearPicker.setMinValue(MIN_YEAR);
        yearPicker.setMaxValue(MAX_YEAR);
        yearPicker.setValue(initYear);
        yearPicker.setWrapSelectorWheel(false);

        return new AlertDialog.Builder(requireContext())
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Go", (d, w) -> {
                    if (listener != null) {
                        listener.onMonthYearSelected(
                                yearPicker.getValue(),
                                monthPicker.getValue()
                        );
                    }
                })
                .create();
    }
}