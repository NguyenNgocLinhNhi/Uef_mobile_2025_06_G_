package com.example.paintapp.ui.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.adapter.ColorPaletteAdapter;
import com.example.paintapp.adapter.ShapeSelectionAdapter;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.repository.ShapeRepository;
import com.example.paintapp.data.repository.TaskAdminRepository;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AdminAddTaskActivity extends AppCompatActivity {

    private ImageView imgShapePreview, btnBack;
    private Button btnSelectShape, btnAddColor, btnSaveTask;
    private EditText edtTaskName, edtTimerDurationUp, edtTimerDurationDown;
    private RadioGroup rgTimerType;
    private RecyclerView recyclerColorPalette;
    private TextView tvTitle, tvTaskCategory;

    private TaskAdminRepository taskAdminRepository;
    private ShapeRepository shapeRepository;
    private Shape selectedShape = null;
    private ArrayList<String> colorPalette = new ArrayList<>();
    private ColorPaletteAdapter colorAdapter;
    private boolean isEditMode = false;
    private int currentTaskId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_task);

        taskAdminRepository = new TaskAdminRepository(this);
        shapeRepository = new ShapeRepository(this);

        initViews();
        setupColorPaletteRecycler();
        setupListeners();

        if (getIntent().hasExtra("TASK_ID")) {
            isEditMode = true;
            currentTaskId = getIntent().getIntExtra("TASK_ID", -1);
            if (currentTaskId != -1) {
                tvTitle.setText("Cập nhật Nhiệm vụ");
                loadTaskData(currentTaskId);
            }
        }
    }

    private void initViews() {
        imgShapePreview = findViewById(R.id.imgShapePreview);
        btnSelectShape = findViewById(R.id.btnSelectShape);
        edtTaskName = findViewById(R.id.edtTaskName);
        tvTaskCategory = findViewById(R.id.tvTaskCategory);
        recyclerColorPalette = findViewById(R.id.recyclerColorPalette);
        btnAddColor = findViewById(R.id.btnAddColor);
        rgTimerType = findViewById(R.id.rgTimerType);
        edtTimerDurationUp = findViewById(R.id.edtTimerDurationUp);
        edtTimerDurationDown = findViewById(R.id.edtTimerDurationDown);
        btnSaveTask = findViewById(R.id.btnSaveTask);
        tvTitle = findViewById(R.id.tvTitle);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupColorPaletteRecycler() {
        colorAdapter = new ColorPaletteAdapter(colorPalette);
        recyclerColorPalette.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        );
        recyclerColorPalette.setAdapter(colorAdapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnSelectShape.setOnClickListener(v -> showShapeSelectionDialog());
        btnAddColor.setOnClickListener(v -> openSimpleColorPicker());

        rgTimerType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbCountDown) {
                edtTimerDurationDown.setVisibility(View.VISIBLE);
                edtTimerDurationUp.setVisibility(View.GONE);
            } else {
                edtTimerDurationUp.setVisibility(View.VISIBLE);
                edtTimerDurationDown.setVisibility(View.GONE);
            }
        });

        btnSaveTask.setOnClickListener(v -> saveTask());
    }

    private void openSimpleColorPicker() {
        final String[] colors = {
                "#FF5733", "#C70039", "#900C3F", "#581845",
                "#FFC300", "#DAF7A6", "#3498DB", "#2ECC71",
                "#F1C40F", "#E74C3C", "#8E44AD", "#34495E"
        };
        final String[] colorNames = {
                "Cam", "Đỏ đậm", "Tím", "Tím đậm",
                "Vàng", "Xanh lá nhạt", "Xanh dương", "Xanh lá",
                "Vàng đậm", "Đỏ", "Tím Lavender", "Xám"
        };

        new AlertDialog.Builder(this)
                .setTitle("Chọn màu chính cho nhiệm vụ")
                .setItems(colorNames, (dialog, which) -> {
                    String selectedColorHex = colors[which];
                    colorPalette.clear(); // chỉ 1 màu duy nhất
                    colorPalette.add(selectedColorHex);
                    colorAdapter.notifyDataSetChanged();
                    Toast.makeText(this, "Đã chọn màu: " + colorNames[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showShapeSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_select_shape, null);
        builder.setView(dialogView);

        RecyclerView recyclerShapes = dialogView.findViewById(R.id.recyclerShapesDialog);
        recyclerShapes.setLayoutManager(new GridLayoutManager(this, 2));

        AlertDialog dialog = builder.create();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Shape> allShapes = shapeRepository.getAllShapes();
            runOnUiThread(() -> {
                ShapeSelectionAdapter shapeAdapter = new ShapeSelectionAdapter(allShapes, shape -> {
                    selectedShape = shape;

                    if (shape.imagePath != null) {
                        Glide.with(this)
                                .load(new File(shape.imagePath))
                                .centerInside() // căn giữa, không phóng to quá
                                .into(imgShapePreview);
                    } else {
                        imgShapePreview.setImageResource(R.drawable.ic_image_placeholder);
                    }

                    btnSelectShape.setText("Đổi hình dạng");
                    tvTaskCategory.setText(selectedShape.category);
                    dialog.dismiss();
                });
                recyclerShapes.setAdapter(shapeAdapter);
            });
        });
        dialog.show();
    }

    private void loadTaskData(int taskId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            TaskAdmin task = taskAdminRepository.getTaskById(taskId);
            if (task != null) {
                selectedShape = shapeRepository.getShapeById(task.shapeId);
                runOnUiThread(() -> {
                    edtTaskName.setText(task.name);
                    tvTaskCategory.setText(task.category);
                    if (selectedShape != null && selectedShape.imagePath != null) {
                        Glide.with(this)
                                .load(new File(selectedShape.imagePath))
                                .centerInside()
                                .into(imgShapePreview);
                        btnSelectShape.setText("Đổi hình dạng");
                    }

                    if (task.colorPalette != null && !task.colorPalette.isEmpty()) {
                        colorPalette.clear();
                        colorPalette.addAll(Arrays.asList(task.colorPalette.split(",")));
                        colorAdapter.notifyDataSetChanged();
                    }

                    if ("Count Down".equals(task.timerType)) {
                        ((RadioButton) findViewById(R.id.rbCountDown)).setChecked(true);
                        edtTimerDurationDown.setText(String.valueOf(task.timerDuration));
                    } else {
                        ((RadioButton) findViewById(R.id.rbCountUp)).setChecked(true);
                        edtTimerDurationUp.setText(String.valueOf(task.timerDuration));
                    }
                });
            }
        });
    }

    private void saveTask() {
        String name = edtTaskName.getText().toString().trim();

        if (selectedShape == null) {
            Toast.makeText(this, "⚠️ Vui lòng chọn một hình dạng", Toast.LENGTH_SHORT).show();
            return;
        }
        if (name.isEmpty()) {
            Toast.makeText(this, "⚠️ Vui lòng nhập tên nhiệm vụ", Toast.LENGTH_SHORT).show();
            return;
        }
        if (colorPalette.isEmpty()) {
            Toast.makeText(this, "⚠️ Vui lòng chọn một màu cho nhiệm vụ", Toast.LENGTH_SHORT).show();
            return;
        }
        if (rgTimerType.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "⚠️ Vui lòng chọn loại thời gian", Toast.LENGTH_SHORT).show();
            return;
        }

        String durationStr;
        int timerDuration;

        if (rgTimerType.getCheckedRadioButtonId() == R.id.rbCountDown) {
            durationStr = edtTimerDurationDown.getText().toString().trim();
        } else {
            durationStr = edtTimerDurationUp.getText().toString().trim();
        }

        if (durationStr.isEmpty()) {
            Toast.makeText(this, "⚠️ Vui lòng nhập thời gian cho nhiệm vụ", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            timerDuration = Integer.parseInt(durationStr);
            if (timerDuration <= 0) {
                Toast.makeText(this, "⚠️ Thời gian phải lớn hơn 0", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "⚠️ Thời gian không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        TaskAdmin taskToSave = isEditMode ? taskAdminRepository.getTaskById(currentTaskId) : new TaskAdmin();
        if (taskToSave == null) taskToSave = new TaskAdmin();

        taskToSave.shapeId = selectedShape.id;
        taskToSave.name = name;
        taskToSave.category = selectedShape.category;
        taskToSave.colorPalette = TextUtils.join(",", colorPalette);
        taskToSave.createdAt = System.currentTimeMillis();
        taskToSave.timerDuration = timerDuration;

        if (rgTimerType.getCheckedRadioButtonId() == R.id.rbCountDown) {
            taskToSave.timerType = "Count Down";
        } else {
            taskToSave.timerType = "Count Up";
        }

        TaskAdmin finalTaskToSave = taskToSave;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (isEditMode) {
                taskAdminRepository.update(finalTaskToSave);
            } else {
                taskAdminRepository.insert(finalTaskToSave);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "✅ Đã lưu nhiệm vụ thành công!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
