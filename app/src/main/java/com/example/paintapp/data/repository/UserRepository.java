package com.example.paintapp.data.repository;

import android.content.Context;

import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.dao.UserDAO;
import com.example.paintapp.data.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * Repository trung gian giữa UI và Database.
 * Đảm bảo các thao tác DB chạy trên background thread.
 */
public class UserRepository {
    private final UserDAO userDao;

    public UserRepository(Context context) {
        userDao = AppDatabase.getInstance(context).userDao();
    }

    // ✅ Lấy user theo email (chạy nền, không block UI)
    public User getUserByEmail(String email) {
        Callable<User> callable = () -> userDao.getUserByEmail(email);
        Future<User> future = AppDatabase.databaseWriteExecutor.submit(callable);
        try {
            return future.get(); // chờ kết quả (chạy trên thread phụ)
        } catch (ExecutionException | InterruptedException e) {
            e.printStackTrace();
            return null;
        }
    }

    // ✅ Thêm user mới
    public long insertUser(User user) {
        Callable<Long> callable = () -> userDao.insert(user);
        Future<Long> future = AppDatabase.databaseWriteExecutor.submit(callable);
        try {
            return future.get();
        } catch (ExecutionException | InterruptedException e) {
            e.printStackTrace();
            return -1;
        }
    }

    // ✅ Cập nhật toàn bộ user
    public void updateUser(User user) {
        AppDatabase.databaseWriteExecutor.execute(() -> userDao.update(user));
    }

    // ✅ Cập nhật riêng avatarUri
    public void updateAvatar(int userId, String avatarUri) {
        AppDatabase.databaseWriteExecutor.execute(() -> userDao.updateAvatar(userId, avatarUri));
    }

    public List<User> getAllUsers() {
        Callable<List<User>> callable = () -> userDao.getAllUsers();
        Future<List<User>> future = AppDatabase.databaseWriteExecutor.submit(callable);
        try {
            return future.get();
        } catch (ExecutionException | InterruptedException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Tìm user theo id hoặc email (keyword): chạy nền, trả về List
    public List<User> searchUsers(String keyword) {
        Callable<List<User>> callable = () -> userDao.searchUsers("%" + keyword + "%");
        Future<List<User>> future = AppDatabase.databaseWriteExecutor.submit(callable);
        try {
            return future.get();
        } catch (ExecutionException | InterruptedException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }
}
