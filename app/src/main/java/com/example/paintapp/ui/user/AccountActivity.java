package com.example.paintapp.ui.user; // Đảm bảo đúng package

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.User;
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.utils.SessionManager;
import com.google.android.material.imageview.ShapeableImageView;

import java.io.File;

public class AccountActivity extends AppCompatActivity {

    private ShapeableImageView ivAvatar;
    private TextView tvUsername;
    private Button btnPersonalInfo, btnChangePassword, btnLogout;
    private ImageButton btnBack;

    private AppDatabase db;
    private SessionManager sessionManager;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account);

        initViews();
        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        setupListeners();
    }

    // ✅ Tải dữ liệu trong onResume để cập nhật khi quay lại từ màn hình chỉnh sửa
    @Override
    protected void onResume() {
        super.onResume();
        loadUserData();
    }

    private void initViews() {
        ivAvatar = findViewById(R.id.ivAvatar);
        tvUsername = findViewById(R.id.tvUsername);
        btnPersonalInfo = findViewById(R.id.btnPersonalInfo);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnLogout = findViewById(R.id.btnLogout);
        btnBack = findViewById(R.id.btnBack);
    }

    private void loadUserData() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String userEmail = sessionManager.getUserEmail();
            currentUser = db.userDao().getUserByEmail(userEmail);

            runOnUiThread(() -> {
                if (currentUser != null) {
                    tvUsername.setText(currentUser.fullName != null ? currentUser.fullName : currentUser.email);

                    // Hiển thị Avatar
                    if (currentUser.avatarUri != null && !currentUser.avatarUri.isEmpty()) {
                        Uri avatarUri = Uri.parse(currentUser.avatarUri);
                        // Kiểm tra xem URI có phải là file path không
                        if ("file".equals(avatarUri.getScheme())) {
                            Glide.with(this)
                                    .load(new File(avatarUri.getPath()))
                                    .placeholder(R.drawable.ic_image_placeholder)
                                    .error(R.drawable.ic_image_placeholder) // Ảnh lỗi
                                    .circleCrop() // Bo tròn nếu cần (ShapeableImageView đã làm)
                                    .into(ivAvatar);
                        } else {
                            // Xử lý các loại URI khác nếu cần (ví dụ: content://)
                            Glide.with(this)
                                    .load(avatarUri)
                                    .placeholder(R.drawable.ic_image_placeholder)
                                    .error(R.drawable.ic_image_placeholder)
                                    .circleCrop()
                                    .into(ivAvatar);
                        }
                    } else {
                        ivAvatar.setImageResource(R.drawable.ic_image_placeholder);
                    }
                } else {
                    // Xử lý trường hợp không tìm thấy user (nên đăng xuất)
                    Toast.makeText(this, "Lỗi: Không tìm thấy thông tin người dùng.", Toast.LENGTH_SHORT).show();
                    logout();
                }
            });
        });
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish()); // Nút quay lại

        btnPersonalInfo.setOnClickListener(v -> {
            Intent intent = new Intent(AccountActivity.this, PersonalInfoActivity.class);
            startActivity(intent);
        });

        btnChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(AccountActivity.this, ChangePasswordActivity.class);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> logout());
    }

    private void logout() {
        sessionManager.clear();
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}