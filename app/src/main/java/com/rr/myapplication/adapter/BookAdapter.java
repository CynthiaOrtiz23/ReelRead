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

import com.bumptech.glide.Glide;
import com.rr.myapplication.R;
import com.rr.myapplication.activities.BookDetailsActivity;
import com.rr.myapplication.model.BookModel;

import java.util.ArrayList;

public class BookAdapter
        extends RecyclerView.Adapter<BookAdapter.ViewHolder> {

    ArrayList<BookModel> list;

    public BookAdapter(ArrayList<BookModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view =
                LayoutInflater.from(parent.getContext())
                        .inflate(
                                R.layout.item_book_result,
                                parent,
                                false
                        );

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position
    ) {

        BookModel book = list.get(position);

        holder.txtTitle.setText(book.title);

        holder.txtAuthor.setText(book.author);

        Glide.with(holder.itemView.getContext())
                .load(book.thumbnail)
                .into(holder.imgBook);

        holder.itemView.setOnClickListener(v -> {

            Context context = holder.itemView.getContext();

            Intent intent =
                    new Intent(
                            context,
                            BookDetailsActivity.class
                    );

            intent.putExtra("book", book);

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder
            extends RecyclerView.ViewHolder {

        ImageView imgBook;

        TextView txtTitle;
        TextView txtAuthor;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            imgBook = itemView.findViewById(R.id.imgBook);

            txtTitle = itemView.findViewById(R.id.txtTitle);

            txtAuthor = itemView.findViewById(R.id.txtAuthor);
        }
    }
}