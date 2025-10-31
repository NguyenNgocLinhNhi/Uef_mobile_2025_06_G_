package com.example.paintapp.data.model;

public class TaskSummary {
    public int taskId;
    public String name;
    public String imagePath; // Đổi tên cho rõ ràng
    public String colorPalette; // ✅ Thêm trường mới

    public TaskSummary(int taskId, String name, String imagePath, String colorPalette) {
        this.taskId = taskId;
        this.name = name;
        this.imagePath = imagePath;
        this.colorPalette = colorPalette;
    }
}