package com.rr.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rr.myapplication.R;
import com.rr.myapplication.database.SavedBook;

import java.util.Calendar;
import java.util.List;

public class DayBookAdapter extends RecyclerView.Adapter<DayBookAdapter.ViewHolder> {

    List<SavedBook> books;
    Calendar selectedCalendarDay;

    public DayBookAdapter(List<SavedBook> books, Calendar selectedCalendarDay) {
        this.books = books;
        this.selectedCalendarDay = selectedCalendarDay;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_day_log, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        SavedBook book = books.get(position);

        holder.txtTitle.setText(book.title);

        boolean isStart = isSameDay(book.startDate);
        boolean isEnd = isSameDay(book.endDate);

        String label = "";
        int bg = android.R.color.transparent;

        if (isStart && isEnd) {
            label = "START / END";
            bg = R.drawable.tag_finished;

        } else if (isStart) {
            label = "START";
            bg = R.drawable.tag_start;

        } else if (isEnd) {
            label = "END";
            bg = R.drawable.tag_finished;
        }

        holder.txtType.setText(label);

        if (!label.isEmpty()) {
            holder.txtType.setBackgroundResource(bg);
        } else {
            holder.txtType.setBackgroundResource(android.R.color.transparent);
        }
    }

    @Override
    public int getItemCount() {
        return books != null ? books.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView txtTitle, txtType;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            txtTitle = itemView.findViewById(R.id.txtTitle);
            txtType = itemView.findViewById(R.id.txtType);
        }
    }
    private boolean isSameDay(String dateStr) {

        if (dateStr == null || dateStr.isEmpty()) return false;

        try {
            dateStr = dateStr.trim();

            String[] parts = dateStr.split("/");
            if (parts.length != 3) return false;

            int d = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]) - 1; // FIX month index
            int y = Integer.parseInt(parts[2]);

            int day = selectedCalendarDay.get(Calendar.DAY_OF_MONTH);
            int month = selectedCalendarDay.get(Calendar.MONTH);
            int year = selectedCalendarDay.get(Calendar.YEAR);

            return d == day && m == month && y == year;

        } catch (Exception e) {
            return false;
        }
    }
}