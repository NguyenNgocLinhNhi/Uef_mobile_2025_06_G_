package com.example.paintapp.ui.user;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.MimeTypeMap;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.ImageButton;
import android.widget.LinearLayout; // Import LinearLayout
import android.widget.RadioButton; // Import RadioButton
import android.widget.RadioGroup; // Import RadioGroup
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.User; // Đảm bảo User model dùng dobTimestamp
import com.example.paintapp.utils.SessionManager;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText; // Vẫn dùng cho tên/email

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

public class PersonalInfoActivity extends AppCompatActivity {

    private ShapeableImageView ivAvatarEdit;
    private ImageButton btnUploadAvatar, btnBackInfo;
    private TextInputEditText etFullName, etEmail;
    // --- Thay đổi Spinner thành RadioGroup ---
    private RadioGroup rgGender;
    private RadioButton rbMaleInfo, rbFemaleInfo;
    // ---
    private TextView tvDob;
    private LinearLayout dobLayout; // Layout để nhấn chọn ngày
    private Button btnSaveInfo, btnCancelInfo;

    private AppDatabase db;
    private SessionManager sessionManager;
    private User currentUser;
    private Uri selectedAvatarUri = null;
    private Calendar selectedDobCalendar = Calendar.getInstance(); // Lưu ngày sinh đã chọn
    private static final String TAG = "PersonalInfoActivity";

    // Trình khởi chạy Activity Result API để chọn ảnh
    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    selectedAvatarUri = result.getData().getData();
                    Glide.with(this).load(selectedAvatarUri).circleCrop().into(ivAvatarEdit);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Đảm bảo tên layout đúng là activity_personal_info.xml
        setContentView(R.layout.activity_user_info);

        initViews();
        db = AppDatabase.getInstance(this);
        sessionManager = new SessionManager(this);

        // Không cần setupGenderSpinner() nữa
        loadCurrentUserInfo(); // Tải dữ liệu khi Activity được tạo
        setupListeners();
    }

    private void initViews() {
        ivAvatarEdit = findViewById(R.id.ivAvatarEdit);
        btnUploadAvatar = findViewById(R.id.btnUploadAvatar);
        btnBackInfo = findViewById(R.id.btnBackInfo);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        // --- Ánh xạ RadioGroup và RadioButtons ---
        rgGender = findViewById(R.id.rgGender);
        rbMaleInfo = findViewById(R.id.rbMaleInfo);
        rbFemaleInfo = findViewById(R.id.rbFemaleInfo);
        // ---
        tvDob = findViewById(R.id.tvDob); // TextView ngày sinh
        dobLayout = findViewById(R.id.dobLayout); // LinearLayout chọn ngày
        btnSaveInfo = findViewById(R.id.btnSaveInfo);
        btnCancelInfo = findViewById(R.id.btnCancelInfo);
    }

    // --- Bỏ hàm setupGenderSpinner() ---

    // ✅ Hàm loadCurrentUserInfo cập nhật để dùng dobTimestamp
    private void loadCurrentUserInfo() {
        Log.d(TAG, "Bắt đầu tải thông tin người dùng...");
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String userEmail = sessionManager.getUserEmail();
            Log.d(TAG, "Đang tải cho email: " + userEmail);
            final User loadedUser = db.userDao().getUserByEmail(userEmail);

            // Chuẩn bị Calendar trên luồng nền
            final Calendar dobToSet = Calendar.getInstance();
            final boolean finalHasValidDob; // Biến final để kiểm tra ngày sinh

            if (loadedUser != null) {
                Log.d(TAG, "Đã tìm thấy user trong DB.");
                // ✅ Kiểm tra dobTimestamp thay vì yob
                if (loadedUser.dobTimestamp > 0) {
                    // Đặt calendar từ timestamp đã lưu
                    dobToSet.setTimeInMillis(loadedUser.dobTimestamp);
                    finalHasValidDob = true;
                    Log.d(TAG, "User có dobTimestamp hợp lệ: " + loadedUser.dobTimestamp);
                } else {
                    // Nếu không có, đặt mặc định 18 năm trước (chỉ dùng khi mở DatePicker)
                    dobToSet.add(Calendar.YEAR, -18);
                    finalHasValidDob = false;
                    Log.d(TAG, "User không có dobTimestamp hợp lệ (dobTimestamp=" + loadedUser.dobTimestamp + ").");
                }
            } else {
                Log.e(TAG, "Không tìm thấy user với email: " + userEmail);
                finalHasValidDob = false; // Không có user thì cũng không có ngày sinh
            }


            // --- Chuyển cập nhật UI vào runOnUiThread ---
            runOnUiThread(() -> {
                Log.d(TAG, "Bắt đầu cập nhật UI...");
                currentUser = loadedUser; // Gán user đã tải cho biến thành viên

                if (currentUser != null) {
                    Log.d(TAG, "currentUser không null. Cập nhật các trường UI.");
                    etFullName.setText(currentUser.fullName != null ? currentUser.fullName : "");
                    etEmail.setText(currentUser.email); // Email không cho sửa

                    // --- Cập nhật Giới tính RadioButtons ---
                    Log.d(TAG, "Cập nhật giới tính: " + currentUser.gender);
                    if ("Nam".equals(currentUser.gender)) {
                        rbMaleInfo.setChecked(true);
                        Log.d(TAG, "Đã check RadioButton Nam.");
                    } else if ("Nữ".equals(currentUser.gender)) {
                        rbFemaleInfo.setChecked(true);
                        Log.d(TAG, "Đã check RadioButton Nữ.");
                    } else {
                        rgGender.clearCheck(); // Bỏ chọn nếu giới tính null hoặc khác
                        Log.d(TAG, "Giới tính null hoặc không xác định. Bỏ check RadioGroup.");
                    }

                    // --- Cập nhật Ngày sinh TextView ---
                    selectedDobCalendar = (Calendar) dobToSet.clone(); // Cập nhật calendar dùng cho DatePicker
                    if (finalHasValidDob) { // Sử dụng biến final
                        updateDobTextView(); // Hiển thị ngày dạng "dd/MM/yyyy"
                        Log.d(TAG, "Đã cập nhật TextView Ngày sinh từ timestamp: " + currentUser.dobTimestamp);
                    } else {
                        tvDob.setText("Chưa chọn ngày"); // Hiển thị chữ
                        Log.d(TAG, "Đặt TextView Ngày sinh thành 'Chưa chọn ngày'");
                    }

                    // --- Cập nhật Avatar ---
                    Log.d(TAG, "Cập nhật Avatar URI: " + currentUser.avatarUri);
                    // (Logic tải Avatar giữ nguyên)
                    if (currentUser.avatarUri != null && !currentUser.avatarUri.isEmpty()) {
                        try {
                            Uri avatarUri = Uri.parse(currentUser.avatarUri);
                            Glide.with(this)
                                    .load(avatarUri)
                                    .placeholder(R.drawable.ic_image_placeholder) // Đổi placeholder
                                    .error(R.drawable.ic_image_placeholder)     // Đổi placeholder
                                    .circleCrop()
                                    .into(ivAvatarEdit);
                            Log.d(TAG, "Tải Avatar thành công.");
                        } catch (Exception e) {
                            Log.e(TAG, "Lỗi parse hoặc tải Avatar URI: " + currentUser.avatarUri, e);
                            ivAvatarEdit.setImageResource(R.drawable.ic_image_placeholder); // Đổi placeholder
                        }
                    } else {
                        ivAvatarEdit.setImageResource(R.drawable.ic_image_placeholder); // Đổi placeholder
                        Log.d(TAG, "Không có Avatar URI. Đặt ảnh placeholder.");
                    }
                } else {
                    Log.e(TAG, "currentUser là null trên luồng UI. Không thể cập nhật thông tin.");
                    Toast.makeText(this, "Lỗi nghiêm trọng: Không thể tải thông tin người dùng.", Toast.LENGTH_SHORT).show();
                    finish();
                }
                Log.d(TAG, "Kết thúc cập nhật UI.");
            });
            // --- Kết thúc runOnUiThread ---
        });
        Log.d(TAG, "Kết thúc hàm loadCurrentUserInfo.");
    }

    private void setupListeners() {
        btnBackInfo.setOnClickListener(v -> finish());
        btnCancelInfo.setOnClickListener(v -> finish());
        btnUploadAvatar.setOnClickListener(v -> openImageChooser());
        btnSaveInfo.setOnClickListener(v -> saveUserInfo());
        dobLayout.setOnClickListener(v -> showDatePickerDialog()); // Trigger picker từ layout click
    }

    private void openImageChooser() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickImageLauncher.launch(intent);
    }

    private void showDatePickerDialog() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDobCalendar.set(Calendar.YEAR, year);
                    selectedDobCalendar.set(Calendar.MONTH, month);
                    selectedDobCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDobTextView(); // Cập nhật hiển thị sau khi chọn
                },
                selectedDobCalendar.get(Calendar.YEAR),
                selectedDobCalendar.get(Calendar.MONTH),
                selectedDobCalendar.get(Calendar.DAY_OF_MONTH));

        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis()); // Không cho chọn ngày tương lai
        datePickerDialog.show();
    }

    // Cập nhật TextView với ngày từ selectedDobCalendar
    private void updateDobTextView() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        tvDob.setText(sdf.format(selectedDobCalendar.getTime()));
    }

    // ✅ Hàm saveUserInfo cập nhật để dùng dobTimestamp
    private void saveUserInfo() {
        if (currentUser == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy người dùng.", Toast.LENGTH_SHORT).show();
            return;
        }

        String fullName = etFullName.getText().toString().trim();

        // --- Lấy giới tính từ RadioGroup ---
        String gender = null;
        int selectedGenderId = rgGender.getCheckedRadioButtonId();
        if (selectedGenderId == R.id.rbMaleInfo) {
            gender = "Nam";
        } else if (selectedGenderId == R.id.rbFemaleInfo) {
            gender = "Nữ";
        }
        // Thêm else if cho các giới tính khác nếu có

        // --- Lấy timestamp từ Calendar đã chọn ---
        long dobTimestampToSave = 0; // Mặc định là 0 nếu chưa chọn
        // Kiểm tra xem người dùng đã thực sự chọn ngày chưa (dựa vào text hiển thị)
        if (!"Chưa chọn ngày".equals(tvDob.getText().toString())) {
            // Kiểm tra thêm nếu cần ngày sinh không được là ngày tương lai
            // (DatePicker đã giới hạn, nhưng kiểm tra lại cho chắc)
            if (selectedDobCalendar.getTimeInMillis() > System.currentTimeMillis()) {
                Toast.makeText(this, "Ngày sinh không hợp lệ.", Toast.LENGTH_SHORT).show();
                return; // Dừng nếu ngày sinh là tương lai
            }
            dobTimestampToSave = selectedDobCalendar.getTimeInMillis();
        }

        Log.d(TAG, "Đang lưu thông tin:");
        Log.d(TAG, "Họ tên: " + fullName);
        Log.d(TAG, "Giới tính: " + gender);
        Log.d(TAG, "Timestamp Ngày sinh: " + dobTimestampToSave);

        // Cập nhật thông tin vào đối tượng currentUser
        currentUser.fullName = fullName;
        currentUser.gender = gender;
        currentUser.dobTimestamp = dobTimestampToSave; // ✅ Lưu timestamp

        // --- Xử lý lưu ảnh mới nếu có ---
        if (selectedAvatarUri != null) {
            Log.d(TAG, "Có avatar mới. Đang lưu ảnh...");
            AppDatabase.databaseWriteExecutor.execute(() -> {
                String savedImagePath = saveImageToInternalStorage(selectedAvatarUri);
                if (savedImagePath != null) {
                    currentUser.avatarUri = Uri.fromFile(new File(savedImagePath)).toString(); // Lưu URI dạng file://
                    Log.d(TAG, "Ảnh đã lưu tại: " + currentUser.avatarUri);
                    updateUserInDb(); // Cập nhật cả thông tin và avatar mới
                } else {
                    Log.e(TAG, "Lưu ảnh thất bại.");
                    runOnUiThread(() -> Toast.makeText(PersonalInfoActivity.this, "Lỗi lưu ảnh đại diện.", Toast.LENGTH_SHORT).show());
                }
            });
        } else {
            // Nếu không chọn ảnh mới, chỉ cập nhật thông tin khác
            Log.d(TAG, "Không có avatar mới. Chỉ cập nhật thông tin khác...");
            AppDatabase.databaseWriteExecutor.execute(this::updateUserInDb);
        }
    }

    // Hàm cập nhật user vào database
    private void updateUserInDb() {
        Log.d(TAG, "Đang cập nhật user vào DB...");
        db.userDao().update(currentUser);
        Log.d(TAG, "Cập nhật DB thành công.");
        runOnUiThread(() -> {
            Toast.makeText(PersonalInfoActivity.this, "Cập nhật thông tin thành công!", Toast.LENGTH_SHORT).show();
            finish(); // Quay lại màn hình Account
        });
    }

    // (Các hàm saveImageToInternalStorage và getFileExtension giữ nguyên)
    private String saveImageToInternalStorage(Uri uri) {
        ContextWrapper cw = new ContextWrapper(getApplicationContext());
        File directory = cw.getDir("avatars", Context.MODE_PRIVATE);
        if (!directory.exists()) {
            directory.mkdirs();
        }
        String fileExtension = getFileExtension(uri);
        if (fileExtension == null) {
            Log.e(TAG, "Could not get file extension for URI: " + uri);
            fileExtension = "jpg"; // Mặc định đuôi file nếu không lấy được
        }
        String fileName = "avatar_" + UUID.randomUUID().toString() + "." + fileExtension;
        File mypath = new File(directory, fileName);
        InputStream inputStream = null;
        OutputStream outputStream = null;
        try {
            inputStream = getContentResolver().openInputStream(uri);
            if (inputStream == null) {
                Log.e(TAG, "Could not open InputStream for URI: " + uri);
                return null;
            }
            outputStream = new FileOutputStream(mypath);
            byte[] buf = new byte[1024];
            int len;
            while ((len = inputStream.read(buf)) > 0) {
                outputStream.write(buf, 0, len);
            }
            return mypath.getAbsolutePath(); // Trả về đường dẫn tuyệt đối
        } catch (IOException e) {
            Log.e(TAG, "Error saving image to internal storage", e);
            return null;
        } finally {
            try {
                if (outputStream != null) outputStream.close();
                if (inputStream != null) inputStream.close();
            } catch (IOException e) {
                Log.e(TAG, "Error closing streams", e);
            }
        }
    }

    private String getFileExtension(Uri uri) {
        String extension = null;
        if (uri != null) {
            ContentResolver cR = getContentResolver();
            MimeTypeMap mime = MimeTypeMap.getSingleton();
            String type = cR.getType(uri);
            if (type != null) {
                extension = mime.getExtensionFromMimeType(type);
            }
        }
        if (extension == null) {
            Log.w(TAG, "Could not determine file extension for URI: " + uri);
        }
        return extension;
    }
}