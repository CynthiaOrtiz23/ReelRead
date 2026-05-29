package com.rr.myapplication.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.model.User;

public class EditProfileActivity extends AppCompatActivity {

    private EditText etDisplayName, etUsername;

    private ImageView imgAvatar;
    private TextView tvPickPhoto, tvAvatarName;
    private User currentUser;
    private String selectedImageUri = null;

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {

                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (Exception ignored) {
                    }

                    selectedImageUri = uri.toString();

                    Glide.with(this)
                            .load(uri)
                            .transform(new CircleCrop())
                            .placeholder(R.drawable.ic_profile_placeholder)
                            .error(R.drawable.ic_profile_placeholder)
                            .into(imgAvatar);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        imgAvatar     = findViewById(R.id.imgAvatar);
        tvPickPhoto   = findViewById(R.id.tvPickPhoto);
        tvAvatarName  = findViewById(R.id.tvAvatarName);

        etDisplayName = findViewById(R.id.etDisplayName);
        etUsername    = findViewById(R.id.etUsername);

        Button btnSave = findViewById(R.id.btnSave);

        // ── Click Listeners ───────────────────────────────────

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        imgAvatar.setOnClickListener(v ->
                pickImage.launch("image/*"));

        tvPickPhoto.setOnClickListener(v ->
                pickImage.launch("image/*"));

        btnSave.setOnClickListener(v ->
                saveBasicInfo());

        loadCurrentUser();
    }

    private void loadCurrentUser() {

        int userId = getSharedPreferences("USER_SESSION", MODE_PRIVATE)
                .getInt("userId", 0);

        if (userId == 0) {
            finish();
            return;
        }

        new Thread(() -> {

            currentUser = AppDatabase
                    .getUserDatabase(this)
                    .userDao()
                    .getById(userId);

            if (currentUser == null) {
                runOnUiThread(this::finish);
                return;
            }

            runOnUiThread(() -> {

                String name = currentUser.getDisplayName();

                if (name == null || name.isEmpty()) {
                    name = currentUser.getUsername();
                }

                etDisplayName.setText(currentUser.getDisplayName());
                etUsername.setText(currentUser.getUsername());

                tvAvatarName.setText(name);

                String uri = currentUser.getProfilePicUri();

                Glide.with(this)
                        .load(
                                (uri == null || uri.isEmpty())
                                        ? R.drawable.ic_profile_placeholder
                                        : Uri.parse(uri)
                        )
                        .placeholder(R.drawable.ic_profile_placeholder)
                        .error(R.drawable.ic_profile_placeholder)
                        .transform(new CircleCrop())
                        .into(imgAvatar);
            });

        }).start();
    }

    // ── Save Basic Info ───────────────────────────────────────

    private void saveBasicInfo() {

        String displayName = etDisplayName.getText().toString().trim();
        String username    = etUsername.getText().toString().trim();

        if (username.isEmpty()) {

            Toast.makeText(
                    this,
                    "Username is required",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        new Thread(() -> {

            currentUser.setDisplayName(
                    displayName.isEmpty()
                            ? username
                            : displayName
            );

            currentUser.setUsername(username);

            if (selectedImageUri != null) {
                currentUser.setProfilePicUri(selectedImageUri);
            }

            AppDatabase
                    .getUserDatabase(this)
                    .userDao()
                    .update(currentUser);

            runOnUiThread(() -> {

                tvAvatarName.setText(currentUser.getDisplayName());

                Toast.makeText(
                        this,
                        "Profile saved!",
                        Toast.LENGTH_SHORT
                ).show();

                setResult(RESULT_OK);
            });

        }).start();
    }
}