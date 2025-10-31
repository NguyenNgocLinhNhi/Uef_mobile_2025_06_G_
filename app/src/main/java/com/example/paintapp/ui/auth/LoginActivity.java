package com.example.paintapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.paintapp.R;
import com.example.paintapp.ui.admin.AdminActivity;
import com.example.paintapp.ui.user.UserHomeActivity;
import com.example.paintapp.utils.SessionManager;
import com.example.paintapp.viewmodel.LoginViewModel;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRemember;
    private SessionManager sessionManager;
    private LoginViewModel loginViewModel;

    private ActivityResultLauncher<Intent> registerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        sessionManager = new SessionManager(this);
        loginViewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        // ✅ Nhận kết quả từ RegisterActivity
        registerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        String email = data.getStringExtra("email");
                        String password = data.getStringExtra("password");

                        etEmail.setText(email);
                        etPassword.setText(password);
                        cbRemember.setChecked(true);
                        Toast.makeText(this, "Đăng ký thành công! Vui lòng đăng nhập.", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // ✅ Ghi nhớ đăng nhập (nếu có)
        if (sessionManager.isRemembered()) {
            etEmail.setText(sessionManager.getUserEmail());
            etPassword.setText(sessionManager.getSavedPassword());
            cbRemember.setChecked(true);
        }

        // ✅ Xử lý nút đăng nhập
        findViewById(R.id.btnLogin).setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                return;
            }

            loginViewModel.login(email, password);
        });

        // ✅ Quên mật khẩu
        findViewById(R.id.tvForgotPassword).setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class))
        );

        // ✅ Xử lý kết quả đăng nhập
        loginViewModel.userLiveData.observe(this, user -> {
            if (user != null) {
                sessionManager.saveUser(user);
                sessionManager.setRememberMe(cbRemember.isChecked());

                if (cbRemember.isChecked())
                    sessionManager.savePassword(etPassword.getText().toString());
                else
                    sessionManager.savePassword("");

                // ✅ Lưu email người đăng nhập (đặc biệt là admin)
                getSharedPreferences("UserPrefs", MODE_PRIVATE)
                        .edit()
                        .putString("email", user.email)
                        .apply();

                Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();

                if ("ADMIN".equalsIgnoreCase(user.role)) {
                    startActivity(new Intent(this, AdminActivity.class));
                } else {
                    Intent intent = new Intent(this, UserHomeActivity.class);
                    intent.putExtra("user_name", user.fullName);
                    startActivity(intent);
                }

                finish();
            } else {
                Toast.makeText(this, "Sai email hoặc mật khẩu", Toast.LENGTH_SHORT).show();
            }
        });

        // ✅ Chuyển sang trang đăng ký
        findViewById(R.id.tvRegister).setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class))
        );
    }
}
