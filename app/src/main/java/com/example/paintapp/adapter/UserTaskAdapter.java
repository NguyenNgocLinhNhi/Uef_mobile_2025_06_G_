package com.example.paintapp.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Point;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.repository.ShapeRepository;
import com.example.paintapp.ui.user.task.TaskDetailActivity;
import com.example.paintapp.ui.user.task.TaskDetailDoneActivity; // ✅ ĐÍCH ĐẾN ĐÃ ĐƯỢC SỬA LẠI
import com.example.paintapp.utils.SessionManager;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class UserTaskAdapter extends RecyclerView.Adapter<UserTaskAdapter.TaskViewHolder> {

    private final List<TaskAdmin> taskList = new ArrayList<>();
    private final ShapeRepository shapeRepository;
    private final SessionManager sessionManager;
    private final AppDatabase db;
    private final Context context;

    public UserTaskAdapter(Context context) {
        this.context = context;
        this.shapeRepository = new ShapeRepository(context);
        this.sessionManager = new SessionManager(context);
        this.db = AppDatabase.getInstance(context);
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(taskList.get(position), shapeRepository, db, sessionManager, context);
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    public void updateList(List<TaskAdmin> newList) {
        taskList.clear();
        if (newList != null) taskList.addAll(newList);
        notifyDataSetChanged();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        ImageView imgTaskPreview;
        TextView tvTaskName, tvTaskStatus;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            imgTaskPreview = itemView.findViewById(R.id.imgTaskPreview);
            tvTaskName = itemView.findViewById(R.id.tvTaskName);
            tvTaskStatus = itemView.findViewById(R.id.tvTaskStatus);
        }

        public void bind(TaskAdmin task,
                         ShapeRepository shapeRepo,
                         AppDatabase db,
                         SessionManager sessionManager,
                         Context context) {

            tvTaskName.setText(task.name);
            imgTaskPreview.setImageResource(R.drawable.ic_image_placeholder);
            tvTaskStatus.setText("Đang tải...");
            tvTaskStatus.setTextColor(Color.GRAY);

            AppDatabase.databaseWriteExecutor.execute(() -> {
                String userEmail = sessionManager.getUserEmail();
                Integer bestScore = db.taskDetailDoneDao().getBestScore(userEmail, task.id);
                final boolean isCompleted = bestScore != null && bestScore > 0;

                itemView.post(() -> {
                    if (isCompleted) {
                        tvTaskStatus.setText("✅ Đã hoàn thành");
                        // Bạn cần có màu green trong file res/values/colors.xml
                        tvTaskStatus.setTextColor(ContextCompat.getColor(context, R.color.purple_700));
                    } else {
                        tvTaskStatus.setText("⏳ Chưa hoàn thành");
                        tvTaskStatus.setTextColor(Color.GRAY);
                    }

                    // ✅ LOGIC ĐIỀU HƯỚNG ĐÃ SỬA LẠI HOÀN TOÀN
                    itemView.setOnClickListener(v -> {
                        Intent intent;
                        if (isCompleted) {
                            // Nếu ĐÃ hoàn thành, mở màn hình TỔNG KẾT
                            intent = new Intent(context, TaskDetailDoneActivity.class);
                        } else {
                            // Nếu CHƯA hoàn thành, mở màn hình chi tiết để CHƠI
                            intent = new Intent(context, TaskDetailActivity.class);
                        }
                        // Luôn gửi ID theo cách này
                        intent.putExtra("TASK_ADMIN_ID", task.id);
                        context.startActivity(intent);
                    });
                });

                // === Load ảnh và tô màu (Giữ nguyên) ===
                Shape shape = shapeRepo.getShapeById(task.shapeId);
                if (shape != null && shape.imagePath != null
                        && task.colorPalette != null && !task.colorPalette.isEmpty()) {

                    String firstColorHex = task.colorPalette.split(",")[0].trim();
                    int colorToFill;
                    try {
                        colorToFill = Color.parseColor(firstColorHex);
                    } catch (Exception e) {
                        colorToFill = Color.LTGRAY; // fallback an toàn
                    }

                    Bitmap preview = createFloodFillPreview(shape.imagePath, colorToFill);
                    if (preview != null) {
                        itemView.post(() -> imgTaskPreview.setImageBitmap(preview));
                    }
                }
            });
        }

        // === Flood fill chỉ tô trong line, không lem ===
        private Bitmap createFloodFillPreview(String imagePath, int newColor) {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inMutable = true;
                Bitmap bitmap = BitmapFactory.decodeFile(imagePath, options);
                if (bitmap == null) return null;

                int width = bitmap.getWidth();
                int height = bitmap.getHeight();

                int startX = width / 2;
                int startY = height / 2;

                int targetColor = bitmap.getPixel(startX, startY);
                if (isBoundary(targetColor) || targetColor == newColor) return bitmap;

                boolean[][] visited = new boolean[width][height];
                Queue<Point> queue = new LinkedList<>();
                queue.add(new Point(startX, startY));

                while (!queue.isEmpty()) {
                    Point p = queue.poll();
                    int x = p.x, y = p.y;
                    if (x < 0 || y < 0 || x >= width || y >= height) continue;
                    if (visited[x][y]) continue;

                    int currentColor = bitmap.getPixel(x, y);
                    if (isBoundary(currentColor)) continue;

                    // Chỉ tô vùng sáng (nền trắng)
                    int brightness = (Color.red(currentColor) + Color.green(currentColor) + Color.blue(currentColor)) / 3;
                    if (brightness < 200) continue;

                    bitmap.setPixel(x, y, newColor);
                    visited[x][y] = true;

                    queue.add(new Point(x + 1, y));
                    queue.add(new Point(x - 1, y));
                    queue.add(new Point(x, y + 1));
                    queue.add(new Point(x, y - 1));
                }

                return bitmap;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        private boolean isBoundary(int color) {
            int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
            return (r < 80 && g < 80 && b < 80); // viền đen đậm
        }
    }
}