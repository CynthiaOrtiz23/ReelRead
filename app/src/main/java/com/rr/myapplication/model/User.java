package com.rr.myapplication.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String username;
    private String displayName;
    private String profilePicUri;

    public User(String username, String displayName, String profilePicUri) {
        this.username      = username;
        this.displayName   = displayName.isEmpty() ? username : displayName;
        this.profilePicUri = profilePicUri == null ? "" : profilePicUri;
    }

    public int    getId()                    { return id; }
    public void   setId(int id)              { this.id = id; }
    public String getUsername()              { return username; }
    public void   setUsername(String v)      { this.username = v; }

    public String getDisplayName()           { return displayName; }
    public void   setDisplayName(String v)   { this.displayName = v; }

    public String getProfilePicUri()         { return profilePicUri; }
    public void   setProfilePicUri(String v) { this.profilePicUri = v; }
}