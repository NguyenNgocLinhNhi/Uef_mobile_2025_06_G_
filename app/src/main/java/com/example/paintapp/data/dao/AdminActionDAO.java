package com.example.paintapp.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;

import com.example.paintapp.data.model.AdminAction;

@Dao
public interface AdminActionDAO {
    @Insert
    long insert(AdminAction action);
}
