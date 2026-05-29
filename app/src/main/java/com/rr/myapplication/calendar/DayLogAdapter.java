package com.rr.myapplication.calendar;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.rr.myapplication.R;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class DayLogAdapter extends RecyclerView.Adapter<DayLogAdapter.LogVH> {

    public interface OnEntryClickListener {
        void onEntryClick(CalendarEntry entry);
    }

    private List<CalendarEntry>    entries   = Collections.emptyList();
    private CalendarDayData        dayData   = null;
    private OnEntryClickListener   listener;

    public DayLogAdapter(OnEntryClickListener listener) {
        this.listener = listener;
    }

    public void setData(CalendarDayData data) {
        this.dayData  = data;
        this.entries  = data != null ? data.entries : Collections.emptyList();
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return entries.size(); }

    @NonNull
    @Override
    public LogVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_day_log, parent, false);
        return new LogVH(v);
    }
    @Override
    public void onBindViewHolder(@NonNull LogVH h, int position) {
        CalendarEntry entry = entries.get(position);
        h.txtTitle.setText(entry.title);

        int logCount = dayData != null ? dayData.getLogCount(entry.id, entry.tagType) : 1;
        h.txtSubtitle.setText(subtitleFor(entry, logCount));

        String combinedLabel = entry.tagType.stream()
                .map(t -> tagStyleFor(t).label)
                .collect(Collectors.joining(" / "));
        h.txtTag.setText(combinedLabel);

        TagStyle lastStyle = tagStyleFor(entry.tagType.get(entry.tagType.size() - 1));
        h.txtTag.setBackgroundResource(lastStyle.drawable);

        Context ctx = h.itemView.getContext();
        if (entry.thumbnail != null && !entry.thumbnail.isEmpty()) {
            Glide.with(ctx).load(entry.thumbnail).centerCrop()
                    .placeholder(R.drawable.ic_placeholder_cover)
                    .into(h.imgCover);
        } else {
            h.imgCover.setImageResource(R.drawable.ic_placeholder_cover);
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onEntryClick(entry);
        });
    }

    private String subtitleFor(CalendarEntry entry, int logCount) {
        String times = logCount == 1 ? "once" : logCount + "×";

        List<CalendarEntry.TagType> tags = entry.tagType;
        if (tags.contains(CalendarEntry.TagType.BOOK_START)
                && tags.contains(CalendarEntry.TagType.BOOK_FINISHED)) {
            return "Book · started & finished";
        }
        if (tags.contains(CalendarEntry.TagType.SHOW_START)
                && tags.contains(CalendarEntry.TagType.SHOW_FINISHED)) {
            return "Show · season started & finished";
        }

        switch (tags.get(0)) {
            case BOOK_START:        return "Book · started";
            case BOOK_FINISHED:     return "Book · finished";
            case MOVIE_WATCHED:     return "Movie · watched " + times;
            case MOVIE_REWATCH:     return "Movie · rewatch " + times;
            case SHOW_START:        return "Show · season started";
            case SHOW_FINISHED:     return "Show · season finished";
            case EPISODE_WATCHED:   return "Episode · watched " + times;
            default:                return "";
        }
    }

    private static class TagStyle {
        String label;
        int    drawable;
        TagStyle(String label, int drawable) {
            this.label    = label;
            this.drawable = drawable;
        }
    }
    private TagStyle tagStyleFor(CalendarEntry.TagType tag) {
        switch (tag) {
            case BOOK_START:        return new TagStyle("STARTED",    R.drawable.tag_start);
            case BOOK_FINISHED:     return new TagStyle("FINISHED",   R.drawable.tag_finished);
            case MOVIE_WATCHED:     return new TagStyle("WATCHED",    R.drawable.tag_start);
            case MOVIE_REWATCH:     return new TagStyle("REWATCH",    R.drawable.tag_rewatch);
            case SHOW_START:        return new TagStyle("STARTED",    R.drawable.tag_start);
            case SHOW_FINISHED:     return new TagStyle("FINISHED",   R.drawable.tag_finished);
            case SHOW_SEASON_START: return new TagStyle("SEASON START",     R.drawable.tag_start);
            case SHOW_SEASON_END:   return new TagStyle("SEASON END", R.drawable.tag_finished);
            case EPISODE_WATCHED:   return new TagStyle("EPISODE",    R.drawable.tag_episode);
            default:                return new TagStyle("LOG",        R.drawable.tag_start);
        }
    }

    static class LogVH extends RecyclerView.ViewHolder {
        ImageView imgCover;
        TextView  txtTitle, txtSubtitle, txtTag;

        LogVH(@NonNull View v) {
            super(v);
            imgCover = v.findViewById(R.id.imgCover);
            txtTitle = v.findViewById(R.id.txtTitle);
            txtSubtitle = v.findViewById(R.id.txtSubtitle);
            txtTag      = v.findViewById(R.id.txtTag);
        }
    }
}