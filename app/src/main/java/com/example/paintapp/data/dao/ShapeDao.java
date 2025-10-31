package com.example.paintapp.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.paintapp.data.model.Shape;
import java.util.List;

@Dao
public interface ShapeDao {

    @Insert
    void insert(Shape shape);

    @Update
    void update(Shape shape);

    @Delete
    void delete(Shape shape);

    // Lấy tất cả
    @Query("SELECT * FROM shapes ORDER BY id DESC")
    List<Shape> getAllShapes();

    // ✅ Lấy theo ID
    @Query("SELECT * FROM shapes WHERE id = :shapeId LIMIT 1")
    Shape getShapeById(int shapeId);

    // ✅ Lọc theo danh mục
    @Query("SELECT * FROM shapes WHERE category = :category ORDER BY id DESC")
    List<Shape> getShapesByCategory(String category);

    // ✅ Tìm kiếm theo tên (không phân biệt hoa thường)
    @Query("SELECT * FROM shapes WHERE LOWER(name) LIKE '%' || LOWER(:keyword) || '%' ORDER BY id DESC")
    List<Shape> searchShapesByName(String keyword);

    // ✅ Tìm theo hash ảnh
    @Query("SELECT * FROM shapes WHERE imageHash = :hash LIMIT 1")
    Shape getShapeByHash(String hash);
}