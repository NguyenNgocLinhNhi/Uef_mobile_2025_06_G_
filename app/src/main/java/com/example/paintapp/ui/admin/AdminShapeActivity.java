package com.example.paintapp.ui.admin;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class AdminShapeActivity extends AppCompatActivity {

    private ImageView imgPreview, btnBack;
    private ImageButton btnSelectImage;
    private EditText edtName, edtDescription;
    private Spinner spinnerCategory;
    private Button btnSave;
    private TextView tvShapeId, tvTitle, tvImageLockNotice;

    private Uri imageUri;
    private Shape currentShape;
    private boolean isEditMode = false;
    private boolean isUsedInTask = false;

    private static final int PICK_IMAGE_REQUEST = 1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_shape_admin);

        initViews();

        int shapeId = getIntent().getIntExtra("shape_id", -1);
        isEditMode = shapeId != -1;

        if (isEditMode) {
            tvTitle.setText("Chỉnh sửa Shape");
            loadShapeData(shapeId);
            checkIfShapeUsed(shapeId);
        } else {
            tvTitle.setText("Thêm Shape mới");
        }

        btnBack.setOnClickListener(v -> finish());

        btnSelectImage.setOnClickListener(v -> {
            if (isUsedInTask) {
                Toast.makeText(this, "Shape đang được sử dụng — không thể thay đổi ảnh!", Toast.LENGTH_SHORT).show();
                return;
            }
            openImagePicker();
        });

        btnSave.setOnClickListener(v -> saveShape());
    }

    private void initViews() {
        imgPreview = findViewById(R.id.imgPreview);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        edtName = findViewById(R.id.edtName);
        edtDescription = findViewById(R.id.edtDescription);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnSave = findViewById(R.id.btnSave);
        tvShapeId = findViewById(R.id.tvShapeId);
        tvTitle = findViewById(R.id.tvTitle);
        btnBack = findViewById(R.id.btnBack);
        tvImageLockNotice = findViewById(R.id.tvImageLockNotice);

        if (tvImageLockNotice != null) tvImageLockNotice.setVisibility(View.GONE);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                new String[]{"Cơ bản", "Nâng cao"}
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void loadShapeData(int shapeId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            currentShape = db.shapeDao().getShapeById(shapeId);

            runOnUiThread(() -> {
                if (currentShape != null) {
                    tvShapeId.setText("ID: " + currentShape.id);
                    edtName.setText(currentShape.name);
                    edtDescription.setText(currentShape.description);

                    if (currentShape.imagePath != null) {
                        Bitmap bmp = BitmapFactory.decodeFile(currentShape.imagePath);
                        if (bmp != null) imgPreview.setImageBitmap(bmp);
                    }

                    String[] categories = {"Cơ bản", "Nâng cao"};
                    for (int i = 0; i < categories.length; i++) {
                        if (categories[i].equalsIgnoreCase(currentShape.category)) {
                            spinnerCategory.setSelection(i);
                            break;
                        }
                    }
                }
            });
        });
    }

    private void checkIfShapeUsed(int shapeId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            int count = db.taskAdminDao().countTasksUsingShape(shapeId);
            isUsedInTask = count > 0;

            runOnUiThread(() -> {
                if (isUsedInTask) {
                    btnSelectImage.setEnabled(false);
                    btnSelectImage.setAlpha(0.4f);
                    if (tvImageLockNotice != null)
                        tvImageLockNotice.setVisibility(View.VISIBLE);
                } else {
                    btnSelectImage.setEnabled(true);
                    btnSelectImage.setAlpha(1f);
                }
            });
        });
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    // === HÀM KIỂM TRA ẢNH NỀN TRẮNG NÉT ĐEN ===
    private boolean isImageBlackWhiteStyle(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int whiteCount = 0;
        int darkCount = 0;
        int step = 5; // quét thưa để nhanh hơn

        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int pixel = bitmap.getPixel(x, y);
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8) & 0xFF;
                int b = pixel & 0xFF;
                int brightness = (r + g + b) / 3;

                if (brightness > 230) whiteCount++;
                if (brightness < 60) darkCount++;
            }
        }

        int totalSamples = (width / step) * (height / step);
        float whiteRatio = (float) whiteCount / totalSamples;
        float darkRatio = (float) darkCount / totalSamples;

        return whiteRatio > 0.6 && darkRatio > 0.01;
    }

    // === HÀM LƯU ẢNH VÀO BỘ NHỚ NỘI BỘ ===
    private String saveImageToInternalStorage(Bitmap bitmap) {
        try {
            File directory = new File(getFilesDir(), "shapes");
            if (!directory.exists()) directory.mkdirs();

            String filename = "shape_" + System.currentTimeMillis() + ".png";
            File file = new File(directory, filename);

            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();

            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.getData();
            try {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

                // ✅ Kiểm tra ảnh có đúng trắng–đen không
                if (!isImageBlackWhiteStyle(bitmap)) {
                    Toast.makeText(this, "Vui lòng chọn ảnh có nét đen và nền trắng!", Toast.LENGTH_LONG).show();
                    return;
                }

                // ✅ Hiển thị preview
                imgPreview.setImageBitmap(bitmap);

                // ✅ Lưu file thực vào bộ nhớ nội bộ
                String savedPath = saveImageToInternalStorage(bitmap);
                if (savedPath != null) {
                    imageUri = Uri.parse(savedPath);
                    Toast.makeText(this, "Ảnh hợp lệ!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Lỗi lưu ảnh!", Toast.LENGTH_SHORT).show();
                }

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Lỗi đọc ảnh!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveShape() {
        String name = edtName.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();
        String description = edtDescription.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            edtName.setError("Vui lòng nhập tên");
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);

            if (isEditMode && currentShape != null) {
                currentShape.name = name;
                currentShape.category = category;
                currentShape.description = description;

                if (!isUsedInTask && imageUri != null)
                    currentShape.imagePath = imageUri.toString();

                db.shapeDao().update(currentShape);
            } else {
                Shape newShape = new Shape();
                newShape.name = name;
                newShape.category = category;
                newShape.description = description;
                newShape.createdAt = System.currentTimeMillis();

                if (imageUri != null)
                    newShape.imagePath = imageUri.toString();

                db.shapeDao().insert(newShape);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Lưu thành công!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
