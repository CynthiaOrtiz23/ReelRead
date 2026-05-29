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
import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.model.User;

public class RegisterActivity extends AppCompatActivity {

    private EditText  etDisplayName, etUsername;
    private ImageView imgAvatar;
    private TextView  tvPickPhoto;
    private String    selectedImageUri = "";

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    selectedImageUri = uri.toString();
                    Glide.with(this).load(uri)
                            .circleCrop()
                            .placeholder(R.drawable.ic_profile_placeholder)
                            .into(imgAvatar);
                    tvPickPhoto.setText("Change photo");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etDisplayName = findViewById(R.id.etDisplayName);
        etUsername    = findViewById(R.id.etUsername);
        imgAvatar     = findViewById(R.id.imgAvatar);
        tvPickPhoto   = findViewById(R.id.tvPickPhoto);
        Button btnRegister = findViewById(R.id.btnRegister);
        TextView tvBackLogin = findViewById(R.id.tvBackLogin);

        imgAvatar.setOnClickListener(v -> pickImage.launch("image/*"));
        tvPickPhoto.setOnClickListener(v -> pickImage.launch("image/*"));
        tvBackLogin.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> createProfile());
    }

    private void createProfile() {
        String displayName = etDisplayName.getText().toString().trim();
        String username    = etUsername.getText().toString().trim();

        if (username.isEmpty()) {
            Toast.makeText(this, "Username is required", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            User existing = AppDatabase.getUserDatabase(this).userDao().getByUsername(username);
            if (existing != null) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Username already taken", Toast.LENGTH_SHORT).show());
                return;
            }

            User user = new User(username,
                    displayName.isEmpty() ? username : displayName,
                    selectedImageUri);
            long newId = AppDatabase.getUserDatabase(this).userDao().insert(user);

            runOnUiThread(() -> {
                Toast.makeText(this, "Profile created!", Toast.LENGTH_SHORT).show();
                finish();
            });
        }).start();
    }
}