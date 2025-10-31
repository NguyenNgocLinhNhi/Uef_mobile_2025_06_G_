package com.example.paintapp.ui.user;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log; // Import Log
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
// Remove import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.User;
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.ui.user.task.TaskHistoryActivity;
import com.example.paintapp.ui.user.task.TaskListActivity;
import com.example.paintapp.utils.SessionManager;
import com.google.android.material.imageview.ShapeableImageView; // ✅ Import ShapeableImageView

public class UserHomeActivity extends AppCompatActivity {

    private Button btnBasic, btnAdvanced;
    private ImageButton btnMenu;
    private ShapeableImageView imgAvatar; // ✅ Use ShapeableImageView
    private TextView tvUserName;
    private LinearLayout navHome, navTasks, navHistory, navRank;

    private AppDatabase db;
    private SessionManager sessionManager;
    private static final String TAG = "UserHomeActivity"; // For logging

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_userhome);

        initViews();
        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserData();
    }

    private void initViews() {
        btnBasic = findViewById(R.id.btnBasic);
        btnAdvanced = findViewById(R.id.btnAdvanced);
        btnMenu = findViewById(R.id.btnMenu);
        imgAvatar = findViewById(R.id.imgAvatar); // Cast to ShapeableImageView is automatic
        tvUserName = findViewById(R.id.tvUserName);

        View bottomNavView = findViewById(R.id.bottomNav);
        if (bottomNavView != null) {
            navHome = bottomNavView.findViewById(R.id.navHome);
            navTasks = bottomNavView.findViewById(R.id.navTasks);
            navHistory = bottomNavView.findViewById(R.id.navHistory);
            navRank = bottomNavView.findViewById(R.id.navRank);
        } else {
            navHome = findViewById(R.id.navHome);
            navTasks = findViewById(R.id.navTasks);
            navHistory = findViewById(R.id.navHistory);
            navRank = findViewById(R.id.navRank);
            Log.w(TAG, "BottomNav include layout not found, trying direct IDs.");
        }
    }

    private void loadUserData() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String userEmail = sessionManager.getUserEmail();
            if (userEmail != null) {
                User currentUser = db.userDao().getUserByEmail(userEmail);
                runOnUiThread(() -> {
                    if (currentUser != null) {
                        String displayName = (currentUser.fullName != null && !currentUser.fullName.isEmpty()) ? currentUser.fullName : currentUser.email;
                        tvUserName.setText("Xin chào " + displayName + "!");

                        if (currentUser.avatarUri != null && !currentUser.avatarUri.isEmpty()) {
                            Uri avatarUri = Uri.parse(currentUser.avatarUri);
                            Glide.with(this)
                                    .load(avatarUri)
                                    .placeholder(R.drawable.ic_person)
                                    .error(R.drawable.ic_person)
                                    // ❌ REMOVE circleCrop() - ShapeableImageView handles it
                                    .into(imgAvatar);
                        } else {
                            imgAvatar.setImageResource(R.drawable.ic_person);
                        }
                    } else {
                        tvUserName.setText("Xin chào!");
                        imgAvatar.setImageResource(R.drawable.ic_person);
                    }
                });
            } else {
                runOnUiThread(() -> {
                    tvUserName.setText("Xin chào!");
                    imgAvatar.setImageResource(R.drawable.ic_person);
                });
            }
        });
    }

    private void setupListeners() {
        btnBasic.setOnClickListener(v -> openTaskList("Cơ bản"));
        btnAdvanced.setOnClickListener(v -> openTaskList("Nâng cao"));

        btnMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v);
            popup.getMenuInflater().inflate(R.menu.user_home_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(this::onMenuItemClick);
            popup.show();
        });

        if (navHome != null && navTasks != null && navHistory != null && navRank != null) {
            setupBottomNav();
        } else {
            Log.e(TAG, "Bottom navigation views not found or missing!");
        }
    }

    private void openTaskList(String category) {
        Intent intent = new Intent(this, TaskListActivity.class);
        intent.putExtra("CATEGORY", category);
        startActivity(intent);
    }

    private void setupBottomNav() {
        navHome.setOnClickListener(v -> {});
        navTasks.setOnClickListener(v -> openTaskList("Cơ bản"));
        navHistory.setOnClickListener(v -> startActivity(new Intent(this, TaskHistoryActivity.class)));
        navRank.setOnClickListener(v -> startActivity(new Intent(this, RankingActivity.class)));
    }

    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_info) {
            Intent intent = new Intent(this, AccountActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.menu_logout) {
            sessionManager.clear();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return false;
    }
}