package com.example.paintapp.ui.admin.fragment;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log; // Đảm bảo import Log
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.paintapp.R;
import com.example.paintapp.adapter.TaskAdminAdapter;
import com.example.paintapp.data.dao.TaskDetailDoneDAO; // Import DAO
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.repository.TaskAdminRepository;
import com.example.paintapp.ui.admin.AdminAddTaskActivity;

import java.util.Collections; // Import Collections
import java.util.List;

public class AdminTaskFragment extends Fragment {

    private static final String TAG = "AdminTaskFragment"; // Thêm TAG

    private RecyclerView recyclerView;
    private TaskAdminAdapter adapter;
    private Button btnAddTask;
    private EditText edtSearchTask;
    private ImageButton btnFilterTask;
    private ProgressBar progressBar;
    private TextView tvEmptyView;
    private TaskAdminRepository taskAdminRepository;
    private TaskDetailDoneDAO taskDetailDoneDao; // Khai báo DAO

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_task, container, false);
        try {
            initViews(view);
            // Khởi tạo Repository và DAO
            taskAdminRepository = new TaskAdminRepository(requireContext());
            taskDetailDoneDao = AppDatabase.getInstance(requireContext()).taskDetailDoneDao(); // Khởi tạo DAO
            if (taskDetailDoneDao == null) {
                throw new IllegalStateException("Lỗi: taskDetailDoneDao không thể khởi tạo!");
            }
            setupRecyclerView();
            setupListeners();
        } catch (Exception e) {
            Log.e(TAG, "Lỗi nghiêm trọng trong onCreateView: ", e);
            Toast.makeText(getContext(), "Lỗi khởi tạo: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return new View(getContext()); // Trả về view trống
        }
        return view;
    }

    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewTasks);
        btnAddTask = view.findViewById(R.id.btnAddTask);
        edtSearchTask = view.findViewById(R.id.edtSearchTask);
        btnFilterTask = view.findViewById(R.id.btnFilterTask);
        progressBar = view.findViewById(R.id.progressBarTasks);
        tvEmptyView = view.findViewById(R.id.tvEmptyTasks);

        // Kiểm tra null -> Dừng ứng dụng sớm nếu thiếu ID
        if (recyclerView == null) throw new IllegalStateException("XML Error: R.id.recyclerViewTasks not found");
        if (btnAddTask == null) throw new IllegalStateException("XML Error: R.id.btnAddTask not found");
        if (edtSearchTask == null) throw new IllegalStateException("XML Error: R.id.edtSearchTask not found");
        if (btnFilterTask == null) throw new IllegalStateException("XML Error: R.id.btnFilterTask not found");
        if (progressBar == null) throw new IllegalStateException("XML Error: R.id.progressBarTasks not found");
        if (tvEmptyView == null) throw new IllegalStateException("XML Error: R.id.tvEmptyTasks not found");
        Log.d(TAG, "initViews completed.");
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTasks(); // Tải lại danh sách khi quay lại
    }

    private void setupRecyclerView() {
        if (getContext() == null) { Log.e(TAG, "Context null in setupRecyclerView"); return; }
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        adapter = new TaskAdminAdapter(new TaskAdminAdapter.OnItemClickListener() {
            @Override public void onEditClick(TaskAdmin task) {
                if (task == null || getContext() == null) return;
                Intent intent = new Intent(requireContext(), AdminAddTaskActivity.class);
                intent.putExtra("TASK_ID", task.id);
                startActivity(intent);
            }
            @Override public void onDeleteClick(TaskAdmin task) {
                if (task != null && getContext() != null) showDeleteConfirmDialog(task);
            }
        }, requireContext()); // Truyền context
        recyclerView.setAdapter(adapter);
        Log.d(TAG, "setupRecyclerView completed.");
    }

    private void setupListeners() {
        if (getContext() == null) { Log.e(TAG, "Context null in setupListeners"); return; }
        btnAddTask.setOnClickListener(v -> startActivity(new Intent(requireContext(), AdminAddTaskActivity.class)));
        btnFilterTask.setOnClickListener(v -> showFilterDialog());
        edtSearchTask.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { searchTasks(s != null ? s.toString() : ""); }
            @Override public void afterTextChanged(Editable s) {}
        });
        Log.d(TAG, "setupListeners completed.");
    }

    private void showLoading(boolean isLoading) {
        if (progressBar != null) {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        if (isLoading) {
            if (recyclerView != null) recyclerView.setVisibility(View.GONE);
            if (tvEmptyView != null) tvEmptyView.setVisibility(View.GONE);
        }
    }

    private void updateUI(List<TaskAdmin> list) {
        List<TaskAdmin> safeList = (list == null) ? Collections.emptyList() : list;
        if (adapter != null) {
            adapter.updateList(safeList);
        } else {
            Log.e(TAG, "Adapter is null in updateUI");
            if (recyclerView != null) recyclerView.setVisibility(View.GONE);
            if (tvEmptyView != null) tvEmptyView.setVisibility(View.VISIBLE);
            return;
        }

        if (safeList.isEmpty()) {
            if (recyclerView != null) recyclerView.setVisibility(View.GONE);
            if (tvEmptyView != null) tvEmptyView.setVisibility(View.VISIBLE);
        } else {
            if (recyclerView != null) recyclerView.setVisibility(View.VISIBLE);
            if (tvEmptyView != null) tvEmptyView.setVisibility(View.GONE);
        }
        Log.d(TAG, "updateUI with " + safeList.size() + " items.");
    }

    private void runOnUiThreadIfFragmentAvailable(Runnable action) {
        if (getActivity() != null && isAdded() && !getActivity().isFinishing()) {
            getActivity().runOnUiThread(action);
        } else {
            Log.w(TAG, "Fragment/Activity not available for UI update.");
        }
    }

    // ✅ Hàm loadTasks với Log kiểm tra số lượng
    private void loadTasks() {
        Log.d(TAG, "loadTasks started.");
        if (taskAdminRepository == null) {
            Log.e(TAG, "taskAdminRepository is null in loadTasks");
            runOnUiThreadIfFragmentAvailable(() -> updateUI(Collections.emptyList())); // Cập nhật UI rỗng
            return;
        }
        showLoading(true);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<TaskAdmin> list = Collections.emptyList();
            try {
                list = taskAdminRepository.getAllTasks();
                // ✅ Log số lượng task lấy được
                Log.d(TAG, "Tasks loaded from repository. Size: " + (list != null ? list.size() : "null"));
            } catch (Exception e) {
                Log.e(TAG, "Lỗi khi tải tasks từ repository", e);
                // list sẽ vẫn là rỗng
            }
            final List<TaskAdmin> finalList = list;
            runOnUiThreadIfFragmentAvailable(() -> {
                showLoading(false); // Ẩn loading
                updateUI(finalList); // Cập nhật UI
                Log.d(TAG, "loadTasks completed on UI thread.");
            });
        });
    }


    private void showFilterDialog() {
        if (getContext() == null) return;
        String[] options = {"Tất cả", "Cơ bản", "Nâng cao"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Lọc theo danh mục")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) { loadTasks(); }
                    else { filterTasks(options[which]); }
                }).show();
    }

    private void filterTasks(String category) {
        Log.d(TAG, "Filtering tasks by category: " + category);
        if (taskAdminRepository == null) { Log.e(TAG, "taskAdminRepository is null in filterTasks"); runOnUiThreadIfFragmentAvailable(() -> updateUI(Collections.emptyList())); return; }
        showLoading(true);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<TaskAdmin> list = Collections.emptyList();
            try { list = taskAdminRepository.getTasksByCategory(category); }
            catch (Exception e) { Log.e(TAG, "Lỗi khi lọc tasks theo category", e); }
            final List<TaskAdmin> finalList = list;
            runOnUiThreadIfFragmentAvailable(() -> { showLoading(false); updateUI(finalList); Log.d(TAG, "Filtering completed."); });
        });
    }

    private void searchTasks(String keyword) {
        final String trimmedKeyword = keyword != null ? keyword.trim() : "";
        Log.d(TAG, "Searching tasks with keyword: '" + trimmedKeyword + "'");
        if (taskAdminRepository == null) { Log.e(TAG, "taskAdminRepository is null in searchTasks"); runOnUiThreadIfFragmentAvailable(() -> updateUI(Collections.emptyList())); return; }
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<TaskAdmin> list = Collections.emptyList();
            try { list = trimmedKeyword.isEmpty() ? taskAdminRepository.getAllTasks() : taskAdminRepository.searchTasksByName(trimmedKeyword); }
            catch (Exception e) { Log.e(TAG, "Lỗi khi tìm kiếm tasks", e); }
            final List<TaskAdmin> finalList = list;
            runOnUiThreadIfFragmentAvailable(() -> { updateUI(finalList); Log.d(TAG, "Search completed."); });
        });
    }

    private void showDeleteConfirmDialog(TaskAdmin task) {
        if (task == null || task.name == null || getContext() == null) return;
        new AlertDialog.Builder(requireContext())
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc muốn xóa nhiệm vụ \"" + task.name + "\"?")
                .setPositiveButton("Xóa", (dialog, which) -> checkAndDeleteTask(task))
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Hàm kiểm tra ràng buộc trước khi xóa
    private void checkAndDeleteTask(TaskAdmin task) {
        if (task == null) return;
        Log.d(TAG, "Checking delete constraint for task ID: " + task.id);
        if (taskDetailDoneDao == null) {
            Log.e(TAG, "taskDetailDoneDao is NULL!");
            runOnUiThreadIfFragmentAvailable(() -> Toast.makeText(requireContext(), "Lỗi: Không thể truy cập lịch sử.", Toast.LENGTH_SHORT).show());
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            int completionCount = -1;
            boolean canDelete = false;
            try {
                completionCount = taskDetailDoneDao.countCompletionsForTask(task.id);
                Log.d(TAG, "Task " + task.id + " completion count: " + completionCount);
                canDelete = (completionCount == 0);
            } catch (Exception e) {
                Log.e(TAG, "Lỗi khi gọi countCompletionsForTask cho task " + task.id, e);
                runOnUiThreadIfFragmentAvailable(() -> Toast.makeText(requireContext(), "Lỗi khi kiểm tra lịch sử.", Toast.LENGTH_SHORT).show());
                return;
            }

            if (canDelete) {
                deleteTaskInternal(task); // Gọi hàm xóa nếu được phép
            } else {
                final int finalCount = completionCount;
                runOnUiThreadIfFragmentAvailable(() -> {
                    if (finalCount > 0) {
                        Log.w(TAG, "Cannot delete task " + task.id + " (played " + finalCount + " times).");
                        Toast.makeText(requireContext(), "Không thể xóa nhiệm vụ đã có người chơi (" + finalCount + " lượt)! ", Toast.LENGTH_LONG).show();
                    } else { /* Lỗi query đã báo Toast */ }
                });
            }
        });
    }

    // Hàm xóa thực sự
    private void deleteTaskInternal(TaskAdmin task) {
        Log.d(TAG, "Proceeding with deletion for task: " + task.id);
        if (taskAdminRepository == null) {
            Log.e(TAG, "taskAdminRepository is null!");
            runOnUiThreadIfFragmentAvailable(() -> Toast.makeText(requireContext(), "Lỗi: Không thể thực hiện xóa.", Toast.LENGTH_SHORT).show());
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                taskAdminRepository.delete(task);
                Log.d(TAG, "Task " + task.id + " deleted.");
                runOnUiThreadIfFragmentAvailable(() -> {
                    Toast.makeText(requireContext(), "Đã xóa nhiệm vụ!", Toast.LENGTH_SHORT).show();
                    loadTasks(); // Tải lại danh sách
                });
            } catch (Exception e) {
                Log.e(TAG, "Lỗi khi xóa task " + task.id, e);
                runOnUiThreadIfFragmentAvailable(() -> Toast.makeText(requireContext(), "Lỗi khi xóa nhiệm vụ.", Toast.LENGTH_SHORT).show());
            }
        });
    }
}