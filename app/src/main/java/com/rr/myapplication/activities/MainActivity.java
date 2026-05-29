package com.rr.myapplication.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import com.rr.myapplication.R;
import com.rr.myapplication.database.AppDatabase;
import com.rr.myapplication.fragments.CalendarFragment;
import com.rr.myapplication.fragments.HomeFragment;
import com.rr.myapplication.fragments.LibraryFragment;
import com.rr.myapplication.fragments.StatsFragment;
import com.rr.myapplication.model.User;

public class MainActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private BottomNavigationView bottomNavigation;
    private FloatingActionButton fabLogbook;
    private LinearLayout btnBook, btnMovie;
    private View rootLayout;

    private LinearLayout drawerEditProfile, drawerSettings, drawerLogout, drawerDeleteAccount, drawerSettingsSubmenu, drawerThemes;
    private ImageView drawerSettingsChevron;
    private TextView drawerDisplayName, drawerUsername;

    private boolean isFabOpen = false;
    private boolean isSettingsExpanded = false;
    private int currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        currentUserId = getSharedPreferences("USER_SESSION", MODE_PRIVATE)
                .getInt("userId", 0);

        if (currentUserId == 0) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        AppDatabase.getDatabase(this, currentUserId);

        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }


        drawerLayout     = findViewById(R.id.drawerLayout);
        rootLayout       = findViewById(R.id.rootLayout);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        fabLogbook       = findViewById(R.id.fabLogbook);
        btnBook          = findViewById(R.id.btnBook);
        btnMovie         = findViewById(R.id.btnMovie);

        ImageButton btnMenu = findViewById(R.id.btnMenu);

        drawerEditProfile      = findViewById(R.id.drawerEditProfile);
        drawerSettings         = findViewById(R.id.drawerSettings);
        drawerSettingsSubmenu  = findViewById(R.id.drawerSettingsSubmenu);
        drawerSettingsChevron  = findViewById(R.id.drawerSettingsChevron);
        drawerThemes           = findViewById(R.id.drawerThemes);
        drawerLogout           = findViewById(R.id.drawerLogout);
        drawerDeleteAccount    = findViewById(R.id.drawerDeleteAccount);
        drawerDisplayName      = findViewById(R.id.drawerDisplayName);
        drawerUsername         = findViewById(R.id.drawerUsername);

        loadUserIntoDrawer();

        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(
                findViewById(R.id.drawerPanel)));

        drawerEditProfile.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(this, EditProfileActivity.class));
        });

        drawerSettings.setOnClickListener(v -> toggleSettingsSubmenu());

        drawerThemes.setOnClickListener(v ->
                Toast.makeText(this, "Themes coming soon", Toast.LENGTH_SHORT).show());

        drawerLogout.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            confirmLogout();
        });

        drawerDeleteAccount.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            confirmDeleteAccount();
        });

        // ── Bottom nav ────────────────────────────────────
        bottomNavigation.getMenu().findItem(R.id.placeholder).setEnabled(false);
        loadFragment(new HomeFragment());

        bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment fragment = null;
            if (item.getItemId() == R.id.placeholder)       return false;
            if (item.getItemId() == R.id.nav_home)          fragment = new HomeFragment();
            else if (item.getItemId() == R.id.nav_stats)    fragment = new StatsFragment();
            else if (item.getItemId() == R.id.nav_calendar) fragment = new CalendarFragment();
            else if (item.getItemId() == R.id.nav_library)  fragment = new LibraryFragment();
            if (fragment != null) loadFragment(fragment);
            return true;
        });

        // ── FAB ───────────────────────────────────────────
        fabLogbook.setOnClickListener(v -> {
            if (isFabOpen) closeFabMenu(); else openFabMenu();
        });

        btnBook.setOnClickListener(v -> {
            startActivity(new Intent(this, BookSearchActivity.class));
            closeFabMenu();
        });

        btnMovie.setOnClickListener(v -> {
            startActivity(new Intent(this, MovieSearchActivity.class));
            closeFabMenu();
        });

        rootLayout.setOnClickListener(v -> {
            if (isFabOpen) closeFabMenu();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserIntoDrawer();
    }

    // ── Settings expand/collapse ──────────────────────────

    private void toggleSettingsSubmenu() {
        if (isSettingsExpanded) {
            collapseSettingsSubmenu();
        } else {
            expandSettingsSubmenu();
        }
    }

    private void expandSettingsSubmenu() {
        drawerSettingsSubmenu.setVisibility(View.VISIBLE);
        drawerSettingsSubmenu.setAlpha(0f);
        drawerSettingsSubmenu.animate()
                .alpha(1f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        drawerSettingsChevron.animate()
                .rotation(90f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        isSettingsExpanded = true;
    }

    private void collapseSettingsSubmenu() {
        drawerSettingsSubmenu.animate()
                .alpha(0f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> drawerSettingsSubmenu.setVisibility(View.GONE))
                .start();
        drawerSettingsChevron.animate()
                .rotation(-90f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        isSettingsExpanded = false;
    }


    private void loadUserIntoDrawer() {
        new Thread(() -> {
            try {
                AppDatabase db = AppDatabase.getUserDatabase(this);
                User user = db.userDao().getById(currentUserId);
                if (user != null) {
                    runOnUiThread(() -> {
                        drawerDisplayName.setText(user.getDisplayName());
                        drawerUsername.setText("@" + user.getUsername());
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Logout", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performLogout() {
        SharedPreferences prefs = getSharedPreferences("USER_SESSION", MODE_PRIVATE);
        prefs.edit().clear().apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void confirmDeleteAccount() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("This will permanently delete your account and all your data. This cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> performDeleteAccount())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performDeleteAccount() {
        new Thread(() -> {
            try {
                AppDatabase db = AppDatabase.getUserDatabase(this);
                db.userDao().deleteById(currentUserId);
                runOnUiThread(() -> {
                    SharedPreferences prefs = getSharedPreferences("USER_SESSION", MODE_PRIVATE);
                    prefs.edit().clear().apply();
                    Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Error deleting account", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.frameLayout, fragment)
                .commit();
    }

    private void animateItem(View v) {
        v.setAlpha(0f);
        v.setTranslationY(40f);
        v.animate().alpha(1f).translationY(0f).setDuration(250).start();
    }

    private void openFabMenu() {
        btnMovie.setVisibility(View.VISIBLE);
        btnBook.setVisibility(View.VISIBLE);
        animateItem(btnMovie);
        animateItem(btnBook);
        isFabOpen = true;
    }

    private void closeFabMenu() {
        hide(btnBook);
        hide(btnMovie);
        isFabOpen = false;
    }

    private void hide(View v) {
        v.animate()
                .alpha(0f)
                .translationY(40f)
                .setDuration(200)
                .withEndAction(() -> v.setVisibility(View.GONE))
                .start();
    }
}