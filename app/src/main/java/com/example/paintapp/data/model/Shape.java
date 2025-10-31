package com.example.paintapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "shapes")
public class Shape {

    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String category;
    public String imagePath;
    public String description;
    public long createdAt;
    public String imageHash; // ✅ Dấu vân tay của ảnh

    // ✅ Constructor rỗng cho Room và các thư viện khác
    public Shape() {}

    public Shape(String name, String category, String imagePath, String description, long createdAt, String imageHash) {
        this.name = name;
        this.category = category;
        this.imagePath = imagePath;
        this.description = description;
        this.createdAt = createdAt;
        this.imageHash = imageHash;
    }
}