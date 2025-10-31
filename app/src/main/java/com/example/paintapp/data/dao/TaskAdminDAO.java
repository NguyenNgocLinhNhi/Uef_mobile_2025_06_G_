package com.example.paintapp.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.paintapp.data.model.TaskAdmin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Dao
public interface TaskAdminDAO {

    @Insert
    void insert(TaskAdmin taskAdmin);

    @Update
    void update(TaskAdmin taskAdmin);

    @Delete
    void delete(TaskAdmin taskAdmin);

    @Query("SELECT * FROM tasks_admin ORDER BY id DESC")
    List<TaskAdmin> getAllTasks();

    @Query("SELECT * FROM tasks_admin WHERE id = :taskId LIMIT 1")
    TaskAdmin getTaskById(int taskId);

    @Query("SELECT * FROM tasks_admin WHERE category = :category ORDER BY id DESC")
    List<TaskAdmin> getTasksByCategory(String category);

    @Query("SELECT * FROM tasks_admin WHERE LOWER(name) LIKE '%' || LOWER(:keyword) || '%' ORDER BY id DESC")
    List<TaskAdmin> searchTasksByName(String keyword);

    @Query("SELECT COUNT(*) FROM tasks_admin")
    int countTotalTasks();

    // ✅ Check nhiệm vụ trùng tên
    @Query("SELECT COUNT(*) FROM tasks_admin WHERE LOWER(name) = LOWER(:name)")
    int countByName(String name);

    // ✅ Check trùng hình dạng + màu
    @Query("SELECT COUNT(*) FROM tasks_admin WHERE shapeId = :shapeId AND LOWER(colorPalette) = LOWER(:colorHex)")
    int countByShapeAndColor(int shapeId, String colorHex);

    // ✅ Lấy chuỗi màu lưu trong DB (VD: "#FF5733, #C70039, #900C3F")
    @Query("SELECT colorPalette FROM tasks_admin WHERE id = :taskId LIMIT 1")
    String getColorPaletteByTaskId(int taskId);

    //Đếm số lượng nhiệm vụ (TaskAdmin) đang sử dụng một shapeId cụ thể.
    @Query("SELECT COUNT(*) FROM tasks_admin WHERE shapeId = :shapeId")

    int countTasksUsingShape(int shapeId);
    // ⚙️ Hàm parse chuỗi thành List<String>
    static List<String> parseColorPalette(String colorPalette) {
        List<String> colors = new ArrayList<>();
        if (colorPalette == null || colorPalette.trim().isEmpty()) {
            return colors;
        }

        // Loại bỏ ký tự thừa
        String clean = colorPalette
                .replace("[", "")
                .replace("]", "")
                .replace("\"", "")
                .trim();

        // Cắt chuỗi theo dấu phẩy
        for (String color : clean.split(",")) {
            color = color.trim();
            if (!color.isEmpty()) {
                // Nếu chưa có dấu # thì thêm vào
                if (!color.startsWith("#")) {
                    color = "#" + color;
                }
                colors.add(color);
            }
        }

        return colors;
    }

    // ✅ Hàm gọi tiện lợi trong Activity
    default List<String> getColorListForTask(int taskId) {
        String palette = getColorPaletteByTaskId(taskId);
        List<String> list = parseColorPalette(palette);

        // Nếu DB trống thì trả màu mặc định
        if (list.isEmpty()) {
            list = getDefaultColors();
        }

        return list;
    }

    // 🎨 Màu mặc định (giống bạn đưa)
    static List<String> getDefaultColors() {
        return Arrays.asList(
                "#FF5733", "#C70039", "#900C3F", "#581845",
                "#FFC300", "#DAF7A6", "#3498DB", "#2ECC71",
                "#F1C40F", "#E74C3C", "#8E44AD", "#34495E"
        );
    }
}
