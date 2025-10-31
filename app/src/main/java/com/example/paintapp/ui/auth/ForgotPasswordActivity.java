package com.example.paintapp.ui.auth;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.paintapp.R;
import com.example.paintapp.viewmodel.ForgotPasswordViewModel;
import com.google.android.material.textfield.TextInputEditText;

public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputEditText etEmailForgot, etNewPassword;
    private Button btnSave;
    private ForgotPasswordViewModel forgotPasswordViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        // --- Ánh xạ View ---
        etEmailForgot = findViewById(R.id.etEmailForgot);
        etNewPassword = findViewById(R.id.etNewPassword);
        btnSave = findViewById(R.id.btnSavePassword);

        // --- Khởi tạo ViewModel ---
        forgotPasswordViewModel = new ViewModelProvider(this).get(ForgotPasswordViewModel.class);

        // --- Lắng nghe kết quả ---
        forgotPasswordViewModel.updateResult.observe(this, success -> {
            if (success) {
                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Không tìm thấy tài khoản!", Toast.LENGTH_SHORT).show();
            }
        });

        // --- Nút lưu ---
        btnSave.setOnClickListener(v -> {
            String email = etEmailForgot.getText() != null ? etEmailForgot.getText().toString().trim() : "";
            String newPass = etNewPassword.getText() != null ? etNewPassword.getText().toString().trim() : "";

            if (email.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                return;
            }

            forgotPasswordViewModel.resetPassword(email, newPass);
        });
    }
}
