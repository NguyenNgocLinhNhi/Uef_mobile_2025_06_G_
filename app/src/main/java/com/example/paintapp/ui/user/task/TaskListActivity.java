package com.example.paintapp.ui.user.task;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.adapter.UserTaskAdapter;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.repository.TaskAdminRepository;
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.ui.user.AccountActivity;
import com.example.paintapp.ui.user.RankingActivity;
import com.example.paintapp.ui.user.UserHomeActivity;
import com.example.paintapp.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class TaskListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private UserTaskAdapter adapter;
    private TaskAdminRepository taskAdminRepository;
    private TextView tvTitle;
    private Spinner spinnerStatus;
    private ImageButton btnMenu;

    private String category;
    private List<TaskAdmin> allTasksInCategory = new ArrayList<>();

    private LinearLayout navHome, navTasks, navHistory, navRank;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tasklist);

        category = getIntent().getStringExtra("CATEGORY");
        if (category == null) category = "Cơ bản";

        initViews();
        taskAdminRepository = new TaskAdminRepository(this);

        setupRecyclerView();
        setupSpinner();
        setupBottomNav();
        setupMenuButton();

        // Không tải dữ liệu ở đây nữa
    }

    /**
     * ✅ THAY ĐỔI QUAN TRỌNG NHẤT
     * Di chuyển logic tải dữ liệu vào onResume().
     * Hàm này được gọi mỗi khi Activity hiển thị trở lại,
     * đảm bảo danh sách luôn được làm mới sau khi bạn tô màu xong.
     */
    @Override
    protected void onResume() {
        super.onResume();
        loadInitialTasks();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerTasks);
        tvTitle = findViewById(R.id.tvTitle);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        btnMenu = findViewById(R.id.btnMenu);
        tvTitle.setText("Nhiệm vụ " + category);

        View bottomNavView = findViewById(R.id.bottomNav);
        navHome = bottomNavView.findViewById(R.id.navHome);
        navTasks = bottomNavView.findViewById(R.id.navTasks);
        navHistory = bottomNavView.findViewById(R.id.navHistory);
        navRank = bottomNavView.findViewById(R.id.navRank);
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new UserTaskAdapter(this);
        recyclerView.setAdapter(adapter);
    }

    private void setupSpinner() {
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(this,
                R.array.task_status_array, android.R.layout.simple_spinner_item);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(spinnerAdapter);

        spinnerStatus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Chỉ lọc khi đã có dữ liệu
                if (!allTasksInCategory.isEmpty()) {
                    filterTasksByStatus(parent.getItemAtPosition(position).toString());
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadInitialTasks() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            allTasksInCategory = taskAdminRepository.getTasksByCategory(category);
            runOnUiThread(() -> {
                // Sau khi tải dữ liệu mới, áp dụng bộ lọc đang được chọn trên Spinner
                filterTasksByStatus(spinnerStatus.getSelectedItem().toString());
            });
        });
    }

    private void filterTasksByStatus(String status) {
        if (status.equals("Tất cả")) {
            adapter.updateList(allTasksInCategory);
            return;
        }
        AppDatabase.databaseWriteExecutor.execute(() -> {
            SessionManager sessionManager = new SessionManager(this);
            String userEmail = sessionManager.getUserEmail();
            AppDatabase db = AppDatabase.getInstance(this);
            List<TaskAdmin> filteredList = new ArrayList<>();
            for (TaskAdmin task : allTasksInCategory) {
                Integer bestScore = db.taskDetailDoneDao().getBestScore(userEmail, task.id);
                boolean hasCompleted = bestScore != null && bestScore > 0;
                if (status.equals("Đã hoàn thành") && hasCompleted) {
                    filteredList.add(task);
                } else if (status.equals("Chưa hoàn thành") && !hasCompleted) {
                    filteredList.add(task);
                }
            }
            runOnUiThread(() -> adapter.updateList(filteredList));
        });
    }

    // --- CÁC HÀM XỬ LÝ MENU VÀ BOTTOM NAV (GIỮ NGUYÊN) ---
    private void setupMenuButton() {
        btnMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v);
            popup.getMenuInflater().inflate(R.menu.user_home_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(this::onMenuItemClick);
            popup.show();
        });
    }

    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        // Đảm bảo bạn có ID R.id.menu_info và R.id.menu_logout trong file menu
        if (id == R.id.menu_info) {
            // Chuyển sang AccountActivity (Đảm bảo Activity này tồn tại)
            Intent intent = new Intent(this, AccountActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.menu_logout) {
            new SessionManager(this).clear();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return false;
    }

    private void setupBottomNav() {
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, UserHomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });
        navTasks.setOnClickListener(v -> {});
        navHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, TaskHistoryActivity.class));
        });
        navRank.setOnClickListener(v -> {
            startActivity(new Intent(this, RankingActivity.class));
        });
    }
}