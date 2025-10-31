package com.example.paintapp.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.paintapp.data.model.User;
import com.example.paintapp.data.repository.UserRepository;
import com.example.paintapp.utils.PasswordUtils;

public class LoginViewModel extends AndroidViewModel {
    private final UserRepository repo;
    public MutableLiveData<User> userLiveData = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application app) {
        super(app);
        repo = new UserRepository(app);
    }

    // ✅ Thực hiện login trên thread phụ
    public void login(String email, String password) {
        new Thread(() -> {
            User u = repo.getUserByEmail(email);
            if (u != null && PasswordUtils.verifyPassword(password, u.passwordHash, u.salt)) {
                userLiveData.postValue(u);  // Đăng nhập thành công
            } else {
                userLiveData.postValue(null); // Sai thông tin
            }
        }).start();
    }
}
