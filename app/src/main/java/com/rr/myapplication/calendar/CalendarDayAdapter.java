package com.rr.myapplication.calendar;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.gridlayout.widget.GridLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.rr.myapplication.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayVH> {

    public interface OnDayClickListener {
        void onDayClick(int year, int month, int day);
    }

    private int year, month, todayYear, todayMonth, todayDay;
    private int totalCells, firstDayOffset, daysInMonth;
    private Map<String, CalendarDayData> calendarData;
    private final OnDayClickListener listener;

    public CalendarDayAdapter(OnDayClickListener listener) {
        this.listener = listener;
        Calendar now = Calendar.getInstance();
        todayYear  = now.get(Calendar.YEAR);
        todayMonth = now.get(Calendar.MONTH) + 1;
        todayDay   = now.get(Calendar.DAY_OF_MONTH);
    }

    public void setData(int year, int month, Map<String, CalendarDayData> calendarData) {
        this.year         = year;
        this.month        = month;
        this.calendarData = calendarData;

        Calendar c = Calendar.getInstance();
        c.set(year, month - 1, 1);
        firstDayOffset = c.get(Calendar.DAY_OF_WEEK) - 1;
        daysInMonth    = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        totalCells     = (int) Math.ceil((firstDayOffset + daysInMonth) / 7.0) * 7;

        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return totalCells; }

    @NonNull
    @Override
    public DayVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_cell, parent, false);
        return new DayVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull DayVH h, int position) {
        int dayNum = position - firstDayOffset + 1;
        boolean isValid = dayNum >= 1 && dayNum <= daysInMonth;

        if (!isValid) {
            h.txtDay.setVisibility(View.INVISIBLE);
            h.dayBox.setVisibility(View.INVISIBLE);
            h.itemView.setClickable(false);
            h.itemView.setFocusable(false);
            return;
        }

        h.txtDay.setVisibility(View.VISIBLE);
        h.dayBox.setVisibility(View.VISIBLE);
        h.itemView.setClickable(true);
        h.itemView.setFocusable(true);
        h.txtDay.setText(String.valueOf(dayNum));

        boolean isToday = year == todayYear && month == todayMonth && dayNum == todayDay;
        h.todayHighlight.setVisibility(isToday ? View.VISIBLE : View.GONE);

        final int fd = dayNum;
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onDayClick(year, month, fd);
        });

        String key = String.format("%04d-%02d-%02d", year, month, dayNum);
        CalendarDayData data = calendarData != null ? calendarData.get(key) : null;
        List<CalendarEntry> entries = (data != null && data.entries != null)
                ? data.entries : new ArrayList<>();

        Context ctx = h.itemView.getContext();
        int count = entries.size();

        resetSlotSpan(h.slotA, 0, 0, 1, 1);
        resetSlotSpan(h.slotB, 1, 0, 1, 1);
        resetSlotSpan(h.slotC, 0, 1, 1, 1);
        resetSlotSpan(h.slotD, 1, 1, 1, 1);
        h.overlayMore.setVisibility(View.GONE);

        if (count == 0) {
            h.slotA.setVisibility(View.GONE);
            h.slotB.setVisibility(View.GONE);
            h.slotC.setVisibility(View.GONE);
            h.slotD.setVisibility(View.GONE);

        } else if (count == 1) {
            setSlotSpan(h.slotA, 0, 0, 2, 2);
            h.slotA.setVisibility(View.VISIBLE);
            h.slotB.setVisibility(View.GONE);
            h.slotC.setVisibility(View.GONE);
            h.slotD.setVisibility(View.GONE);
            bindCover(ctx, h.imgA, entries.get(0).thumbnail);

        } else if (count == 2) {
            setSlotSpan(h.slotA, 0, 0, 1, 2);
            setSlotSpan(h.slotB, 1, 0, 1, 2);
            h.slotA.setVisibility(View.VISIBLE);
            h.slotB.setVisibility(View.VISIBLE);
            h.slotC.setVisibility(View.GONE);
            h.slotD.setVisibility(View.GONE);
            bindCover(ctx, h.imgA, entries.get(0).thumbnail);
            bindCover(ctx, h.imgB, entries.get(1).thumbnail);

        } else if (count == 3) {
            setSlotSpan(h.slotA, 0, 0, 1, 2);
            resetSlotSpan(h.slotB, 1, 0, 1, 1);
            resetSlotSpan(h.slotC, 1, 1, 1, 1);
            h.slotA.setVisibility(View.VISIBLE);
            h.slotB.setVisibility(View.VISIBLE);
            h.slotC.setVisibility(View.VISIBLE);
            h.slotD.setVisibility(View.GONE);
            bindCover(ctx, h.imgA, entries.get(0).thumbnail);
            bindCover(ctx, h.imgB, entries.get(1).thumbnail);
            bindCover(ctx, h.imgC, entries.get(2).thumbnail);

        } else {
            h.slotA.setVisibility(View.VISIBLE);
            h.slotB.setVisibility(View.VISIBLE);
            h.slotC.setVisibility(View.VISIBLE);
            h.slotD.setVisibility(View.VISIBLE);
            bindCover(ctx, h.imgA, entries.get(0).thumbnail);
            bindCover(ctx, h.imgB, entries.get(1).thumbnail);
            bindCover(ctx, h.imgC, entries.get(2).thumbnail);
            bindCover(ctx, h.imgD, entries.get(3).thumbnail);

            int extra = count - 4;
            if (extra > 0) {
                h.overlayMore.setVisibility(View.VISIBLE);
                h.txtMore.setText("+" + extra);
            }
        }
    }

    private void setSlotSpan(FrameLayout slot,
                             int col, int row,
                             int colSpan, int rowSpan) {
        GridLayout.LayoutParams lp = (GridLayout.LayoutParams) slot.getLayoutParams();
        lp.columnSpec = GridLayout.spec(col, colSpan, 1f);
        lp.rowSpec    = GridLayout.spec(row, rowSpan, 1f);
        slot.setLayoutParams(lp);
    }

    private void resetSlotSpan(FrameLayout slot, int col, int row,
                               int colSpan, int rowSpan) {
        setSlotSpan(slot, col, row, colSpan, rowSpan);
    }

    private void bindCover(Context ctx, ImageView img, String url) {
        if (url != null && !url.isEmpty()) {
            Glide.with(ctx)
                    .load(url)
                    .centerCrop()
                    .placeholder(R.drawable.ic_placeholder_cover)
                    .error(R.drawable.ic_placeholder_cover)
                    .into(img);
        } else {
            img.setImageResource(R.drawable.ic_placeholder_cover);
        }
    }


    static class DayVH extends RecyclerView.ViewHolder {
        TextView    txtDay;
        FrameLayout dayBox;
        FrameLayout slotA, slotB, slotC, slotD;
        ImageView   imgA, imgB, imgC, imgD;
        FrameLayout overlayMore;
        TextView    txtMore;
        View        todayHighlight;

        DayVH(@NonNull View v) {
            super(v);
            txtDay         = v.findViewById(R.id.txtDay);
            dayBox         = v.findViewById(R.id.dayBox);
            slotA          = v.findViewById(R.id.slotA);
            slotB          = v.findViewById(R.id.slotB);
            slotC          = v.findViewById(R.id.slotC);
            slotD          = v.findViewById(R.id.slotD);
            imgA           = v.findViewById(R.id.imgA);
            imgB           = v.findViewById(R.id.imgB);
            imgC           = v.findViewById(R.id.imgC);
            imgD           = v.findViewById(R.id.imgD);
            overlayMore    = v.findViewById(R.id.overlayMore);
            txtMore        = v.findViewById(R.id.txtMore);
            todayHighlight = v.findViewById(R.id.todayHighlight);
        }
    }


}