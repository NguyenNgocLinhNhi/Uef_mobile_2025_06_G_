package com.example.paintapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.paintapp.data.model.User;
import com.example.paintapp.data.repository.UserRepository;
import com.example.paintapp.utils.PasswordUtils;

public class ForgotPasswordViewModel extends AndroidViewModel {

    private final UserRepository userRepository;
    public MutableLiveData<Boolean> updateResult = new MutableLiveData<>();

    public ForgotPasswordViewModel(@NonNull Application application) {
        super(application);
        userRepository = new UserRepository(application.getApplicationContext());
    }

    public void resetPassword(String email, String newPassword) {
        new Thread(() -> {
            User user = userRepository.getUserByEmail(email);
            if (user == null) {
                updateResult.postValue(false);
                return;
            }

            String newSalt = PasswordUtils.generateSalt();
            String newHash = PasswordUtils.hashPassword(newPassword, newSalt);

            user.salt = newSalt;
            user.passwordHash = newHash;

            userRepository.updateUser(user);
            updateResult.postValue(true);
        }).start();
    }
}
