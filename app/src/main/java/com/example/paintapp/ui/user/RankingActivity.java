package com.example.paintapp.ui.user;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

// Bạn có thể bỏ import AlertDialog nếu không dùng ở nơi khác
// import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.adapter.RankingAdapter; // Đảm bảo adapter này tồn tại
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.model.TaskDetailDone;
import com.example.paintapp.data.model.UserRank; // Đảm bảo model này tồn tại
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.ui.user.task.TaskHistoryActivity;
import com.example.paintapp.ui.user.task.TaskListActivity;
import com.example.paintapp.utils.SessionManager;

import java.util.ArrayList;
import java.util.HashMap; // Import HashMap
import java.util.List;
import java.util.Locale;
import java.util.Map; // Import Map
import java.util.concurrent.TimeUnit;

public class RankingActivity extends AppCompatActivity {

    // --- Views ---
    private Spinner spinnerTasks;
    private RecyclerView rvRanking;
    private RadioGroup rgRankFilter;
    private RadioButton rbTop3Filter, rbTop10Filter, rbTop100Filter;
    private RankingAdapter adapter;
    private TextView tvCurrentUserRankInfo;
    private ImageButton btnMenu;
    private LinearLayout navHome, navTasks, navHistory, navRank;
    // Top 3 Views
    private LinearLayout top3Layout, rank1Layout, rank2Layout, rank3Layout;
    private TextView tvRank1Email, tvRank1Score, tvRank2Email, tvRank2Score, tvRank3Email, tvRank3Score;
    // Congrats Effect Views
    private ImageView ivConfetti;
    private FrameLayout congratsOverlay;
    private ImageView ivCongratsMedal;
    private TextView tvCongratsMessage;
    private Button btnCloseCongrats;

    // --- Data & State ---
    private AppDatabase db;
    private SessionManager sessionManager;
    private List<TaskAdmin> availableTasks = new ArrayList<>();
    private int currentSelectedTaskId = -1;
    private int currentLimit = 3; // Mặc định filter là Top 3
    // Dùng Map để lưu trạng thái đã hiện chúc mừng cho từng Task ID
    private Map<Integer, Boolean> congratsShownMap = new HashMap<>();
    private static final String TAG = "RankingActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ranking); // Đảm bảo layout này đúng

        initViews();
        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        setupRecyclerView();
        loadTasksForSpinner();
        setupSpinnerListener();
        setupFilterListener();
        setupBottomNav();
        setupMenuButton();

        clearRankingData(); // Xóa dữ liệu ban đầu
    }

    private void initViews() {
        // --- Standard Views ---
        spinnerTasks = findViewById(R.id.spinnerTasks);
        rvRanking = findViewById(R.id.rvRanking);
        rgRankFilter = findViewById(R.id.rgRankFilter);
        rbTop3Filter = findViewById(R.id.rbTop3Filter);
        rbTop10Filter = findViewById(R.id.rbTop10Filter);
        rbTop100Filter = findViewById(R.id.rbTop100Filter);
        tvCurrentUserRankInfo = findViewById(R.id.tvCurrentUserRankInfo);
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnMenu = findViewById(R.id.btnMenu);
        btnBack.setOnClickListener(v -> finish());

        // --- Top 3 Views ---
        top3Layout = findViewById(R.id.top3Layout);
        rank1Layout = findViewById(R.id.rank1Layout);
        rank2Layout = findViewById(R.id.rank2Layout);
        rank3Layout = findViewById(R.id.rank3Layout);
        tvRank1Email = findViewById(R.id.tvRank1Email);
        tvRank1Score = findViewById(R.id.tvRank1Score);
        tvRank2Email = findViewById(R.id.tvRank2Email);
        tvRank2Score = findViewById(R.id.tvRank2Score);
        tvRank3Email = findViewById(R.id.tvRank3Email);
        tvRank3Score = findViewById(R.id.tvRank3Score);

        // --- Congrats Effect Views ---
        ivConfetti = findViewById(R.id.ivConfetti);
        congratsOverlay = findViewById(R.id.congratsOverlay);
        ivCongratsMedal = findViewById(R.id.ivCongratsMedal);
        tvCongratsMessage = findViewById(R.id.tvCongratsMessage);
        btnCloseCongrats = findViewById(R.id.btnCloseCongrats);

        // --- Bottom Nav ---
        View bottomNavView = findViewById(R.id.bottomNav);
        if (bottomNavView != null) {
            navHome = bottomNavView.findViewById(R.id.navHome);
            navTasks = bottomNavView.findViewById(R.id.navTasks);
            navHistory = bottomNavView.findViewById(R.id.navHistory);
            navRank = bottomNavView.findViewById(R.id.navRank);
        } else {
            Log.e(TAG, "Bottom navigation include layout không tìm thấy!");
        }

        // --- Initial State ---
        if (ivConfetti != null) ivConfetti.setVisibility(View.GONE);
        if (congratsOverlay != null) congratsOverlay.setVisibility(View.GONE);
    }

    private void setupRecyclerView() {
        rvRanking.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RankingAdapter(new ArrayList<>());
        rvRanking.setAdapter(adapter);
    }

    private void loadTasksForSpinner() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            availableTasks = db.taskAdminDao().getAllTasks(); // Lấy tasks từ DB
            List<String> taskNames = new ArrayList<>();
            taskNames.add("Bộ lọc nhiệm vụ"); // Mục giữ chỗ
            for (TaskAdmin task : availableTasks) {
                taskNames.add(task.name);
            }
            runOnUiThread(() -> {
                ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_item, taskNames);
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerTasks.setAdapter(spinnerAdapter);
                spinnerTasks.setSelection(0); // Chọn mục giữ chỗ ban đầu
            });
        });
    }

    private void setupSpinnerListener() {
        spinnerTasks.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Trạng thái chúc mừng sẽ được quản lý bởi Map cho từng task

                if (position == 0) { // Chọn placeholder
                    currentSelectedTaskId = -1;
                    clearRankingData();
                    // Đặt lại filter về Top 3 mặc định
                    if (rgRankFilter != null) rgRankFilter.clearCheck(); // Xóa lựa chọn hiện tại
                    currentLimit = 3;
                    if (rbTop3Filter != null) rbTop3Filter.setChecked(true); // Check lại Top 3
                } else { // Chọn task cụ thể
                    int taskIndex = position - 1; // Điều chỉnh index vì có placeholder
                    if (!availableTasks.isEmpty() && taskIndex < availableTasks.size()) {
                        currentSelectedTaskId = availableTasks.get(taskIndex).id;
                        Log.d(TAG,"Task ID " + currentSelectedTaskId + " selected.");
                        // Load data dùng limit hiện tại (mặc định là 3)
                        loadRankingForTask(currentSelectedTaskId, currentLimit);
                    } else {
                        Log.e(TAG, "Task list rỗng hoặc index không hợp lệ.");
                        currentSelectedTaskId = -1;
                        clearRankingData();
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                currentSelectedTaskId = -1;
                clearRankingData();
                if (rgRankFilter != null) rgRankFilter.clearCheck();
                currentLimit = 3;
                if (rbTop3Filter != null) rbTop3Filter.setChecked(true);
            }
        });
    }

    private void setupFilterListener() {
        // Đặt limit ban đầu dựa trên nút được check mặc định trong XML (Top 3)
        currentLimit = 3;
        if (rbTop3Filter != null) rbTop3Filter.setChecked(true);

        if (rgRankFilter != null) {
            rgRankFilter.setOnCheckedChangeListener((group, checkedId) -> {
                int newLimit = 3; // Mặc định Top 3 nếu không khớp ID nào
                if (checkedId == R.id.rbTop3Filter) {
                    newLimit = 3;
                } else if (checkedId == R.id.rbTop10Filter) {
                    newLimit = 10;
                } else if (checkedId == R.id.rbTop100Filter) {
                    newLimit = 100;
                }
                // Bỏ nút "Tất cả"

                // Chỉ cập nhật và tải lại nếu limit thực sự thay đổi
                if (newLimit != currentLimit) {
                    currentLimit = newLimit;
                    Log.d(TAG, "Filter đã thay đổi. Limit mới: " + currentLimit);
                    // Chỉ tải lại nếu có task đang được chọn
                    if (currentSelectedTaskId != -1) {
                        loadRankingForTask(currentSelectedTaskId, currentLimit);
                    }
                }
            });
        }
    }

    // Xóa hiển thị ranking (Top 3 và RecyclerView)
    private void clearRankingData() {
        Log.d(TAG, "Đang xóa hiển thị dữ liệu ranking.");
        hideTop3();
        if (adapter != null) {
            adapter.updateList(new ArrayList<>());
        }
        tvCurrentUserRankInfo.setText("Hạng của bạn: N/A");
        // Không reset congratsShownMap ở đây
        hideCongratsPopupInstantly(); // Ẩn popup ngay lập tức nếu đang hiện
    }

    // Ẩn các layout Top 3 và layout cha
    private void hideTop3() {
        if (rank1Layout != null) rank1Layout.setVisibility(View.INVISIBLE);
        if (rank2Layout != null) rank2Layout.setVisibility(View.INVISIBLE);
        if (rank3Layout != null) rank3Layout.setVisibility(View.INVISIBLE);
        if (top3Layout != null) top3Layout.setVisibility(View.GONE);
    }

    // Tải và hiển thị dữ liệu ranking theo taskId và limit
    private void loadRankingForTask(int taskId, int limit) {
        Log.d(TAG, "Đang tải ranking cho Task ID: " + taskId + ", Limit: " + limit);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // 1. Lấy TẤT CẢ email đã xếp hạng cho task này
            List<String> allRankedEmails = db.taskDetailDoneDao().getRanking(taskId);
            Log.d(TAG, "Tổng số user đã xếp hạng: " + allRankedEmails.size());

            // 2. Tìm hạng của user hiện tại trong danh sách ĐẦY ĐỦ
            int currentUserPosition = -1;
            String currentUserEmail = sessionManager.getUserEmail();
            for (int i = 0; i < allRankedEmails.size(); i++) {
                if (allRankedEmails.get(i).equals(currentUserEmail)) {
                    currentUserPosition = i + 1;
                    break;
                }
            }
            Log.d(TAG, "Hạng của user hiện tại (tổng thể): " + currentUserPosition);

            // 3. Áp dụng giới hạn (limit) để lấy danh sách hiển thị
            List<String> limitedRankedEmails = allRankedEmails;
            if (limit > 0 && allRankedEmails.size() > limit) {
                limitedRankedEmails = allRankedEmails.subList(0, limit);
            }
            Log.d(TAG, "Đang hiển thị top " + limitedRankedEmails.size() + " user.");

            // 4. Chuẩn bị dữ liệu cho UI (Top 3 và danh sách RecyclerView)
            List<UserRank> top3Ranks = new ArrayList<>();
            List<UserRank> otherRanksForRecycler = new ArrayList<>();

            for (int i = 0; i < limitedRankedEmails.size(); i++) {
                String email = limitedRankedEmails.get(i);
                Integer bestScore = db.taskDetailDoneDao().getBestScore(email, taskId);
                String timeStr = "N/A";
                if (bestScore != null) {
                    TaskDetailDone bestAttempt = db.taskDetailDoneDao().getAttemptWithScore(email, taskId, bestScore);
                    if (bestAttempt != null && bestAttempt.timeUsed != null) {
                        try {
                            long timeInMillis = Long.parseLong(bestAttempt.timeUsed);
                            long minutes = TimeUnit.MILLISECONDS.toMinutes(timeInMillis);
                            long seconds = TimeUnit.MILLISECONDS.toSeconds(timeInMillis) % 60;
                            timeStr = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
                        } catch (NumberFormatException e) {
                            timeStr = bestAttempt.timeUsed; // Giữ nguyên nếu không parse được
                            Log.w(TAG, "Không thể parse timeUsed thành long cho email " + email + ": " + bestAttempt.timeUsed);
                        }
                    } else {
                        Log.w(TAG, "Best attempt hoặc timeUsed là null cho email: " + email);
                    }

                    // Rank number là vị trí trong danh sách ĐẦY ĐỦ (i + 1)
                    UserRank rankData = new UserRank(i + 1, email, bestScore, timeStr);

                    // Luôn đưa hạng 1, 2, 3 vào top3Ranks (nếu có trong danh sách giới hạn)
                    if (i < 3) {
                        top3Ranks.add(rankData);
                    }
                    // Đưa hạng 4 trở đi vào danh sách RecyclerView
                    if (i >= 3) {
                        otherRanksForRecycler.add(rankData);
                    }
                } else {
                    Log.w(TAG, "Best score là null cho email: " + email);
                }
            }

            // 5. Cập nhật UI trên luồng chính
            int finalCurrentUserPosition = currentUserPosition;
            runOnUiThread(() -> {
                // Luôn hiển thị/cập nhật khu vực Top 3 nếu có dữ liệu
                updateTop3Views(top3Ranks);

                // Cập nhật danh sách RecyclerView (chứa hạng 4+ tới giới hạn)
                adapter.updateList(otherRanksForRecycler);

                // Cập nhật text hạng của user hiện tại
                if (finalCurrentUserPosition != -1) {
                    tvCurrentUserRankInfo.setText("Hạng của bạn: #" + finalCurrentUserPosition);
                } else {
                    tvCurrentUserRankInfo.setText("Hạng của bạn: Chưa xếp hạng");
                }

                // Kiểm tra và hiển thị chúc mừng dùng Map
                // Lấy trạng thái đã hiển thị cho task hiện tại, mặc định là false
                boolean alreadyShown = congratsShownMap.getOrDefault(taskId, false);
                Log.d(TAG, "Kiểm tra chúc mừng cho Task ID: " + taskId + ". Hạng: " + finalCurrentUserPosition + ". Đã hiện: " + alreadyShown);
                if (finalCurrentUserPosition > 0 && finalCurrentUserPosition <= 3 && !alreadyShown) {
                    Log.d(TAG, "Hiển thị popup chúc mừng!");
                    showCongratsPopup(finalCurrentUserPosition);
                    congratsShownMap.put(taskId, true); // Đánh dấu ĐÃ HIỆN cho task này
                } else {
                    // Nếu không đủ điều kiện hoặc đã hiện rồi, đảm bảo popup tắt ngay
                    Log.d(TAG, "Không hiển thị popup chúc mừng.");
                    hideCongratsPopupInstantly();
                }

            });
        });
    }

    // Hiển thị/Cập nhật khu vực Top 3
    private void updateTop3Views(List<UserRank> top3Ranks) {
        // Ẩn các layout con trước
        if (rank1Layout != null) rank1Layout.setVisibility(View.INVISIBLE);
        if (rank2Layout != null) rank2Layout.setVisibility(View.INVISIBLE);
        if (rank3Layout != null) rank3Layout.setVisibility(View.INVISIBLE);

        // Hiển thị layout cha nếu có dữ liệu
        if (top3Layout != null) {
            if (!top3Ranks.isEmpty()) {
                top3Layout.setVisibility(View.VISIBLE);
            } else {
                top3Layout.setVisibility(View.GONE);
                return; // Không cần làm gì thêm nếu không có top 3
            }
        } else {
            Log.e(TAG, "top3Layout là null!");
            return;
        }

        // Điền dữ liệu và hiển thị layout con tương ứng
        for (UserRank rankData : top3Ranks) {
            if (rankData.rank == 1 && rank1Layout != null) {
                if (tvRank1Email != null) tvRank1Email.setText(rankData.email);
                if (tvRank1Score != null) tvRank1Score.setText(String.valueOf(rankData.score));
                rank1Layout.setVisibility(View.VISIBLE);
            } else if (rankData.rank == 2 && rank2Layout != null) {
                if (tvRank2Email != null) tvRank2Email.setText(rankData.email);
                if (tvRank2Score != null) tvRank2Score.setText(String.valueOf(rankData.score));
                rank2Layout.setVisibility(View.VISIBLE);
            } else if (rankData.rank == 3 && rank3Layout != null) {
                if (tvRank3Email != null) tvRank3Email.setText(rankData.email);
                if (tvRank3Score != null) tvRank3Score.setText(String.valueOf(rankData.score));
                rank3Layout.setVisibility(View.VISIBLE);
            }
        }
    }

    // Hiển thị popup chúc mừng
    private void showCongratsPopup(int rank) {
        if (congratsOverlay == null || ivCongratsMedal == null || tvCongratsMessage == null || btnCloseCongrats == null) {
            Log.e(TAG, "View của popup chúc mừng chưa được khởi tạo!");
            return;
        }

        // Hủy animation cũ và reset trạng thái trước khi hiển thị
        congratsOverlay.animate().cancel();
        congratsOverlay.setAlpha(0f);
        congratsOverlay.setVisibility(View.GONE);

        String msg;
        int medalResId;

        if (rank == 1) {
            msg = "🏆 Bạn đứng HẠNG NHẤT!\nXuất sắc lắm!";
            medalResId = R.drawable.ic_gold_medal;
        } else if (rank == 2) {
            msg = "🥈 Bạn đứng HẠNG HAI!\nTuyệt vời!";
            medalResId = R.drawable.ic_silver_medal;
        } else { // Rank 3
            msg = "🥉 Bạn đứng HẠNG BA!\nCố gắng thêm nhé!";
            medalResId = R.drawable.ic_bronze_medal;
        }

        ivCongratsMedal.setImageResource(medalResId);
        tvCongratsMessage.setText(msg);

        // Hiển thị overlay với animation fade-in
        congratsOverlay.setVisibility(View.VISIBLE);
        congratsOverlay.animate().alpha(1f).setDuration(300).setListener(null).start(); // Xóa listener cũ nếu có

        // Gán listener để đóng popup
        btnCloseCongrats.setOnClickListener(v -> hideCongratsPopup());
        congratsOverlay.setOnClickListener(v -> hideCongratsPopup()); // Đóng khi nhấn nền overlay
        // ID của LinearLayout bên trong FrameLayout (đảm bảo ID này đúng trong XML)
        View popupContent = congratsOverlay.findViewById(R.id.congratsPopupContent);
        if (popupContent != null) {
            popupContent.setOnClickListener(null); // Ngăn click xuyên qua content của popup
        } else {
            Log.w(TAG, "Không tìm thấy congratsPopupContent để ngăn click-through.");
        }

        // Bạn có thể gọi showConfettiAnimation() ở đây nếu muốn
        // showConfettiAnimation();
    }

    // Ẩn popup chúc mừng với animation fade-out
    private void hideCongratsPopup() {
        if (congratsOverlay != null && congratsOverlay.getVisibility() == View.VISIBLE) {
            Log.d(TAG, "Đang ẩn popup chúc mừng...");
            congratsOverlay.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            // Kiểm tra lại trước khi đặt GONE
                            if (congratsOverlay != null) {
                                congratsOverlay.setVisibility(View.GONE);
                                congratsOverlay.setAlpha(0f); // Đảm bảo alpha là 0
                                Log.d(TAG, "Popup chúc mừng đã ẩn.");
                            }
                        }
                        @Override
                        public void onAnimationCancel(Animator animation) {
                            // Nếu animation bị hủy, cũng ẩn luôn
                            if (congratsOverlay != null) {
                                congratsOverlay.setVisibility(View.GONE);
                                congratsOverlay.setAlpha(0f);
                                Log.d(TAG, "Animation ẩn popup bị hủy, đã ẩn popup.");
                            }
                        }
                    })
                    .start();
        }
    }

    // Ẩn popup chúc mừng ngay lập tức
    private void hideCongratsPopupInstantly() {
        if (congratsOverlay != null) {
            Log.d(TAG, "Đang ẩn popup chúc mừng ngay lập tức.");
            congratsOverlay.animate().cancel(); // Hủy animation đang chạy (nếu có)
            congratsOverlay.setVisibility(View.GONE);
            congratsOverlay.setAlpha(0f);
        }
    }

    // Hiệu ứng nền Confetti (Tùy chọn)
    private void showConfettiAnimation() {
        if (ivConfetti == null) return;
        ivConfetti.setVisibility(View.VISIBLE);
        ivConfetti.setAlpha(0f);
        ivConfetti.animate()
                .alpha(1f) // Fade in
                .setDuration(600)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        // Fade out after a delay
                        if (ivConfetti == null) return; // Kiểm tra lại
                        ivConfetti.animate()
                                .alpha(0f)
                                .setStartDelay(2000) // Giữ trong 2 giây
                                .setDuration(800)
                                .withEndAction(() -> {
                                    if (ivConfetti != null) { // Kiểm tra lại
                                        ivConfetti.setVisibility(View.GONE);
                                    }
                                })
                                .start();
                    }
                })
                .start();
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

    // Cài đặt các nút Bottom Navigation
    private void setupBottomNav() {
        // Thêm kiểm tra null cho an toàn
        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                Intent intent = new Intent(this, UserHomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish(); // Đóng RankingActivity khi về Home
            });
        }
        if (navTasks != null) {
            navTasks.setOnClickListener(v -> {
                Intent intent = new Intent(this, TaskListActivity.class);
                // Có thể thêm category nếu TaskListActivity cần
                // intent.putExtra("CATEGORY", "Cơ bản");
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish(); // Đóng RankingActivity khi sang Tasks
            });
        }
        if (navHistory != null) {
            navHistory.setOnClickListener(v -> {
                startActivity(new Intent(this, TaskHistoryActivity.class));
                finish(); // Đóng RankingActivity khi sang History
            });
        }
        if (navRank != null) {
            navRank.setOnClickListener(v -> {}); // Đang ở màn hình Rank, không làm gì
        }
    }
}