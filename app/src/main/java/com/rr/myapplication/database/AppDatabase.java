package com.rr.myapplication.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.rr.myapplication.model.User;

@Database(
        entities = {
                User.class,
                SavedBook.class,
                SavedMovie.class,
                SavedShow.class,
                WatchedEpisode.class,
                SeasonDates.class,
                MovieWatchHistory.class
        },
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static AppDatabase INSTANCE;
    public abstract UserDao userDao();

    public abstract SavedBookDao savedBookDao();

    public abstract ShowDao showDao();
    public abstract EpisodeDao episodeDao();
    public abstract SeasonDatesDao seasonDatesDao();

    public abstract MovieDao movieDao();
    public abstract MovieHistoryDao movieHistoryDao();

    private static int currentUserId = -1;

    public static synchronized AppDatabase getDatabase(Context context, int userId) {
        if (INSTANCE == null || currentUserId != userId) {
            if (INSTANCE != null) {
                INSTANCE.close();
            }
            String dbName = "app_database_" + userId;
            INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            dbName
                    )
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();
            currentUserId = userId;
        }
        return INSTANCE;
    }


    public static synchronized void reset() {
        if (INSTANCE != null) {
            try { INSTANCE.close(); } catch (Exception ignored) {}
            INSTANCE = null;
        }
        currentUserId = -1;
    }

    public static synchronized AppDatabase getDatabase(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "app_database_temp"
                    )
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return INSTANCE;
    }

    private static AppDatabase USER_DB_INSTANCE;

    public static synchronized AppDatabase getUserDatabase(Context context) {
        if (USER_DB_INSTANCE == null) {
            USER_DB_INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "app_database_users"
                    )
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return USER_DB_INSTANCE;
    }
}