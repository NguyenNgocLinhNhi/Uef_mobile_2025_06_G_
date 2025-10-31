package com.example.paintapp.ui.admin;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.adapter.AdminHistoryAdapter; // Sử dụng Adapter mới
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskDetailDone;

import java.util.List;

public class AdminUserHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_USER_EMAIL = "user_email";
    private static final String TAG = "AdminUserHistory";

    private TextView tvUserEmailSubTitle, tvAdminNoHistory;
    private RecyclerView rvAdminUserHistory;
    private ImageButton btnBackHistory;
    private AppDatabase db;
    private String userEmailToView;
    private AdminHistoryAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_user_history);

        userEmailToView = getIntent().getStringExtra(EXTRA_USER_EMAIL);

        if (userEmailToView == null || userEmailToView.isEmpty()) {
            Log.e(TAG, "Email người dùng không được cung cấp trong Intent extras.");
            Toast.makeText(this, "Lỗi: Không thể tải lịch sử người dùng.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Log.d(TAG, "Đang xem lịch sử cho: " + userEmailToView);
        initViews();
        db = AppDatabase.getInstance(this);
        setupRecyclerView();
        loadHistory();
    }

    private void initViews() {
        tvUserEmailSubTitle = findViewById(R.id.tvUserEmailSubTitle);
        tvAdminNoHistory = findViewById(R.id.tvAdminNoHistory);
        rvAdminUserHistory = findViewById(R.id.rvAdminUserHistory);
        btnBackHistory = findViewById(R.id.btnBackHistory);

        tvUserEmailSubTitle.setText(userEmailToView);
        btnBackHistory.setOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        rvAdminUserHistory.setLayoutManager(new LinearLayoutManager(this));
        // Adapter sẽ được tạo và gán trong loadHistory
    }

    private void loadHistory() {
        Log.d(TAG, "Bắt đầu tải lịch sử cho " + userEmailToView);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<TaskDetailDone> userHistory = null;
            try {
                userHistory = db.taskDetailDoneDao().getAllHistoryForUser(userEmailToView);
            } catch (Exception e) {
                Log.e(TAG, "Lỗi khi truy vấn lịch sử từ DB", e);
            }
            final List<TaskDetailDone> finalUserHistory = userHistory;

            runOnUiThread(() -> {
                if (finalUserHistory == null || finalUserHistory.isEmpty()) {
                    Log.d(TAG, "Không tìm thấy lịch sử cho " + userEmailToView);
                    tvAdminNoHistory.setVisibility(View.VISIBLE);
                    rvAdminUserHistory.setVisibility(View.GONE);
                } else {
                    Log.d(TAG, "Tìm thấy " + finalUserHistory.size() + " mục lịch sử.");
                    tvAdminNoHistory.setVisibility(View.GONE);
                    rvAdminUserHistory.setVisibility(View.VISIBLE);

                    // Sử dụng AdminHistoryAdapter
                    adapter = new AdminHistoryAdapter(finalUserHistory, this);
                    rvAdminUserHistory.setAdapter(adapter);
                }
            });
        });
    }
}