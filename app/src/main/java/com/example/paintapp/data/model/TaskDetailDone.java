package com.example.paintapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "detail_done")
public class TaskDetailDone {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int taskAdminId;
    public String userEmail;
    public int score;
    public String timeUsed;     // Ví dụ: "1:25"

    public String status;
    public long timestamp;

    public String userDrawingPath;

    public TaskDetailDone(int taskAdminId, String userEmail, int score, String timeUsed,String status, long timestamp,String userDrawingPath) {
        this.taskAdminId = taskAdminId;
        this.userEmail = userEmail;
        this.score = score;
        this.timeUsed = timeUsed;
        this.status=status;
        this.timestamp = timestamp;
        this.userDrawingPath = userDrawingPath;
    }
}
