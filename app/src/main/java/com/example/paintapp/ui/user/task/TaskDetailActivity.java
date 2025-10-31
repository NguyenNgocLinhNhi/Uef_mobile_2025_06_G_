package com.example.paintapp.ui.user.task;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Point;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.model.TaskDetailDone;
import com.example.paintapp.data.repository.ShapeRepository;
import com.example.paintapp.data.repository.TaskAdminRepository;
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.ui.user.AccountActivity;
import com.example.paintapp.ui.user.RankingActivity;
import com.example.paintapp.ui.user.UserHomeActivity;
import com.example.paintapp.utils.SessionManager;

import java.io.File;
import java.util.LinkedList;
import java.util.Queue;

public class TaskDetailActivity extends AppCompatActivity {

    private TextView tvTaskName, tvTaskStatus, tvTaskDescription, tvTaskTime, tvTaskColor;
    private ImageView imgTask;
    private Button btnStartColoring;
    private ImageButton btnBack, btnMenu;
    private LinearLayout navHome, navTasks, navHistory, navRank;

    private AppDatabase db;
    private TaskAdminRepository taskAdminRepo;
    private ShapeRepository shapeRepo;
    private SessionManager sessionManager;
    private int taskAdminId;
    private TaskAdmin currentTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_taskdetail);

        taskAdminId = getIntent().getIntExtra("TASK_ADMIN_ID", -1);
        if (taskAdminId == -1) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID nhiệm vụ", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        db = AppDatabase.getInstance(this);
        taskAdminRepo = new TaskAdminRepository(this);
        shapeRepo = new ShapeRepository(this);
        sessionManager = new SessionManager(this);

        loadTaskDetails();
        setupBottomNav();
        setupMenuButton();
    }

    private void initViews() {
        tvTaskName = findViewById(R.id.tvTaskName);
        tvTaskStatus = findViewById(R.id.tvTaskStatus);
        tvTaskDescription = findViewById(R.id.tvTaskDescription);
        tvTaskTime = findViewById(R.id.tvTaskTime);
        tvTaskColor = findViewById(R.id.tvTaskColor);
        imgTask = findViewById(R.id.imgTask);
        btnStartColoring = findViewById(R.id.btnStartColoring);
        btnBack = findViewById(R.id.btnBack);
        btnMenu = findViewById(R.id.btnMenu);

        LinearLayout bottomNav = findViewById(R.id.bottomNav);
        navHome = bottomNav.findViewById(R.id.navHome);
        navTasks = bottomNav.findViewById(R.id.navTasks);
        navHistory = bottomNav.findViewById(R.id.navHistory);
        navRank = bottomNav.findViewById(R.id.navRank);

        btnBack.setOnClickListener(v -> finish());
    }

    private void loadTaskDetails() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentTask = taskAdminRepo.getTaskById(taskAdminId);
            if (currentTask == null) return;

            Shape shape = shapeRepo.getShapeById(currentTask.shapeId);
            String userEmail = sessionManager.getUserEmail();
            TaskDetailDone done = db.taskDetailDoneDao().getByUserAndTask(userEmail, taskAdminId);

            runOnUiThread(() -> {
                tvTaskName.setText(currentTask.name);

                // ✅ ĐÂY LÀ DÒNG DUY NHẤT ĐƯỢC THAY ĐỔI
                String timerInfo = currentTask.timerType.equals("Count Down")
                        ? "Count Down - " + currentTask.timerDuration + " giây"
                        : "Count Up - "+ currentTask.timerDuration + " giây";
                tvTaskTime.setText(timerInfo);

                if (currentTask.colorPalette != null)
                    tvTaskColor.setText(currentTask.colorPalette.replace(",", ", "));

                if (shape != null)
                    tvTaskDescription.setText(shape.description);

                boolean isDone = done != null && "done".equalsIgnoreCase(done.status);

                if (isDone) {
                    tvTaskStatus.setText("Đã hoàn thành");
                    tvTaskStatus.setTextColor(Color.parseColor("#4CAF50"));
                    btnStartColoring.setEnabled(false);
                    btnStartColoring.setText("Đã hoàn thành");
                    btnStartColoring.setAlpha(0.6f);
                } else {
                    tvTaskStatus.setText("Chưa hoàn thành");
                    tvTaskStatus.setTextColor(Color.parseColor("#FF5722"));
                    btnStartColoring.setEnabled(true);
                    btnStartColoring.setText("Bắt đầu tô màu");
                    btnStartColoring.setAlpha(1f);

                    btnStartColoring.setOnClickListener(v -> {
                        Intent intent = new Intent(this, ColoringActivity.class);
                        intent.putExtra("TASK_ADMIN_ID", currentTask.id);
                        startActivity(intent);
                    });
                }

                // Luôn hiển thị ảnh có màu (tô trong viền)
                if (shape != null && currentTask.colorPalette != null) {
                    String firstColor = currentTask.colorPalette.split(",")[0];
                    int color = Color.parseColor(firstColor);
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        Bitmap filled = createFloodFillPreview(shape.imagePath, color);
                        runOnUiThread(() -> {
                            if (filled != null) imgTask.setImageBitmap(filled);
                            else Glide.with(this).load(new File(shape.imagePath)).into(imgTask);
                        });
                    });
                } else if (shape != null) {
                    Glide.with(this).load(new File(shape.imagePath)).into(imgTask);
                }
            });
        });
    }

    // (Các hàm còn lại: createFloodFillPreview, setupMenuButton, onMenuItemClick, setupBottomNav giữ nguyên)
    private Bitmap createFloodFillPreview(String imagePath, int fillColor) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inMutable = true;
            Bitmap bitmap = BitmapFactory.decodeFile(imagePath, options);
            if (bitmap == null) return null;
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            int startX = width / 2;
            int startY = height / 2;
            int targetColor = bitmap.getPixel(startX, startY);
            if (Color.red(targetColor) < 200 && Color.green(targetColor) < 200 && Color.blue(targetColor) < 200) {
                return bitmap;
            }
            int borderThreshold = 40;
            int targetTolerance = 60;
            Queue<Point> queue = new LinkedList<>();
            boolean[][] visited = new boolean[width][height];
            queue.add(new Point(startX, startY));
            while (!queue.isEmpty()) {
                Point p = queue.poll();
                int x = p.x;
                int y = p.y;
                if (x < 0 || x >= width || y < 0 || y >= height) continue;
                if (visited[x][y]) continue;
                visited[x][y] = true;
                int currentColor = bitmap.getPixel(x, y);
                if (Color.red(currentColor) < borderThreshold && Color.green(currentColor) < borderThreshold && Color.blue(currentColor) < borderThreshold) {
                    continue;
                }
                if (Math.abs(Color.red(currentColor) - Color.red(targetColor)) > targetTolerance ||
                        Math.abs(Color.green(currentColor) - Color.green(targetColor)) > targetTolerance ||
                        Math.abs(Color.blue(currentColor) - Color.blue(targetColor)) > targetTolerance) {
                    continue;
                }
                bitmap.setPixel(x, y, fillColor);
                queue.add(new Point(x + 1, y));
                queue.add(new Point(x - 1, y));
                queue.add(new Point(x, y + 1));
                queue.add(new Point(x, y - 1));
            }
            return bitmap;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Cài đặt nút Menu góc phải
    private void setupMenuButton() {
        if (btnMenu == null) return; // Kiểm tra null
        btnMenu.setOnClickListener(v -> {
            androidx.appcompat.widget.PopupMenu popup = new PopupMenu(this, v);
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

    private void setupBottomNav() {
        navHome.setOnClickListener(v -> {
            Intent i = new Intent(this, UserHomeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        navTasks.setOnClickListener(v -> finish());
        navHistory.setOnClickListener(v -> startActivity(new Intent(this, TaskHistoryActivity.class)));
        navRank.setOnClickListener(v -> startActivity(new Intent(this, RankingActivity.class)));
    }
}