package com.example.paintapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.paintapp.data.model.User;
import com.example.paintapp.data.repository.UserRepository;

// ViewModel cho user: quản lý login/register
public class UserViewModel extends AndroidViewModel {
    private final UserRepository userRepo;

    private final MutableLiveData<Boolean> registerResult = new MutableLiveData<>();
    private final MutableLiveData<User> loginResult = new MutableLiveData<>();

    public UserViewModel(@NonNull Application application) {
        super(application);
        userRepo = new UserRepository(application);
    }

    public LiveData<Boolean> getRegisterResult() {
        return registerResult;
    }

    public LiveData<User> getLoginResult() {
        return loginResult;
    }


}
