package com.rr.myapplication.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rr.myapplication.R;
import com.rr.myapplication.model.WatchHistoryModel;

import java.util.List;

public class WatchHistoryAdapter
        extends RecyclerView.Adapter<WatchHistoryAdapter.VH> {

    public interface OnDeleteListener { void onDelete(int position); }
    public interface OnEditListener   { void onEdit(int position);   }

    private final List<WatchHistoryModel> entries;
    private final OnDeleteListener onDelete;
    private final OnEditListener   onEdit;

    public WatchHistoryAdapter(List<WatchHistoryModel> entries,
                               OnDeleteListener onDelete,
                               OnEditListener onEdit) {
        this.entries  = entries;
        this.onDelete = onDelete;
        this.onEdit   = onEdit;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_watch_history, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        WatchHistoryModel entry = entries.get(pos);

        h.txtDate.setText(entry.getDate());

        if (!entry.isRewatch()) {
            h.txtNote.setText("First watch");
            h.txtNote.setVisibility(View.VISIBLE);
            h.txtRewatchBadge.setVisibility(View.GONE);
        } else {
            h.txtNote.setVisibility(View.GONE);
            h.txtRewatchBadge.setVisibility(View.VISIBLE);
        }

        h.timelineLine.setVisibility(
                pos == entries.size() - 1 ? View.INVISIBLE : View.VISIBLE);

        h.btnDelete.setOnClickListener(v -> {
            if (onDelete != null) onDelete.onDelete(h.getAdapterPosition());
        });

        h.itemView.setOnClickListener(v -> {
            if (onEdit != null) onEdit.onEdit(h.getAdapterPosition());
        });
    }

    @Override
    public int getItemCount() { return entries == null ? 0 : entries.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView    txtDate, txtNote, txtRewatchBadge;
        View        timelineLine;
        ImageButton btnDelete;

        VH(@NonNull View v) {
            super(v);
            txtDate         = v.findViewById(R.id.txtWatchDate);
            txtNote         = v.findViewById(R.id.txtWatchNote);
            txtRewatchBadge = v.findViewById(R.id.txtRewatchBadge);
            timelineLine    = v.findViewById(R.id.timelineLine);
            btnDelete       = v.findViewById(R.id.btnDeleteEntry);
        }
    }
}