package com.example.paintapp.ui.admin.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.adapter.UserListAdapter;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.User;
import com.example.paintapp.data.repository.UserRepository;
import com.example.paintapp.ui.admin.AdminUserHistoryActivity;

import java.util.ArrayList;
import java.util.List;

public class AdminUserFragment extends Fragment {

    private EditText edtSearchUser;
    private ImageButton btnSearchUser;
    private RecyclerView recyclerViewUsers;

    private UserRepository repo;
    private UserListAdapter userListAdapter;
    private List<User> userList = new ArrayList<>();
    private static final String TAG = "AdminUserFragment";
    private String currentAdminEmail; // ✅ Thêm biến lưu email admin hiện tại

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_user_management, container, false);

        edtSearchUser = view.findViewById(R.id.edtSearchUser);
        btnSearchUser = view.findViewById(R.id.btnSearchUser);
        recyclerViewUsers = view.findViewById(R.id.recyclerUserList);
        recyclerViewUsers.setLayoutManager(new LinearLayoutManager(getContext()));

        // ✅ Lấy email admin hiện tại từ SharedPreferences
        SharedPreferences prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
        currentAdminEmail = prefs.getString("email", ""); // hoặc "userEmail" tùy bạn lưu

        try {
            repo = new UserRepository(requireContext());
            setupAdapter();
            loadAllUsers();
        } catch (IllegalStateException e) {
            Log.e(TAG, "Fragment không được gắn vào context", e);
            Toast.makeText(getContext(), "Lỗi khởi tạo Fragment.", Toast.LENGTH_SHORT).show();
        }

        btnSearchUser.setOnClickListener(v -> performSearch());

        edtSearchUser.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                hideKeyboard(v);
                return true;
            }
            return false;
        });

        return view;
    }

    private void setupAdapter() {
        try {
            if (userListAdapter == null) {
                // ✅ Truyền thêm currentAdminEmail vào adapter
                userListAdapter = new UserListAdapter(requireContext(), userList, currentAdminEmail);
                userListAdapter.setOnUserClickListener(this::navigateToUserHistory);
                recyclerViewUsers.setAdapter(userListAdapter);
                Log.d(TAG, "Adapter đã được tạo và gán.");
            } else {
                userListAdapter.updateList(userList);
                Log.d(TAG, "Danh sách Adapter đã được cập nhật.");
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "Fragment không được gắn vào context trong setupAdapter", e);
        }
    }

    private void loadAllUsers() {
        if (repo == null) {
            Log.e(TAG, "UserRepository là null trong loadAllUsers");
            return;
        }
        Log.d(TAG, "Đang tải tất cả user...");
        AppDatabase.databaseWriteExecutor.execute(() -> {
            userList = repo.getAllUsers();
            Log.d(TAG, "Đã tải " + (userList != null ? userList.size() : 0) + " user.");
            if (getActivity() != null) {
                getActivity().runOnUiThread(this::setupAdapter);
            } else {
                Log.w(TAG, "Activity là null trong loadAllUsers, không thể cập nhật UI.");
            }
        });
    }

    private void performSearch() {
        if (repo == null) {
            Log.e(TAG, "UserRepository là null trong performSearch");
            return;
        }
        String query = edtSearchUser.getText().toString().trim();
        Log.d(TAG, "Đang tìm kiếm với query: '" + query + "'");

        AppDatabase.databaseWriteExecutor.execute(() -> {
            userList = TextUtils.isEmpty(query) ? repo.getAllUsers() : repo.searchUsers(query);
            Log.d(TAG, "Tìm kiếm trả về " + (userList != null ? userList.size() : 0) + " user.");
            if (getActivity() != null) {
                getActivity().runOnUiThread(this::setupAdapter);
            } else {
                Log.w(TAG, "Activity là null trong performSearch, không thể cập nhật UI.");
            }
        });
        hideKeyboard(edtSearchUser);
    }

    private void navigateToUserHistory(User user) {
        try {
            if (user == null) {
                Log.e(TAG, "Không thể điều hướng: Đối tượng User là null.");
                return;
            }
            Log.d(TAG, "Điều hướng đến lịch sử cho user: " + user.email);
            Intent intent = new Intent(requireContext(), AdminUserHistoryActivity.class);
            intent.putExtra(AdminUserHistoryActivity.EXTRA_USER_EMAIL, user.email);
            startActivity(intent);
        } catch (IllegalStateException e) {
            Log.e(TAG, "Fragment không được gắn vào context trong navigateToUserHistory", e);
            Toast.makeText(getContext(), "Không thể mở lịch sử lúc này.", Toast.LENGTH_SHORT).show();
        }
    }

    private void hideKeyboard(View view) {
        if (view == null) return;
        try {
            InputMethodManager imm = (InputMethodManager) requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "Fragment không được gắn vào context trong hideKeyboard", e);
        }
    }
}
