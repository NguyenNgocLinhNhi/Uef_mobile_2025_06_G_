package com.example.paintapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.paintapp.data.model.User;

import java.util.List;

@Dao
public interface UserDAO {

    // ✅ Insert user mới (nếu email trùng thì bỏ qua hoặc ghi đè)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(User user);

    // ✅ Lấy user theo email
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User getUserByEmail(String email);

    // ✅ Lấy toàn bộ user
    @Query("SELECT * FROM users")
    List<User> getAllUsers();

    // ✅ Cập nhật avatar riêng
    @Query("UPDATE users SET avatarUri = :avatarUri WHERE userId = :userId")
    void updateAvatar(int userId, String avatarUri);

    // ✅ Cập nhật toàn bộ thông tin user
    @Update
    void update(User user);

    //  Thêm truy vấn tìm kiếm user theo ID hoặc email (phục vụ thanh tìm kiếm)
    @Query("SELECT * FROM users WHERE CAST(userId AS TEXT) LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' ORDER BY userId ASC")
    List<User> searchUsers(String query);

    // Đếm tổng số người dùng
    @Query("SELECT COUNT(*) FROM users WHERE role = 'USER'")
    int countTotalUsers();

    // ✅ HÀM MỚI ĐỂ ĐẾM "PLAYER"
    @Query("SELECT COUNT(*) FROM users WHERE role = 'PLAYER' OR role = 'USER'")
    int countTotalPlayers();

    // ✅ HÀM MỚI ĐỂ ĐẾM NGƯỜI DÙNG MỚI (KHÔNG PHẢI ADMIN)
    @Query("SELECT COUNT(*) FROM users WHERE (role = 'PLAYER' OR role = 'USER') AND createdAt >= :timestamp")
    int countNewPlayersSince(long timestamp);
}
