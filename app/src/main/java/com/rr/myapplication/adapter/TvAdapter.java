package com.rr.myapplication.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rr.myapplication.R;
import com.rr.myapplication.activities.ShowDetailsActivity;
import com.rr.myapplication.model.TvModel;
import com.squareup.picasso.Picasso;

import java.util.List;

public class TvAdapter extends RecyclerView.Adapter<TvAdapter.ViewHolder> {

    private Context context;
    private List<TvModel> list;

    public TvAdapter(Context context, List<TvModel> list) {
        this.context = context;
        this.list = list;
    }

    public void updateList(List<TvModel> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie, parent, false);

        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        TvModel tv = list.get(position);

        holder.txtTitle.setText(tv.name);
        holder.txtDate.setText(tv.firstAirDate);

        String url = "https://image.tmdb.org/t/p/w500" + tv.posterPath;

        Picasso.get()
                .load(url)
                .placeholder(R.drawable.ic_launcher_background)
                .into(holder.imgPoster);

        holder.itemView.setOnClickListener(v -> {

            Intent intent = new Intent(context, ShowDetailsActivity.class);

            // 🔥 ONLY PASS ID (THIS FIXES YOUR ISSUE)
            intent.putExtra("tv_id", tv.showId);

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return list != null ? list.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        ImageView imgPoster;
        TextView txtTitle, txtDate;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            imgPoster = itemView.findViewById(R.id.imgPoster);
            txtTitle = itemView.findViewById(R.id.txtTitle);
            txtDate = itemView.findViewById(R.id.txtDate);
        }
    }
}