package com.example.paintapp.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks_admin",
        foreignKeys = @ForeignKey(entity = Shape.class,
                parentColumns = "id",
                childColumns = "shapeId",
                onDelete = ForeignKey.CASCADE))
public class TaskAdmin {

    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public int shapeId;
    public String category;     // "Cơ bản" | "Nâng cao"
    public String colorPalette; // "#FF0000,#00FF00,..."
    public String timerType;    // "Count Up" | "Count Down"
    public int timerDuration;   // Thời gian (giây) cho Count Down
    public long createdAt;

    public TaskAdmin() {} // Constructor rỗng
}