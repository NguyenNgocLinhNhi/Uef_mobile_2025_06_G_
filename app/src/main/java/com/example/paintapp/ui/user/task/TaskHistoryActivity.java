package com.example.paintapp.ui.user.task;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.paintapp.R;
import com.example.paintapp.adapter.HistoryGridAdapter;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.model.TaskSummary;
import com.example.paintapp.data.repository.ShapeRepository;
import com.example.paintapp.data.repository.TaskAdminRepository;
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.ui.user.AccountActivity;
import com.example.paintapp.ui.user.RankingActivity;
import com.example.paintapp.ui.user.UserHomeActivity;
import com.example.paintapp.utils.SessionManager;
import java.util.ArrayList;
import java.util.List;

public class TaskHistoryActivity extends AppCompatActivity {

    private RecyclerView rvHistoryGrid;
    private HistoryGridAdapter adapter;
    private AppDatabase db;
    private SessionManager sessionManager;
    private TaskAdminRepository taskAdminRepo;
    private ShapeRepository shapeRepo;

    // ✅ Khai báo các nút điều hướng và menu
    private LinearLayout navHome, navTasks, navHistory, navRank;
    private ImageButton btnMenu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_taskhistory);

        initViews();
        initDependencies();

        setupRecyclerView();
        loadCompletedTasks();

        // ✅ Kích hoạt thanh điều hướng và menu
        setupBottomNav();
        setupMenuButton();
    }

    private void initViews() {
        rvHistoryGrid = findViewById(R.id.rvHistoryGrid);
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnMenu = findViewById(R.id.btnMenu); // ✅ Ánh xạ nút menu
        btnBack.setOnClickListener(v -> finish());

        // ✅ Ánh xạ các nút từ bottomNav
        View bottomNavView = findViewById(R.id.bottomNav);
        navHome = bottomNavView.findViewById(R.id.navHome);
        navTasks = bottomNavView.findViewById(R.id.navTasks);
        navHistory = bottomNavView.findViewById(R.id.navHistory);
        navRank = bottomNavView.findViewById(R.id.navRank);
    }

    private void initDependencies() {
        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);
        taskAdminRepo = new TaskAdminRepository(this);
        shapeRepo = new ShapeRepository(this);
    }

    private void setupRecyclerView() {
        rvHistoryGrid.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new HistoryGridAdapter(new ArrayList<>(), summary -> {
            Intent intent = new Intent(TaskHistoryActivity.this, TaskHistoryDetailActivity.class);
            intent.putExtra("TASK_ADMIN_ID", summary.taskId);
            startActivity(intent);
        });
        rvHistoryGrid.setAdapter(adapter);
    }

    private void loadCompletedTasks() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String userEmail = sessionManager.getUserEmail();

            List<Integer> completedTaskIds = db.taskDetailDoneDao().getCompletedTaskIdsForUser(userEmail);

            List<TaskSummary> summaries = new ArrayList<>();
            for (int taskId : completedTaskIds) {
                TaskAdmin task = taskAdminRepo.getTaskById(taskId);
                if (task != null) {
                    Shape shape = shapeRepo.getShapeById(task.shapeId);
                    String imagePath = (shape != null) ? shape.imagePath : null;

                    summaries.add(new TaskSummary(task.id, task.name, imagePath, task.colorPalette));
                }
            }

            runOnUiThread(() -> {
                adapter.updateList(summaries);
            });
        });
    }

    // Cài đặt nút Menu góc phải
    private void setupMenuButton() {
        if (btnMenu == null) return; // Kiểm tra null
        btnMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v);
            // Đảm bảo bạn có file menu R.menu.user_home_menu
            popup.getMenuInflater().inflate(R.menu.user_home_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(this::onMenuItemClick);
            popup.show();
        });
    }

    // Xử lý khi item trong menu được chọn
    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        // Đảm bảo bạn có ID R.id.menu_info và R.id.menu_logout trong file menu
        if (id == R.id.menu_info) {
            // Chuyển sang AccountActivity (Đảm bảo Activity này tồn tại)
            Intent intent = new Intent(this, AccountActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.menu_logout) {
            // Xử lý đăng xuất
            if (sessionManager != null) sessionManager.clear();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish(); // Đóng Activity hiện tại
            return true;
        }
        return false;
    }

    // ✅ HÀM MỚI: Xử lý chuyển hướng cho bottom navigation
    private void setupBottomNav() {
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserHomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        navTasks.setOnClickListener(v -> {
            Intent intent = new Intent(this, TaskListActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        // Đang ở trang History, không cần làm gì
        navHistory.setOnClickListener(v -> {});

        navRank.setOnClickListener(v -> {
            startActivity(new Intent(this, RankingActivity.class));
        });
    }
}