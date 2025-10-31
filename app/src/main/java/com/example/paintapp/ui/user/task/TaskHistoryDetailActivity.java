package com.example.paintapp.ui.user.task;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.adapter.HistoryDetailAdapter;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.model.TaskDetailDone;
import com.example.paintapp.data.repository.TaskAdminRepository;
import com.example.paintapp.utils.SessionManager;

import java.io.File;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class TaskHistoryDetailActivity extends AppCompatActivity {

    private TextView tvTaskName, tvBestScore;
    private ImageView ivBestDrawing;
    private RecyclerView rvHistoryDetails;
    private AppDatabase db;
    private int taskAdminId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_history_detail);

        taskAdminId = getIntent().getIntExtra("TASK_ADMIN_ID", -1);
        if (taskAdminId == -1) {
            finish();
            return;
        }

        initViews();
        db = AppDatabase.getInstance(this);

        loadHistoryDetails();
    }

    private void initViews() {
        tvTaskName = findViewById(R.id.tvTaskName);
        tvBestScore = findViewById(R.id.tvBestScore);
        ivBestDrawing = findViewById(R.id.ivBestDrawing);
        rvHistoryDetails = findViewById(R.id.rvHistoryDetails);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        rvHistoryDetails.setLayoutManager(new LinearLayoutManager(this));
    }

    private void loadHistoryDetails() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            SessionManager sessionManager = new SessionManager(this);
            String userEmail = sessionManager.getUserEmail();

            TaskAdminRepository taskAdminRepo = new TaskAdminRepository(this);
            TaskAdmin currentTask = taskAdminRepo.getTaskById(taskAdminId);

            List<TaskDetailDone> history = db.taskDetailDoneDao().getHistory(userEmail, taskAdminId);
            if (history == null || history.isEmpty()) return;

            // Tìm lần chơi có điểm cao nhất
            TaskDetailDone bestAttempt = Collections.max(history, Comparator.comparingInt(a -> a.score));

            runOnUiThread(() -> {
                if (currentTask != null) {
                    tvTaskName.setText(currentTask.name);
                }

                tvBestScore.setText(String.valueOf(bestAttempt.score));

                // ✅ CHỈ CẦN HIỂN THỊ ẢNH TRỰC TIẾP
                if (bestAttempt.userDrawingPath != null) {
                    Glide.with(this)
                            .load(new File(bestAttempt.userDrawingPath))
                            .into(ivBestDrawing);
                }

                // Hiển thị danh sách tất cả các lần chơi
                HistoryDetailAdapter adapter = new HistoryDetailAdapter(history);
                rvHistoryDetails.setAdapter(adapter);
            });
        });
    }
}