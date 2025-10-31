package com.example.paintapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Entity User: Lưu thông tin người dùng trong Room DB.
 * Gồm email, hash mật khẩu, salt, vai trò (ADMIN / PLAYER)
 */
@Entity(tableName = "users")
public class User {
    @PrimaryKey(autoGenerate = true)
    public int userId;

    public String email;
    public String passwordHash;
    public String salt;
    public String role;   // ADMIN / PLAYER
    public String fullName;

    public String gender; // "Nam" hoặc "Nữ"
    public long dobTimestamp;// ngày sinh

    public String avatarUri;
    public long createdAt;
}
