package com.example.paintapp.utils;

import android.app.Activity;
import android.content.Intent;
import android.view.View;

import com.example.paintapp.R;
import com.example.paintapp.ui.user.UserHomeActivity;
import com.example.paintapp.ui.user.task.TaskListActivity;
import com.example.paintapp.ui.user.task.TaskHistoryActivity;
import com.example.paintapp.ui.user.RankingActivity;

public class BottomNavHelper {

    public static void setup(Activity activity) {
        View navHome = activity.findViewById(R.id.navHome);
        View navTasks = activity.findViewById(R.id.navTasks);
        View navHistory = activity.findViewById(R.id.navHistory);
        View navRank = activity.findViewById(R.id.navRank);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                if (!(activity instanceof UserHomeActivity)) {
                    Intent i = new Intent(activity, UserHomeActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    activity.startActivity(i);
                    activity.overridePendingTransition(0, 0);
                }
            });
        }

        if (navTasks != null) {
            navTasks.setOnClickListener(v -> {
                if (!(activity instanceof TaskListActivity)) {
                    Intent i = new Intent(activity, TaskListActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    activity.startActivity(i);
                    activity.overridePendingTransition(0, 0);
                }
            });
        }

        if (navHistory != null) {
            navHistory.setOnClickListener(v -> {
                if (!(activity instanceof TaskHistoryActivity)) {
                    Intent i = new Intent(activity, TaskHistoryActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    activity.startActivity(i);
                    activity.overridePendingTransition(0, 0);
                }
            });
        }

        if (navRank != null) {
            navRank.setOnClickListener(v -> {
                if (!(activity instanceof RankingActivity)) {
                    Intent i = new Intent(activity, RankingActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    activity.startActivity(i);
                    activity.overridePendingTransition(0, 0);
                }
            });
        }
    }
}
