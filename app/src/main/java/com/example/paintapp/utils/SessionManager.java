package com.example.paintapp.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.paintapp.data.model.User;

public class SessionManager {
    private static final String PREF_NAME = "paintapp_session";

    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_FULLNAME = "full_name";
    // ✅ Thêm flag ghi nhớ đăng nhập
    private static final String KEY_REMEMBER_ME = "remember_me";

    private static final String KEY_SAVED_PASSWORD = "saved_password";
    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ✅ Lưu thông tin người dùng
    public void saveUser(User user) {
        prefs.edit()
                .putInt(KEY_USER_ID, user.userId)
                .putString(KEY_EMAIL, user.email)
                .putString(KEY_ROLE, user.role)
                .putString(KEY_FULLNAME, user.fullName)
                .apply();
    }

    public User getUser() {
        User user = new User();
        user.userId = getUserId();
        user.email = getUserEmail();
        user.role = getUserRole();
        user.fullName = getFullName();
        return user;
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getUserEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    public String getUserRole() {
        return prefs.getString(KEY_ROLE, null);
    }

    public String getFullName() {
        return prefs.getString(KEY_FULLNAME, "Guest");
    }

    public void savePassword(String password) {
        prefs.edit().putString(KEY_SAVED_PASSWORD, password).apply();
    }

    public String getSavedPassword() {
        return prefs.getString(KEY_SAVED_PASSWORD, "");
    }

    // Xóa session (khi logout)
    public void clear() {
        prefs.edit().clear().apply();
    }

    // Kiểm tra đăng nhập
    public boolean isLoggedIn() {
        return getUserId() != -1 && getUserRole() != null;
    }

    // Thêm phần "Ghi nhớ đăng nhập"
    public void setRememberMe(boolean remember) {
        prefs.edit().putBoolean(KEY_REMEMBER_ME, remember).apply();
    }

    public boolean isRemembered() {
        return prefs.getBoolean(KEY_REMEMBER_ME, false);
    }
}
