package com.example.paintapp.ui.user.task;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Point;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;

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
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.TimeUnit;

public class TaskDetailDoneActivity extends AppCompatActivity {

    // --- Khai báo View khớp với layout của bạn ---
    private TextView tvTaskName, tvTaskStatus, tvScore, tvRank, tvBestTime, tvTaskDescription, tvAdminTime, tvTaskColor, tvPlayCount;
    private ImageView imgTask;
    private Button btnPlayAgain;
    private ImageButton btnBack, btnMenu;
    private LinearLayout navHome, navTasks, navHistory, navRank;

    // --- Khai báo các biến logic ---
    private AppDatabase db;
    private TaskAdminRepository taskAdminRepo;
    private ShapeRepository shapeRepo;
    private SessionManager sessionManager;
    private int taskAdminId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_taskdetaildone);

        taskAdminId = getIntent().getIntExtra("TASK_ADMIN_ID", -1);
        if (taskAdminId == -1) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID nhiệm vụ", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        initDependencies();

        loadTaskDetails();
        setupBottomNav();
        setupMenuButton();
    }

    private void initViews() {
        tvTaskName = findViewById(R.id.tvTaskName);
        tvTaskStatus = findViewById(R.id.tvTaskStatus);
        tvScore = findViewById(R.id.tvScore);
        tvRank = findViewById(R.id.tvRank);
        tvBestTime = findViewById(R.id.tvBestTime);
        tvTaskDescription = findViewById(R.id.tvTaskDescription);
        tvAdminTime = findViewById(R.id.tvTaskTime);
        tvTaskColor = findViewById(R.id.tvTaskColor);
        tvPlayCount = findViewById(R.id.tvPlayCount);
        imgTask = findViewById(R.id.imgTask);
        btnPlayAgain = findViewById(R.id.btnStartColoring);
        btnBack = findViewById(R.id.btnBack);
        btnMenu = findViewById(R.id.btnMenu);

        LinearLayout bottomNav = findViewById(R.id.bottomNav);
        navHome = bottomNav.findViewById(R.id.navHome);
        navTasks = bottomNav.findViewById(R.id.navTasks);
        navHistory = bottomNav.findViewById(R.id.navHistory);
        navRank = bottomNav.findViewById(R.id.navRank);

        btnBack.setOnClickListener(v -> finish());
    }

    private void initDependencies() {
        db = AppDatabase.getInstance(this);
        taskAdminRepo = new TaskAdminRepository(this);
        shapeRepo = new ShapeRepository(this);
        sessionManager = new SessionManager(this);
    }

    private void loadTaskDetails() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String userEmail = sessionManager.getUserEmail();

            TaskAdmin currentTask = taskAdminRepo.getTaskById(taskAdminId);
            if (currentTask == null) return;

            Shape shape = shapeRepo.getShapeById(currentTask.shapeId);

            Integer bestScore = db.taskDetailDoneDao().getBestScore(userEmail, taskAdminId);
            int playCount = db.taskDetailDoneDao().getTimesPlayed(userEmail, taskAdminId);

            // Lấy danh sách email đã xếp hạng để tính rank
            List<String> rankingEmails = db.taskDetailDoneDao().getRanking(taskAdminId);
            int userRank = rankingEmails.indexOf(userEmail) + 1; // +1 vì index bắt đầu từ 0

            // TÌM THỜI GIAN CỦA LẦN CHƠI CÓ ĐIỂM CAO NHẤT
            String bestTimeAssociatedWithBestScore = "N/A";
            if (bestScore != null) {
                // Sử dụng hàm mới đã thêm vào DAO
                TaskDetailDone bestAttempt = db.taskDetailDoneDao().getAttemptWithScore(userEmail, taskAdminId, bestScore);
                if (bestAttempt != null) {
                    try {
                        // Giả sử model `timeUsed` đang lưu mili-giây dạng String
                        long timeInMillis = Long.parseLong(bestAttempt.timeUsed);
                        long minutes = TimeUnit.MILLISECONDS.toMinutes(timeInMillis);
                        long seconds = TimeUnit.MILLISECONDS.toSeconds(timeInMillis) % 60;
                        bestTimeAssociatedWithBestScore = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
                    } catch (NumberFormatException e) {
                        // Nếu model `timeUsed` lưu dạng "mm:ss" thì dùng trực tiếp
                        bestTimeAssociatedWithBestScore = bestAttempt.timeUsed;
                    }
                }
            }

            String finalBestTimeStr = bestTimeAssociatedWithBestScore;
            runOnUiThread(() -> {
                // Hiển thị thông tin
                tvTaskName.setText(currentTask.name);
                tvTaskStatus.setText("Đã hoàn thành");
                tvTaskStatus.setTextColor(ContextCompat.getColor(this, R.color.purple_700));

                // Hiển thị thông tin admin cài đặt
                if (shape != null) tvTaskDescription.setText(shape.description);
                String timerInfo = currentTask.timerType + " - " + currentTask.timerDuration + " giây";
                tvAdminTime.setText(timerInfo);
                tvTaskColor.setText(currentTask.colorPalette.replace(",", ", "));

                // Hiển thị thành tích user
                tvScore.setText(String.valueOf(bestScore != null ? bestScore : 0));
                tvBestTime.setText(finalBestTimeStr);
                tvPlayCount.setText(playCount + "/3");
                tvRank.setText(userRank > 0 ? "#" + userRank : "N/A"); // Hiển thị Rank

                // Luôn hiển thị ảnh có màu (tô trong viền)
                if (shape != null && currentTask.colorPalette != null && !currentTask.colorPalette.isEmpty()) {
                    String firstColor = currentTask.colorPalette.split(",")[0].trim();
                    try {
                        int color = Color.parseColor(firstColor);
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            Bitmap filled = createFloodFillPreview(shape.imagePath, color);
                            runOnUiThread(() -> {
                                if (filled != null) imgTask.setImageBitmap(filled);
                                else Glide.with(this).load(new File(shape.imagePath)).into(imgTask);
                            });
                        });
                    } catch (Exception e) {
                        Glide.with(this).load(new File(shape.imagePath)).into(imgTask);
                    }
                } else if (shape != null) {
                    Glide.with(this).load(new File(shape.imagePath)).into(imgTask);
                }

                // Logic cho nút "Chơi lại"
                if (playCount >= 3) {
                    btnPlayAgain.setEnabled(false);
                    btnPlayAgain.setAlpha(0.5f);
                    btnPlayAgain.setText("Đã hết lượt chơi");
                } else {
                    btnPlayAgain.setEnabled(true);
                    btnPlayAgain.setAlpha(1.0f);
                    btnPlayAgain.setText("Chơi lại (" + (3 - playCount) + " lượt còn lại)");
                    btnPlayAgain.setOnClickListener(v -> {
                        Intent intent = new Intent(this, ColoringActivity.class);
                        intent.putExtra("TASK_ADMIN_ID", taskAdminId);
                        startActivity(intent);
                    });
                }
            });
        });
    }

    // Thuật toán tô màu của bạn (giữ nguyên)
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
            if (Color.red(targetColor) < 200 || Color.green(targetColor) < 200 || Color.blue(targetColor) < 200) {
                return bitmap;
            }
            Queue<Point> queue = new LinkedList<>();
            boolean[][] visited = new boolean[width][height];
            queue.add(new Point(startX, startY));
            while (!queue.isEmpty()) {
                Point p = queue.poll();
                int x = p.x, y = p.y;
                if (x < 0 || x >= width || y < 0 || y >= height || visited[x][y]) continue;
                int currentColor = bitmap.getPixel(x, y);
                if (Color.red(currentColor) < 40 && Color.green(currentColor) < 40 && Color.blue(currentColor) < 40) {
                    continue;
                }
                visited[x][y] = true;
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

    // --- CÁC HÀM XỬ LÝ MENU VÀ BOTTOM NAV ---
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

    private void setupBottomNav() {
        navHome.setOnClickListener(v -> {
            Intent i = new Intent(this, UserHomeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        navTasks.setOnClickListener(v -> {
            Intent i = new Intent(this, TaskListActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        navHistory.setOnClickListener(v -> startActivity(new Intent(this, TaskHistoryActivity.class)));
        navRank.setOnClickListener(v -> startActivity(new Intent(this, RankingActivity.class)));
    }
}