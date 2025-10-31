package com.example.paintapp.adapter; // Ensure this package is correct

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Point;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

// Import File
import com.example.paintapp.R; // Ensure R is imported correctly
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.repository.ShapeRepository;

import java.io.File; // Import File
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class TaskAdminAdapter extends RecyclerView.Adapter<TaskAdminAdapter.TaskViewHolder> {

    private List<TaskAdmin> taskList = new ArrayList<>();
    private final OnItemClickListener listener;
    private final ShapeRepository shapeRepository;
    private final Context context; // Add context
    private static final String TAG = "TaskAdminAdapter";

    public interface OnItemClickListener {
        void onEditClick(TaskAdmin task);
        void onDeleteClick(TaskAdmin task);
    }

    // Constructor now takes Context
    public TaskAdminAdapter(OnItemClickListener listener, Context context) {
        this.listener = listener;
        this.shapeRepository = new ShapeRepository(context);
        this.context = context.getApplicationContext(); // Store application context
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_task, parent, false); // Use your item_task layout
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        TaskAdmin task = taskList.get(position);
        if (task != null) { // Check if task data is null
            holder.bind(task, listener, shapeRepository, context); // Pass context
        } else {
            Log.w(TAG, "Task at position " + position + " is null.");
        }
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    public void updateList(List<TaskAdmin> newList) {
        this.taskList.clear();
        if (newList != null) {
            this.taskList.addAll(newList);
        }
        notifyDataSetChanged();
    }

    // --- ViewHolder ---
    static class TaskViewHolder extends RecyclerView.ViewHolder {
        ImageView imgTaskPreview;
        TextView tvTaskName, tvTaskCategory, tvTaskTime; // Include tvTaskTime
        Button btnEdit, btnDelete;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            // Find views by ID
            imgTaskPreview = itemView.findViewById(R.id.imgTaskPreview);
            tvTaskName = itemView.findViewById(R.id.tvTaskName);
            tvTaskCategory = itemView.findViewById(R.id.tvTaskCategory);
            tvTaskTime = itemView.findViewById(R.id.tvTaskTime); // Find the time TextView
            btnEdit = itemView.findViewById(R.id.btnEditTask);
            btnDelete = itemView.findViewById(R.id.btnDeleteTask);

            // ✅ IMMEDIATE NULL CHECK - This will crash early if an ID is wrong
            if (imgTaskPreview == null) throw new RuntimeException("XML Error: ID 'imgTaskPreview' not found in item_task.xml");
            if (tvTaskName == null) throw new RuntimeException("XML Error: ID 'tvTaskName' not found in item_task.xml");
            if (tvTaskCategory == null) throw new RuntimeException("XML Error: ID 'tvTaskCategory' not found in item_task.xml");
            if (tvTaskTime == null) throw new RuntimeException("XML Error: ID 'tvTaskTime' not found in item_task.xml"); // Check this one carefully!
            if (btnEdit == null) throw new RuntimeException("XML Error: ID 'btnEditTask' not found in item_task.xml");
            if (btnDelete == null) throw new RuntimeException("XML Error: ID 'btnDeleteTask' not found in item_task.xml");
        }

        // Add Context parameter
        public void bind(final TaskAdmin task,
                         final OnItemClickListener listener,
                         final ShapeRepository shapeRepo,
                         final Context context) {

            tvTaskName.setText(task.name != null ? task.name : "N/A");
            tvTaskCategory.setText("Phân loại: " + (task.category != null ? task.category : "Chưa rõ"));

            // ✅ Hiển thị thời gian theo định dạng mới
            if (tvTaskTime != null) {
                if (task.timerType != null) {
                    if ("Count Down".equalsIgnoreCase(task.timerType) && task.timerDuration > 0) {
                        // Định dạng Count Down
                        tvTaskTime.setText("Count Down - " + task.timerDuration + " giây");
                        tvTaskTime.setVisibility(View.VISIBLE);
                    } else if ("Count Up".equalsIgnoreCase(task.timerType)) {
                        // Định dạng Count Up (không cần hiển thị giây vì nó đếm lên)
                        tvTaskTime.setText("Count Up - " + task.timerDuration + " giây"); // Chỉ hiển thị Count Up
                        tvTaskTime.setVisibility(View.VISIBLE);
                    } else {
                        // Trường hợp timerType không hợp lệ
                        tvTaskTime.setText("Thời gian: N/A");
                        tvTaskTime.setVisibility(View.VISIBLE); // Hoặc GONE
                    }
                } else {
                    // Trường hợp timerType là null
                    tvTaskTime.setText("Thời gian: N/A");
                    tvTaskTime.setVisibility(View.VISIBLE); // Hoặc GONE
                }
            }


            // Set button click listeners (check listener null safety)
            if (listener != null) {
                btnEdit.setOnClickListener(v -> listener.onEditClick(task));
                btnDelete.setOnClickListener(v -> listener.onDeleteClick(task));
            }

            // Load and color the preview image in the background
            loadAndColorPreview(task, shapeRepo, context); // Pass context
        }

        // Add Context parameter
        private void loadAndColorPreview(final TaskAdmin task, final ShapeRepository shapeRepo, final Context context) {
            // Set placeholder image
            try {
                imgTaskPreview.setImageResource(R.drawable.ic_image_placeholder); // Ensure ic_placeholder exists
            } catch (Exception e) {
                Log.e(TAG, "Error setting placeholder image", e);
                // Optionally set a background color as fallback
                imgTaskPreview.setBackgroundColor(Color.LTGRAY);
            }


            AppDatabase.databaseWriteExecutor.execute(() -> {
                Bitmap previewBitmap = null;
                String imagePath = null;

                try {
                    if (task.shapeId <= 0) {
                        Log.w(TAG, "Task " + (task.name != null ? task.name : "ID:" + task.id) + " invalid shapeId: " + task.shapeId);
                        setImageViewResourceOnUiThread(R.drawable.ic_image_placeholder, context); // Set error image
                        return;
                    }

                    Shape shape = shapeRepo.getShapeById(task.shapeId);
                    if (shape == null || shape.imagePath == null || shape.imagePath.isEmpty()) {
                        Log.w(TAG, "Shape not found or no image path for shapeId: " + task.shapeId);
                        setImageViewResourceOnUiThread(R.drawable.ic_image_placeholder, context);
                        return;
                    }
                    imagePath = shape.imagePath;

                    File imgFile = new File(imagePath);
                    if (!imgFile.exists() || !imgFile.canRead()) {
                        Log.e(TAG, "Shape image file not found or unreadable: " + imagePath);
                        setImageViewResourceOnUiThread(R.drawable.ic_image_placeholder, context);
                        return;
                    }

                    // If no color palette, load original image
                    if (task.colorPalette == null || task.colorPalette.isEmpty()) {
                        Log.w(TAG, "Task " + task.name + " has no color palette. Loading original.");
                        previewBitmap = BitmapFactory.decodeFile(imagePath);
                    } else { // Has palette -> attempt coloring
                        String firstColorHex = task.colorPalette.split(",")[0].trim();
                        int colorToFill;
                        try {
                            colorToFill = Color.parseColor(firstColorHex);
                        } catch (IllegalArgumentException e) {
                            Log.e(TAG, "Invalid hex color: " + firstColorHex, e);
                            colorToFill = Color.LTGRAY;
                        }

                        previewBitmap = createSmoothFloodFillPreview(imagePath, colorToFill);

                        // If coloring failed, try loading original
                        if (previewBitmap == null) {
                            Log.w(TAG, "Flood fill failed for " + imagePath + ", trying original.");
                            previewBitmap = BitmapFactory.decodeFile(imagePath);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error processing preview for task " + (task.name != null ? task.name : "ID:" + task.id), e);
                    setImageViewResourceOnUiThread(R.drawable.ic_image_placeholder, context); // Set error on any exception
                    return; // Stop processing this item
                } finally {
                    // --- Update UI on Main Thread ---
                    final Bitmap finalBitmap = previewBitmap;
                    // Use itemView.post for safety
                    if (itemView != null) {
                        itemView.post(() -> {
                            // Double check imgTaskPreview hasn't become null
                            if (imgTaskPreview != null) {
                                if (finalBitmap != null) {
                                    imgTaskPreview.setImageBitmap(finalBitmap);
                                } else {
                                    Log.w(TAG, "Final bitmap is null for " + (task.name != null ? task.name : "ID:" + task.id) + ". Setting error image.");
                                    // Ensure ic_error drawable exists
                                    try {
                                        imgTaskPreview.setImageResource(R.drawable.ic_image_placeholder);
                                    } catch (Exception e) {
                                        Log.e(TAG, "Error setting error image resource", e);
                                        imgTaskPreview.setBackgroundColor(Color.RED); // Fallback color
                                    }
                                }
                            } else {
                                Log.e(TAG, "imgTaskPreview became null before UI update.");
                            }
                        });
                    }
                } // End finally block

            }); // End Executor
        }

        // Helper to update ImageView safely from background thread
        private void setImageViewResourceOnUiThread(final int resId, final Context context) {
            if (itemView != null) {
                itemView.post(() -> {
                    if (imgTaskPreview != null) {
                        try {
                            imgTaskPreview.setImageResource(resId);
                        } catch (Exception e) {
                            Log.e(TAG, "Error setting image resource " + resId, e);
                            // Maybe set background color as ultimate fallback
                            imgTaskPreview.setBackgroundColor(Color.GRAY);
                        }
                    }
                });
            }
        }


        // === SMOOTH FLOOD FILL ===
        // (Keep createSmoothFloodFillPreview, findValidStartPoint, shouldFill, isBoundary, blendColors unchanged from previous version)
        private Bitmap createSmoothFloodFillPreview(String imagePath, int newColor) {
            Bitmap bitmap = null;
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inMutable = true;
                bitmap = BitmapFactory.decodeFile(imagePath, options);
                if (bitmap == null) { Log.e(TAG, "Failed decode: " + imagePath); return null; }

                int width = bitmap.getWidth(); int height = bitmap.getHeight();
                Point start = findValidStartPoint(bitmap);
                if (start == null) { Log.w(TAG, "No valid start point: "+ imagePath); return bitmap; } // Return original

                int targetColor = bitmap.getPixel(start.x, start.y);
                if (isBoundary(targetColor) || targetColor == newColor) { return bitmap; }

                boolean[][] visited = new boolean[width][height];
                Queue<Point> queue = new LinkedList<>();
                queue.add(start);
                visited[start.x][start.y] = true;

                int[] pixels = new int[width * height];
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

                while (!queue.isEmpty()) {
                    Point p = queue.poll();
                    int x = p.x; int y = p.y;
                    int currentIndex = y * width + x;

                    if (pixels[currentIndex] != newColor) { pixels[currentIndex] = newColor; }

                    int[] dx = {0, 0, 1, -1}; int[] dy = {1, -1, 0, 0};
                    for (int i = 0; i < 4; i++) {
                        int nextX = x + dx[i]; int nextY = y + dy[i];
                        if (nextX >= 0 && nextX < width && nextY >= 0 && nextY < height) {
                            if (!visited[nextX][nextY]) {
                                int neighborIndex = nextY * width + nextX;
                                int neighborColor = pixels[neighborIndex];
                                if (!isBoundary(neighborColor) && neighborColor != newColor && shouldFill(neighborColor, targetColor)) {
                                    visited[nextX][nextY] = true;
                                    queue.add(new Point(nextX, nextY));
                                } else {
                                    visited[nextX][nextY] = true; // Mark boundary/filled as visited too
                                }
                            }
                        }
                    }
                }
                // Create a new bitmap from modified pixels
                Bitmap resultBitmap = Bitmap.createBitmap(width, height, bitmap.getConfig());
                resultBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
                // Consider recycling original bitmap if memory is an issue
                // if (bitmap != resultBitmap && !bitmap.isRecycled()) { bitmap.recycle(); }
                return resultBitmap;
            } catch (OutOfMemoryError oom) {
                Log.e(TAG, "OutOfMemoryError during flood fill", oom);
                return null; // Return null
            } catch (Exception e) {
                Log.e(TAG, "Exception during flood fill preview", e);
                return null; // Return null
            }
        }

        private Point findValidStartPoint(Bitmap bitmap) {
            int width = bitmap.getWidth(); int height = bitmap.getHeight();
            int centerX = width / 2; int centerY = height / 2;
            for (int offset = 0; offset < Math.min(centerX, centerY); offset++) {
                int[][] pointsToCheck = { {centerX + offset, centerY}, {centerX - offset, centerY}, {centerX, centerY + offset}, {centerX, centerY - offset}, {centerX + offset, centerY + offset}, {centerX - offset, centerY - offset}, {centerX + offset, centerY - offset}, {centerX - offset, centerY + offset} };
                for(int[] p : pointsToCheck){
                    int x = p[0]; int y = p[1];
                    if(x >= 0 && x < width && y >= 0 && y < height){
                        try { if (!isBoundary(bitmap.getPixel(x,y))){ return new Point(x,y); } }
                        catch (Exception e) { /* Ignore pixel read errors */ }
                    }
                }
            }
            Log.w(TAG,"Could not find non-boundary start point"); return null;
        }

        private boolean shouldFill(int neighborColor, int targetColor) {
            int threshold = 200; int r = Color.red(neighborColor); int g = Color.green(neighborColor); int b = Color.blue(neighborColor); int avgBrightness = (r + g + b) / 3; return avgBrightness > threshold;
        }

        private boolean isBoundary(int color) {
            int r = Color.red(color); int g = Color.green(color); int b = Color.blue(color); return (Color.alpha(color) > 128 && r < 80 && g < 80 && b < 80);
        }

        private int blendColors(int baseColor, int fillColor, float alpha) { /* Unchanged */
            int r = (int) (Color.red(fillColor) * alpha + Color.red(baseColor) * (1 - alpha)); int g = (int) (Color.green(fillColor) * alpha + Color.green(baseColor) * (1 - alpha)); int b = (int) (Color.blue(fillColor) * alpha + Color.blue(baseColor) * (1 - alpha)); return Color.rgb(r, g, b);
        }
    }
}