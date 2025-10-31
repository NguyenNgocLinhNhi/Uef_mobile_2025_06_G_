package com.example.paintapp.data.repository;

import android.content.Context;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.dao.TaskAdminDAO;
import com.example.paintapp.data.model.TaskAdmin;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;

public class TaskAdminRepository {

    private final TaskAdminDAO taskAdminDao;

    public TaskAdminRepository(Context context) {
        taskAdminDao = AppDatabase.getInstance(context).taskAdminDao();
    }

    // Helper...
    private <T> T execute(Callable<T> callable) {
        Future<T> future = AppDatabase.databaseWriteExecutor.submit(callable);
        try { return future.get(); }
        catch (Exception e) { e.printStackTrace(); return null; }
    }

    public void insert(TaskAdmin task) {
        AppDatabase.databaseWriteExecutor.execute(() -> taskAdminDao.insert(task));
    }
    public void update(TaskAdmin task) {
        AppDatabase.databaseWriteExecutor.execute(() -> taskAdminDao.update(task));
    }
    public void delete(TaskAdmin task) {
        AppDatabase.databaseWriteExecutor.execute(() -> taskAdminDao.delete(task));
    }
    public List<TaskAdmin> getAllTasks() { return execute(taskAdminDao::getAllTasks); }
    public TaskAdmin getTaskById(int id) { return execute(() -> taskAdminDao.getTaskById(id)); }
    public List<TaskAdmin> getTasksByCategory(String cat) { return execute(() -> taskAdminDao.getTasksByCategory(cat)); }
    public List<TaskAdmin> searchTasksByName(String key) { return execute(() -> taskAdminDao.searchTasksByName(key)); }

    // ✅ Thêm hàm kiểm tra trùng
    public boolean isDuplicateName(String name) {
        return taskAdminDao.countByName(name) > 0;
    }

    public boolean isDuplicateShapeAndColor(int shapeId, String colorHex) {
        return taskAdminDao.countByShapeAndColor(shapeId, colorHex) > 0;
    }
}