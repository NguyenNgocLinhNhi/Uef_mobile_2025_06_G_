package com.example.paintapp.ui.user; // Đảm bảo đúng package

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.User;
import com.example.paintapp.utils.PasswordUtils;
import com.example.paintapp.utils.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputEditText etOldPassword, etNewPassword, etConfirmPassword;
    private Button btnUpdatePassword, btnCancelPassword;
    private ImageButton btnBackPassword;

    private AppDatabase db;
    private SessionManager sessionManager;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        initViews();
        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        loadCurrentUser(); // Lấy thông tin user hiện tại để kiểm tra mật khẩu cũ
        setupListeners();
    }

    private void initViews() {
        etOldPassword = findViewById(R.id.etOldPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnUpdatePassword = findViewById(R.id.btnUpdatePassword);
        btnCancelPassword = findViewById(R.id.btnCancelPassword);
        btnBackPassword = findViewById(R.id.btnBackPassword);
    }

    private void loadCurrentUser() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentUser = db.userDao().getUserByEmail(sessionManager.getUserEmail());
        });
    }

    private void setupListeners() {
        btnBackPassword.setOnClickListener(v -> finish());
        btnCancelPassword.setOnClickListener(v -> finish());
        btnUpdatePassword.setOnClickListener(v -> handleChangePassword());
    }

    private void handleChangePassword() {
        String oldPassword = etOldPassword.getText().toString();
        String newPassword = etNewPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        // Kiểm tra input trống
        if (TextUtils.isEmpty(oldPassword) || TextUtils.isEmpty(newPassword) || TextUtils.isEmpty(confirmPassword)) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        // Kiểm tra mật khẩu mới trùng khớp
        if (!newPassword.equals(confirmPassword)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            etConfirmPassword.requestFocus();
            return;
        } else {
            etConfirmPassword.setError(null); // Xóa lỗi nếu đã khớp
        }

        // Nên có thêm kiểm tra độ mạnh mật khẩu mới ở đây (ví dụ: > 6 ký tự)
        if (newPassword.length() < 6) {
            etNewPassword.setError("Mật khẩu mới phải có ít nhất 6 ký tự");
            etNewPassword.requestFocus();
            return;
        } else {
            etNewPassword.setError(null);
        }


        // Kiểm tra mật khẩu cũ (chạy trên luồng nền)
        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (currentUser == null) {
                runOnUiThread(() -> Toast.makeText(this, "Lỗi: Không tìm thấy người dùng.", Toast.LENGTH_SHORT).show());
                return;
            }

            // Xác thực mật khẩu cũ
            boolean isOldPasswordCorrect = PasswordUtils.verifyPassword(oldPassword, currentUser.passwordHash, currentUser.salt);

            if (!isOldPasswordCorrect) {
                runOnUiThread(() -> {
                    etOldPassword.setError("Mật khẩu cũ không chính xác");
                    etOldPassword.requestFocus();
                });
                return;
            } else {
                runOnUiThread(() -> etOldPassword.setError(null));
            }


            // Mật khẩu cũ đúng, tiến hành cập nhật mật khẩu mới
            String newSalt = PasswordUtils.generateSalt();
            String newPasswordHash = PasswordUtils.hashPassword(newPassword, newSalt);

            currentUser.passwordHash = newPasswordHash;
            currentUser.salt = newSalt;

            db.userDao().update(currentUser);

            runOnUiThread(() -> {
                Toast.makeText(ChangePasswordActivity.this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                finish(); // Quay lại màn hình Account
            });
        });
    }
}