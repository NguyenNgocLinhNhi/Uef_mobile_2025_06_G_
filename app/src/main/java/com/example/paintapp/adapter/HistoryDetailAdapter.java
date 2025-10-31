package com.example.paintapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.model.TaskDetailDone;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class HistoryDetailAdapter extends RecyclerView.Adapter<HistoryDetailAdapter.HistoryDetailViewHolder> {

    private final List<TaskDetailDone> attemptList;

    public HistoryDetailAdapter(List<TaskDetailDone> attemptList) {
        this.attemptList = attemptList;
    }

    @NonNull
    @Override
    public HistoryDetailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history_row, parent, false);
        return new HistoryDetailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryDetailViewHolder holder, int position) {
        TaskDetailDone attempt = attemptList.get(position);
        holder.bind(attempt, position + 1);
    }

    @Override
    public int getItemCount() {
        return attemptList != null ? attemptList.size() : 0;
    }

    static class HistoryDetailViewHolder extends RecyclerView.ViewHolder {
        TextView tvIndex, tvTime, tvScore;
        ImageView ivDrawing;

        public HistoryDetailViewHolder(@NonNull View itemView) {
            super(itemView);
            tvIndex = itemView.findViewById(R.id.tvAttemptIndex);
            tvTime = itemView.findViewById(R.id.tvAttemptTime);
            tvScore = itemView.findViewById(R.id.tvAttemptScore);
            ivDrawing = itemView.findViewById(R.id.ivAttemptDrawing);
        }

        void bind(TaskDetailDone attempt, int index) {
            tvIndex.setText(String.valueOf(index));
            tvScore.setText(String.valueOf(attempt.score));

            try {
                long timeInMillis = Long.parseLong(attempt.timeUsed);
                long minutes = TimeUnit.MILLISECONDS.toMinutes(timeInMillis);
                long seconds = TimeUnit.MILLISECONDS.toSeconds(timeInMillis) % 60;
                tvTime.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
            } catch (NumberFormatException e) {
                tvTime.setText(attempt.timeUsed);
            }

            // ✅ CHỈ CẦN HIỂN THỊ ẢNH TRỰC TIẾP
            if (attempt.userDrawingPath != null && !attempt.userDrawingPath.isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(new File(attempt.userDrawingPath))
                        .into(ivDrawing);
            } else {
                ivDrawing.setImageResource(R.drawable.ic_image_placeholder);
            }
        }
    }
}