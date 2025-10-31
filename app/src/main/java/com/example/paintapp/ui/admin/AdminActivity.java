package com.example.paintapp.ui.admin;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback; // Import correct callback
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager; // Import FragmentManager

import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.ui.admin.fragment.AdminUserFragment;
import com.example.paintapp.data.model.User;
import com.example.paintapp.data.repository.UserRepository;
import com.example.paintapp.ui.admin.fragment.AdminHomeFragment;
import com.example.paintapp.ui.admin.fragment.AdminReportFragment;
import com.example.paintapp.ui.admin.fragment.AdminShapeFragment;
import com.example.paintapp.ui.admin.fragment.AdminTaskFragment;
import com.example.paintapp.ui.auth.MainActivity;
import com.example.paintapp.utils.SessionManager;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.navigation.NavigationView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class AdminActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private com.google.android.material.imageview.ShapeableImageView imgAvatar;
    private User currentUser;
    private UserRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        repo = new UserRepository(this);

        setupToolbar();
        setupNavigationHeader();
        setupNavigationMenu();

        if (savedInstanceState == null) {
            // Default fragment
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.admin_fragment_container, new AdminHomeFragment())
                    .commit();
            navigationView.setCheckedItem(R.id.nav_home);
        }

        // --- Handle Back Press using OnBackPressedDispatcher ---
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true /* enabled */) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    // Check if there are fragments in the back stack
                    FragmentManager fm = getSupportFragmentManager();
                    if (fm.getBackStackEntryCount() > 0) {
                        fm.popBackStack(); // Go back to the previous fragment
                    } else {
                        // If no fragments in back stack, allow default behavior (close activity)
                        setEnabled(false); // Disable this callback temporarily
                        AdminActivity.super.onBackPressed(); // Call original back pressed
                        // Or use: getOnBackPressedDispatcher().onBackPressed();
                        setEnabled(true); // Re-enable callback if activity is not finished
                    }
                }
            }
        });
        // --- End Back Press Handling ---
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.adminToolbar);
        setSupportActionBar(toolbar);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
    }

    private void setupNavigationHeader() {
        // ✅ Lấy header từ NavigationView
        View headerView = navigationView.getHeaderView(0);

        // ✅ Khớp ID theo XML mới bạn gửi
        TextView tvEmail = headerView.findViewById(R.id.tvAdminEmail);
        ImageButton btnUpload = headerView.findViewById(R.id.btnUploadAvatar);

        // ✅ Lưu reference lại nếu bạn cần dùng ở class-level
        ShapeableImageView ivAvatarEdit = headerView.findViewById(R.id.ivAvatarEdit);
        imgAvatar = ivAvatarEdit;


        // ✅ Lấy email admin từ SessionManager
        SessionManager sessionManager = new SessionManager(this);
        String adminEmail = sessionManager.getUserEmail();
        tvEmail.setText(adminEmail != null ? adminEmail : "admin@example.com");

        // ✅ Load avatar trong background
        AppDatabase.databaseWriteExecutor.execute(() -> {
            currentUser = repo.getUserByEmail(adminEmail);
            runOnUiThread(() -> {
                try {
                    if (currentUser != null && currentUser.avatarUri != null && !currentUser.avatarUri.isEmpty()) {
                        File avatarFile = new File(currentUser.avatarUri);
                        if (avatarFile.exists()) {
                            ivAvatarEdit.setImageURI(Uri.fromFile(avatarFile));
                        } else {
                            ivAvatarEdit.setImageResource(R.drawable.ic_image_placeholder);
                        }
                    } else {
                        ivAvatarEdit.setImageResource(R.drawable.ic_image_placeholder);
                    }
                } catch (Exception e) {
                    Log.e("AdminActivity", "Error loading avatar URI: " + (currentUser != null ? currentUser.avatarUri : "null"), e);
                    ivAvatarEdit.setImageResource(R.drawable.ic_image_placeholder);
                }
            });
        });

        // ✅ Khởi tạo Image Picker
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri selectedImageUri = result.getData().getData();
                        if (selectedImageUri != null) {
                            copyImageAndUpdateAvatar(selectedImageUri);
                        }
                    }
                }
        );

        // ✅ Xử lý upload click
        btnUpload.setOnClickListener(v -> checkPermissionsAndOpenPicker());
    }

    private void setupNavigationMenu() {
        navigationView.setNavigationItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId(); // Get the ID once

            // Use if-else if structure for clarity
            if (itemId == R.id.nav_home) {
                selectedFragment = new AdminHomeFragment();
            } else if (itemId == R.id.nav_users) {
                selectedFragment = new AdminUserFragment();
            } else if (itemId == R.id.nav_shapes) {
                selectedFragment = new AdminShapeFragment();
            } else if (itemId == R.id.nav_tasks) {
                selectedFragment = new AdminTaskFragment();
            } else if (itemId == R.id.nav_reports) {
                selectedFragment = new AdminReportFragment();
            } else if (itemId == R.id.nav_logout) {
                logout(); // Handle logout directly
                return true; // Indicate item selection is handled
            }

            if (selectedFragment != null) {
                // Replace fragment in the container
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.admin_fragment_container, selectedFragment)
                        // Optional: Add to back stack if you want navigation between fragments
                        // .addToBackStack(null)
                        .commit();
            }

            drawerLayout.closeDrawer(GravityCompat.START); // Close drawer after selection
            return true; // Indicate item selection is handled
        });
    }

    private void checkPermissionsAndOpenPicker() {
        String permission;
        // Check for appropriate permission based on Android version
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        // Check if permission is granted
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            openImagePicker(); // Permission granted, open picker
        } else {
            // Permission not granted, request it
            requestPermissions(new String[]{permission}, 1001); // Use a request code
        }
    }

    private void openImagePicker() {
        // Use ACTION_OPEN_DOCUMENT or ACTION_GET_CONTENT for better compatibility
        Intent pickIntent = new Intent(Intent.ACTION_GET_CONTENT);
        pickIntent.setType("image/*"); // Limit to image types
        imagePickerLauncher.launch(pickIntent);
    }

    private void copyImageAndUpdateAvatar(Uri sourceUri) {
        if (currentUser == null) {
            runOnUiThread(() -> Toast.makeText(this, "Lỗi: Thông tin người dùng chưa tải.", Toast.LENGTH_SHORT).show());
            return;
        }
        // Run file operations on a background thread
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // Create a unique filename in internal storage
            File internalFile = new File(getFilesDir(), "avatar_" + currentUser.userId + "_" + System.currentTimeMillis() + ".jpg");
            try (InputStream inputStream = getContentResolver().openInputStream(sourceUri);
                 FileOutputStream outputStream = new FileOutputStream(internalFile)) {

                if (inputStream == null) {
                    throw new Exception("Không thể mở ảnh nguồn.");
                }

                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
                outputStream.flush(); // Ensure data is written

                // Update database with the new file path
                String newAvatarPath = internalFile.getAbsolutePath();
                repo.updateAvatar(currentUser.userId, newAvatarPath);
                currentUser.avatarUri = newAvatarPath; // Update current user object in memory

                // Update ImageView on the Main thread
                runOnUiThread(() -> {
                    imgAvatar.setImageURI(Uri.fromFile(internalFile)); // Load from internal file
                    Toast.makeText(this, "Cập nhật ảnh đại diện thành công!", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                Log.e("AdminActivity", "Lỗi khi sao chép hoặc cập nhật avatar", e);
                // Inform user on the Main thread
                runOnUiThread(() -> Toast.makeText(this, "Lỗi khi cập nhật ảnh đại diện.", Toast.LENGTH_SHORT).show());
                // Clean up incomplete file if necessary
                if(internalFile.exists()) {
                    internalFile.delete();
                }
            }
        });
    }

    private void logout() {
        new SessionManager(this).clear(); // Clear session data
        Intent intent = new Intent(this, MainActivity.class); // Go back to login/main screen
        // Clear activity stack
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish(); // Close AdminActivity
    }

    // Handle permission request result
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) { // Check our request code
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openImagePicker(); // Permission granted, open picker
            } else {
                // Permission denied
                Toast.makeText(this, "Bạn cần cấp quyền truy cập bộ nhớ để chọn ảnh!", Toast.LENGTH_LONG).show();
            }
        }
    }

    // --- REMOVED Deprecated onBackPressed() ---
    /*
    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
    */
}