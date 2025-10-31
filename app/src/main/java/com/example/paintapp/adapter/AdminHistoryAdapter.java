package com.example.paintapp.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView; // Import ImageView
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide; // Import Glide nếu muốn hiển thị ảnh vẽ
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskDetailDone;
import java.io.File; // Import File nếu dùng Glide
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class AdminHistoryAdapter extends RecyclerView.Adapter<AdminHistoryAdapter.HistoryViewHolder> {

    private List<TaskDetailDone> historyList;
    private AppDatabase db;
    private Context context; // Lưu context để dùng Glide
    private static final String TAG = "AdminHistoryAdapter";

    public AdminHistoryAdapter(List<TaskDetailDone> historyList, Context context) {
        this.historyList = historyList;
        this.context = context; // Lưu context
        this.db = AppDatabase.getInstance(context.getApplicationContext());
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Sử dụng layout item_his_detail.xml của bạn
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history_row, parent, false);
        return new HistoryViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        TaskDetailDone historyItem = historyList.get(position);
        if (historyItem == null) return;

        // ✅ Lấy và hiển thị Tên Task
        holder.tvTaskName.setText("Đang tải tên..."); // Placeholder
        AppDatabase.databaseWriteExecutor.execute(() -> {
            String taskName = null;
            try {
                taskName = db.taskDetailDoneDao().getTaskNameById(historyItem.taskAdminId);
            } catch (Exception e) {
                Log.e(TAG, "Lỗi khi lấy tên task ID: " + historyItem.taskAdminId, e);
            }
            final String finalTaskName = taskName;

            holder.itemView.post(() -> {
                if (holder.tvTaskName != null) {
                    if (finalTaskName != null && !finalTaskName.isEmpty()) {
                        holder.tvTaskName.setText(finalTaskName);
                    } else {
                        holder.tvTaskName.setText("Nhiệm vụ ID: " + historyItem.taskAdminId);
                        Log.w(TAG, "Không tìm thấy tên cho Task ID: " + historyItem.taskAdminId);
                    }
                }
            });
        });


        // Hiển thị Điểm
        if (holder.tvScore != null) {
            holder.tvScore.setText("" + historyItem.score); // Chỉ hiển thị số điểm
        }

        // Định dạng và hiển thị Thời gian làm bài
        if (holder.tvTimeUsed != null) {
            String timeStr = "N/A";
            if (historyItem.timeUsed != null) {
                try {
                    long timeInMillis = Long.parseLong(historyItem.timeUsed);
                    long minutes = TimeUnit.MILLISECONDS.toMinutes(timeInMillis);
                    long seconds = TimeUnit.MILLISECONDS.toSeconds(timeInMillis) % 60;
                    timeStr = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
                } catch (NumberFormatException e) {
                    timeStr = historyItem.timeUsed;
                    Log.w(TAG, "Không thể parse timeUsed: " + historyItem.timeUsed);
                }
            }
            holder.tvTimeUsed.setText(timeStr); // Chỉ hiển thị thời gian
        }

        // ✅ Hiển thị ảnh vẽ (nếu có và bạn muốn)
        if (holder.ivAttemptDrawing != null && historyItem.userDrawingPath != null && !historyItem.userDrawingPath.isEmpty()) {
            File imgFile = new File(historyItem.userDrawingPath);
            if(imgFile.exists()){
                Glide.with(context)
                        .load(imgFile)
                        .placeholder(R.drawable.ic_image_placeholder) // Ảnh chờ
                        .error(R.drawable.ic_image_placeholder) // Ảnh lỗi
                        .into(holder.ivAttemptDrawing);
            } else {
                holder.ivAttemptDrawing.setImageResource(R.drawable.ic_image_placeholder); // Ảnh mặc định nếu file không tồn tại
                Log.w(TAG, "Ảnh vẽ không tồn tại: " + historyItem.userDrawingPath);
            }
        } else if (holder.ivAttemptDrawing != null) {
            holder.ivAttemptDrawing.setImageResource(R.drawable.ic_image_placeholder); // Ảnh mặc định nếu không có path
        }
    }

    @Override
    public int getItemCount() {
        return historyList != null ? historyList.size() : 0;
    }

    // ✅ ViewHolder đã chỉnh sửa khớp với item_his_detail.xml
    public static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvTaskName, tvTimeUsed, tvScore;
        ImageView ivAttemptDrawing; // Thêm ImageView

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            try {
                // Sử dụng ID từ layout item_his_detail.xml
                tvTaskName = itemView.findViewById(R.id.tvAttemptIndex); // TextView này sẽ hiển thị tên Task
                tvTimeUsed = itemView.findViewById(R.id.tvAttemptTime);
                tvScore = itemView.findViewById(R.id.tvAttemptScore);
                ivAttemptDrawing = itemView.findViewById(R.id.ivAttemptDrawing); // Ánh xạ ImageView

            } catch(Exception e) {
                Log.e("HistoryViewHolder", "Lỗi tìm view trong item_his_detail", e);
            }
        }
    }
}