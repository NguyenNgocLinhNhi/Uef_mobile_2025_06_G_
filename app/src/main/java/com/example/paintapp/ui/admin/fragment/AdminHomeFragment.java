package com.example.paintapp.ui.admin.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import java.util.Calendar;

public class AdminHomeFragment extends Fragment {

    private AppDatabase db;
    private TextView tvTotalUsersValue, tvTotalTasksValue, tvNewUsersValue, tvTaskCompletionsValue;
    private TextView tvTotalUsersTitle, tvTotalTasksTitle, tvNewUsersTitle, tvTaskCompletionsTitle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_home, container, false);
        db = AppDatabase.getInstance(requireContext());
        initViews(view);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStatistics();
    }

    private void initViews(View view) {
        View cardTotalUsers = view.findViewById(R.id.cardTotalUsers);
        tvTotalUsersValue = cardTotalUsers.findViewById(R.id.tvStatisticValue);
        tvTotalUsersTitle = cardTotalUsers.findViewById(R.id.tvStatisticTitle);

        View cardTotalTasks = view.findViewById(R.id.cardTotalTasks);
        tvTotalTasksValue = cardTotalTasks.findViewById(R.id.tvStatisticValue);
        tvTotalTasksTitle = cardTotalTasks.findViewById(R.id.tvStatisticTitle);

        View cardNewUsers = view.findViewById(R.id.cardNewUsers);
        tvNewUsersValue = cardNewUsers.findViewById(R.id.tvStatisticValue);
        tvNewUsersTitle = cardNewUsers.findViewById(R.id.tvStatisticTitle);

        View cardTaskCompletions = view.findViewById(R.id.cardTaskCompletions);
        tvTaskCompletionsValue = cardTaskCompletions.findViewById(R.id.tvStatisticValue);
        tvTaskCompletionsTitle = cardTaskCompletions.findViewById(R.id.tvStatisticTitle);

        tvTotalUsersTitle.setText("Tổng người chơi");
        tvTotalTasksTitle.setText("Tổng nhiệm vụ");
        tvNewUsersTitle.setText("Người chơi mới (tuần)");
        tvTaskCompletionsTitle.setText("Lượt hoàn thành (tuần)");
    }

    private void loadStatistics() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // ✅ SỬA LẠI CÁCH GỌI HÀM Ở ĐÂY
            int totalPlayers = db.userDao().countTotalPlayers();
            int totalTasks = db.taskAdminDao().countTotalTasks();

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            long startOfWeekTimestamp = calendar.getTimeInMillis();

            int newPlayersThisWeek = db.userDao().countNewPlayersSince(startOfWeekTimestamp);
            int completionsThisWeek = db.taskDetailDoneDao().countCompletionsSince(startOfWeekTimestamp);

            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    tvTotalUsersValue.setText(String.valueOf(totalPlayers));
                    tvTotalTasksValue.setText(String.valueOf(totalTasks));
                    tvNewUsersValue.setText(String.valueOf(newPlayersThisWeek));
                    tvTaskCompletionsValue.setText(String.valueOf(completionsThisWeek));
                });
            }
        });
    }
}