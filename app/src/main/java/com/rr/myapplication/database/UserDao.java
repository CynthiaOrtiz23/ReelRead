package com.rr.myapplication.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.rr.myapplication.model.User;
import java.util.List;

@Dao
public interface UserDao {

    @Insert
    long insert(User user); // returns new row id

    @Update
    void update(User user);

    @Query("SELECT * FROM users ORDER BY id ASC")
    List<User> getAllProfiles();

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    User getById(int id);

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    User getByUsername(String username);

    @Query("DELETE FROM users WHERE id = :id")
    void deleteById(int id);
}