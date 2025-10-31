package com.example.paintapp.ui.admin.fragment;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.adapter.ShapeAdapter;
import com.example.paintapp.data.dao.TaskAdminDAO;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.data.repository.ShapeRepository;
import com.example.paintapp.ui.admin.AdminShapeActivity;

import java.util.Collections;
import java.util.List;

public class AdminShapeFragment extends Fragment {

    private static final String TAG = "AdminShapeFragment";

    private RecyclerView recyclerView;
    private ShapeAdapter adapter;
    private Button btnAddShape;
    private EditText edtSearchShape;
    private ImageButton btnFilter;
    private ProgressBar progressBar;
    private TextView tvEmptyView;

    private ShapeRepository shapeRepository;
    private TaskAdminDAO taskAdminDao;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_shape, container, false);

        initViews(view);
        shapeRepository = new ShapeRepository(requireContext());
        taskAdminDao = AppDatabase.getInstance(requireContext()).taskAdminDao();

        setupRecyclerView();
        setupListeners();
        return view;
    }

    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewShape);
        btnAddShape = view.findViewById(R.id.btnAddShape);
        edtSearchShape = view.findViewById(R.id.edtSearchShape);
        btnFilter = view.findViewById(R.id.btnFilter);
        progressBar = view.findViewById(R.id.progressBar);
        tvEmptyView = view.findViewById(R.id.tvEmptyView);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadShapes();
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ShapeAdapter(new ShapeAdapter.OnItemClickListener() {
            @Override
            public void onEditClick(Shape shape) {
                // ✅ Mở trang chỉnh sửa với ID chính xác
                Intent intent = new Intent(requireContext(), AdminShapeActivity.class);
                intent.putExtra("shape_id", shape.id);
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(Shape shape) {
                if (shape != null) showDeleteConfirmDialog(shape);
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        btnAddShape.setOnClickListener(v -> startActivity(new Intent(requireContext(), AdminShapeActivity.class)));
        btnFilter.setOnClickListener(v -> showFilterDialog());
        edtSearchShape.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchShapes(s != null ? s.toString() : "");
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        tvEmptyView.setVisibility(View.GONE);
    }

    private void updateUI(List<Shape> list) {
        if (list == null || list.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            tvEmptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            tvEmptyView.setVisibility(View.GONE);
            adapter.updateList(list);
        }
    }

    private void loadShapes() {
        showLoading(true);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Shape> list = shapeRepository.getAllShapes();
            requireActivity().runOnUiThread(() -> {
                showLoading(false);
                updateUI(list);
            });
        });
    }

    private void showFilterDialog() {
        String[] options = {"Tất cả", "Cơ bản", "Nâng cao"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Lọc theo danh mục")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) loadShapes();
                    else filterShapes(options[which]);
                }).show();
    }

    private void filterShapes(String category) {
        showLoading(true);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Shape> list = shapeRepository.getShapesByCategory(category);
            requireActivity().runOnUiThread(() -> {
                showLoading(false);
                updateUI(list);
            });
        });
    }

    private void searchShapes(String keyword) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Shape> list = keyword.isEmpty()
                    ? shapeRepository.getAllShapes()
                    : shapeRepository.searchShapesByName(keyword);
            requireActivity().runOnUiThread(() -> updateUI(list));
        });
    }

    private void showDeleteConfirmDialog(Shape shape) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc muốn xóa \"" + shape.name + "\"?")
                .setPositiveButton("Xóa", (dialog, which) -> checkAndDeleteShape(shape))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void checkAndDeleteShape(Shape shape) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int count = taskAdminDao.countTasksUsingShape(shape.id);
            requireActivity().runOnUiThread(() -> {
                if (count > 0) {
                    Toast.makeText(requireContext(), "Không thể xóa, shape đang được sử dụng!", Toast.LENGTH_LONG).show();
                } else {
                    shapeRepository.delete(shape);
                    loadShapes();
                }
            });
        });
    }
}
