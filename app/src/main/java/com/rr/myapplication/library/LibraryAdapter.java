package com.rr.myapplication.library;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.rr.myapplication.R;

import java.util.ArrayList;
import java.util.List;

public class LibraryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_LIST = 0;
    private static final int VIEW_GRID = 1;

    private List<LibraryItem> items = new ArrayList<>();
    private boolean isGridMode = false;

    public interface OnItemClickListener {
        void onItemClick(LibraryItem item);
    }

    private OnItemClickListener clickListener;

    public void setOnItemClickListener(OnItemClickListener l) {
        this.clickListener = l;
    }

    public void setGridMode(boolean grid) {
        if (isGridMode != grid) {
            isGridMode = grid;
            notifyDataSetChanged();
        }
    }

    public void submitList(List<LibraryItem> newItems) {
        List<LibraryItem> oldItems = this.items;
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return oldItems.size(); }
            @Override public int getNewListSize() { return newItems.size(); }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return oldItems.get(oldPos).id.equals(newItems.get(newPos).id)
                        && oldItems.get(oldPos).type == newItems.get(newPos).type;
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                LibraryItem o = oldItems.get(oldPos);
                LibraryItem n = newItems.get(newPos);
                return o.title.equals(n.title)
                        && o.status.equals(n.status)
                        && o.rating == n.rating
                        && o.thumbnail.equals(n.thumbnail);
            }
        });
        this.items = new ArrayList<>(newItems);
        diff.dispatchUpdatesTo(this);
    }


    @Override
    public int getItemViewType(int position) {
        return isGridMode ? VIEW_GRID : VIEW_LIST;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_GRID) {
            View v = inf.inflate(R.layout.item_library_grid, parent, false);
            return new GridViewHolder(v);
        } else {
            View v = inf.inflate(R.layout.item_library_list, parent, false);
            return new ListViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        LibraryItem item = items.get(position);
        if (holder instanceof ListViewHolder) bindList((ListViewHolder) holder, item);
        else                                  bindGrid((GridViewHolder) holder, item);
    }

    @Override public int getItemCount() { return items.size(); }

    static class ListViewHolder extends RecyclerView.ViewHolder {
        ImageView  imgCover;
        TextView   txtType, txtYear, txtTitle, txtSubtitle, txtStatus, txtRating;
        RatingBar  ratingBar;

        ListViewHolder(@NonNull View v) {
            super(v);
            imgCover    = v.findViewById(R.id.imgCover);
            txtType     = v.findViewById(R.id.txtType);
            txtYear     = v.findViewById(R.id.txtYear);
            txtTitle    = v.findViewById(R.id.txtTitle);
            txtSubtitle = v.findViewById(R.id.txtSubtitle);
            txtStatus   = v.findViewById(R.id.txtStatus);
            txtRating   = v.findViewById(R.id.txtRating);
            ratingBar   = v.findViewById(R.id.ratingBar);
        }
    }

    private void bindList(ListViewHolder h, LibraryItem item) {
        h.txtType.setText(item.typeLabel().toUpperCase());
        h.txtTitle.setText(item.title);
        h.txtSubtitle.setText(item.subtitle);
        h.txtStatus.setText(item.status);
        h.txtRating.setText(item.ratingLabel());
        h.ratingBar.setRating(item.rating);

        if (h.txtYear != null) h.txtYear.setVisibility(View.GONE);

        loadCover(h.imgCover, item.thumbnail);
        h.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onItemClick(item);
        });
    }

    static class GridViewHolder extends RecyclerView.ViewHolder {
        ImageView imgCover;
        TextView  txtType, txtStatus, txtTitle, txtSubtitle;

        GridViewHolder(@NonNull View v) {
            super(v);
            imgCover   = v.findViewById(R.id.imgCover);
            txtType    = v.findViewById(R.id.txtType);
            txtStatus  = v.findViewById(R.id.txtStatus);
            txtTitle   = v.findViewById(R.id.txtTitle);
            txtSubtitle= v.findViewById(R.id.txtSubtitle);
        }
    }

    private void bindGrid(GridViewHolder h, LibraryItem item) {
        h.txtType.setText(item.typeLabel().toUpperCase());
        h.txtStatus.setText(item.status);
        h.txtTitle.setText(item.title);
        h.txtSubtitle.setText(item.subtitle);

        loadCover(h.imgCover, item.thumbnail);
        h.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onItemClick(item);
        });
    }

    private static void loadCover(ImageView iv, String url) {
        if (url == null || url.isEmpty()) {
            iv.setImageDrawable(null);
            return;
        }
        if (url.startsWith("/")) {
            url = "https://image.tmdb.org/t/p/w500" + url;
        }
        Glide.with(iv.getContext())
                .load(url)
                .centerCrop()
                .into(iv);
    }
}