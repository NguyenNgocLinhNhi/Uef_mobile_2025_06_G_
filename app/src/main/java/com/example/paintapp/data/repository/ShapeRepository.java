package com.example.paintapp.data.repository;

import android.content.Context;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.dao.ShapeDao;
import com.example.paintapp.data.model.Shape;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;

public class ShapeRepository {

    private final ShapeDao shapeDao;

    public ShapeRepository(Context context) {
        shapeDao = AppDatabase.getInstance(context).shapeDao();
    }

    public void insert(Shape shape) {
        AppDatabase.databaseWriteExecutor.execute(() -> shapeDao.insert(shape));
    }

    public void update(Shape shape) {
        AppDatabase.databaseWriteExecutor.execute(() -> shapeDao.update(shape));
    }

    public void delete(Shape shape) {
        AppDatabase.databaseWriteExecutor.execute(() -> shapeDao.delete(shape));
    }

    // Helper để chạy các hàm query và lấy kết quả
    private <T> T execute(Callable<T> callable) {
        Future<T> future = AppDatabase.databaseWriteExecutor.submit(callable);
        try {
            return future.get();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Shape> getAllShapes() {
        return execute(shapeDao::getAllShapes);
    }

    public Shape getShapeById(int shapeId) {
        return execute(() -> shapeDao.getShapeById(shapeId));
    }

    public List<Shape> getShapesByCategory(String category) {
        return execute(() -> shapeDao.getShapesByCategory(category));
    }

    public List<Shape> searchShapesByName(String keyword) {
        return execute(() -> shapeDao.searchShapesByName(keyword));
    }

    public Shape getShapeByHash(String hash) {
        return execute(() -> shapeDao.getShapeByHash(hash));
    }
}