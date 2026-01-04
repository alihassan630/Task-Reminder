package com.example.taskreminder;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "task_table")
public class Task {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String title;
    private String description;
    private long timeInMillis;
    private String ringtoneUri;

    public Task(String title, String description, long timeInMillis, String ringtoneUri) {
        this.title = title;
        this.description = description;
        this.timeInMillis = timeInMillis;
        this.ringtoneUri = ringtoneUri;
    }

    // GETTERS (Required by Room)
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public long getTimeInMillis() { return timeInMillis; }
    public String getRingtoneUri() { return ringtoneUri; }

    // SETTERS (Required by Room for Auto-Generated IDs)
    public void setId(int id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setTimeInMillis(long timeInMillis) { this.timeInMillis = timeInMillis; }
    public void setRingtoneUri(String ringtoneUri) { this.ringtoneUri = ringtoneUri; }
}