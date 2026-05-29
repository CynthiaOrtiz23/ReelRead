package com.rr.myapplication.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.model.User;

import java.util.ArrayList;
import java.util.List;

public class LoginActivity extends AppCompatActivity {

    private RecyclerView rvProfiles;
    private TextView tvEmpty;
    private ProfilePickerAdapter adapter;
    private final List<User> profiles = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int existingUserId = getSharedPreferences("USER_SESSION", MODE_PRIVATE)
                .getInt("userId", 0);
        if (existingUserId != 0) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        rvProfiles = findViewById(R.id.rvProfiles);
        tvEmpty    = findViewById(R.id.tvEmpty);
        Button btnCreateProfile = findViewById(R.id.btnCreateProfile);

        adapter = new ProfilePickerAdapter(profiles, this::onProfileSelected);
        rvProfiles.setLayoutManager(new LinearLayoutManager(this));
        rvProfiles.setAdapter(adapter);

        btnCreateProfile.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        loadProfiles();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfiles();
    }

    private void loadProfiles() {
        new Thread(() -> {
            List<User> all = AppDatabase.getUserDatabase(this).userDao().getAllProfiles();
            runOnUiThread(() -> {
                profiles.clear();
                profiles.addAll(all);
                adapter.notifyDataSetChanged();
                tvEmpty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
                rvProfiles.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
            });
        }).start();
    }

    private void onProfileSelected(User user) {
        getSharedPreferences("USER_SESSION", MODE_PRIVATE)
                .edit()
                .putInt("userId", user.getId())
                .apply();
        AppDatabase.getDatabase(this, user.getId());
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    static class ProfilePickerAdapter extends RecyclerView.Adapter<ProfilePickerAdapter.VH> {

        interface OnPickListener { void onPick(User user); }

        private final List<User> items;
        private final OnPickListener listener;

        ProfilePickerAdapter(List<User> items, OnPickListener listener) {
            this.items    = items;
            this.listener = listener;
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_profile, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            User u = items.get(pos);
            h.tvDisplayName.setText(u.getDisplayName());
            h.tvUsername.setText("@" + u.getUsername());

            String uri = u.getProfilePicUri();
            Glide.with(h.itemView.getContext())
                    .load((uri == null || uri.isEmpty())
                            ? R.drawable.ic_profile_placeholder : Uri.parse(uri))
                    .placeholder(R.drawable.ic_profile_placeholder)
                    .error(R.drawable.ic_profile_placeholder)
                    .transform(new CircleCrop())
                    .into(h.imgAvatar);

            h.itemView.setOnClickListener(v -> listener.onPick(u));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            ImageView imgAvatar;
            TextView  tvDisplayName, tvUsername;
            VH(View v) {
                super(v);
                imgAvatar     = v.findViewById(R.id.imgProfileAvatar);
                tvDisplayName = v.findViewById(R.id.tvProfileDisplayName);
                tvUsername    = v.findViewById(R.id.tvProfileUsername);
            }
        }
    }
}