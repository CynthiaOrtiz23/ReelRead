package com.rr.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rr.myapplication.R;

import java.util.List;

public class EpisodeAdapter extends RecyclerView.Adapter<EpisodeAdapter.VH> {

    public static class EpisodeItem {
        public int    episodeNumber;
        public String episodeName;
        public String airDate;
        public boolean watched;
        public String watchedDate;
    }

    public interface EpisodeCallback {
        void onEpisodeChecked(EpisodeItem item, boolean checked);
        void onEpisodeLongPress(EpisodeItem item);
    }

    private final List<EpisodeItem> items;
    private final EpisodeCallback   callback;

    public EpisodeAdapter(List<EpisodeItem> items, EpisodeCallback callback) {
        this.items    = items;
        this.callback = callback;
    }


    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_episode, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        EpisodeItem item = items.get(position);

        h.txtName.setText(
                String.format("E%02d · %s", item.episodeNumber, item.episodeName));

        h.txtCode.setText(formatCode(item));

        if (item.watchedDate != null && !item.watchedDate.isEmpty()) {
            h.txtWatchedDate.setVisibility(View.VISIBLE);
            h.txtWatchedDate.setText("Watched: " + item.watchedDate);
        } else {
            h.txtWatchedDate.setVisibility(View.GONE);
        }

        h.checkBox.setOnCheckedChangeListener(null);
        h.checkBox.setChecked(item.watched);
        h.checkBox.setOnCheckedChangeListener(
                (btn, checked) -> callback.onEpisodeChecked(item, checked));

        h.itemView.setOnLongClickListener(v -> {
            callback.onEpisodeLongPress(item);
            return true;
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView txtName, txtCode, txtWatchedDate;
        CheckBox checkBox;

        VH(View v) {
            super(v);
            txtName        = v.findViewById(R.id.txtEpisodeName);
            txtCode        = v.findViewById(R.id.txtEpisodeCode);
            txtWatchedDate = v.findViewById(R.id.txtWatchedDate);
            checkBox       = v.findViewById(R.id.checkEpisode);
        }
    }

    private String formatCode(EpisodeItem item) {
        String seasonTag = "S??";
        String dateStr = item.airDate;
        if (dateStr != null && dateStr.length() == 10) {
            try {
                java.text.SimpleDateFormat in  =
                        new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                java.text.SimpleDateFormat out =
                        new java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault());
                dateStr = out.format(in.parse(dateStr));
            } catch (Exception ignored) {}
        }
        return String.format("E%02d · %s", item.episodeNumber,
                dateStr != null && !dateStr.isEmpty() ? dateStr : "TBA");
    }
}