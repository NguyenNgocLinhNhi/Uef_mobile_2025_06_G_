package com.example.paintapp.data.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Ghi log admin đã promote/demote ai, để audit.
 */
@Entity(tableName = "admin_actions")
public class AdminAction {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public int id;

    @ColumnInfo(name = "admin_id")
    public int adminId;

    @ColumnInfo(name = "target_user_id")
    public int targetUserId;

    @ColumnInfo(name = "action")
    public String action; // "PROMOTE" / "DEMOTE"

    @ColumnInfo(name = "timestamp")
    public long timestamp;
}
