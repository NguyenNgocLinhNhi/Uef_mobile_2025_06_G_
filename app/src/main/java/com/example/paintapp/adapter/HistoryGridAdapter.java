package com.example.paintapp.adapter;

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
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskSummary;

import java.io.File;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class HistoryGridAdapter extends RecyclerView.Adapter<HistoryGridAdapter.HistoryViewHolder> {

    public interface OnHistoryClickListener {
        void onClick(TaskSummary summary);
    }

    private List<TaskSummary> historyList;
    private final OnHistoryClickListener listener;

    public HistoryGridAdapter(List<TaskSummary> historyList, OnHistoryClickListener listener) {
        this.historyList = historyList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Sử dụng layout item_history_grid.xml bạn đã cung cấp
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history_grid, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        TaskSummary summary = historyList.get(position);
        holder.bind(summary, listener);
    }

    @Override
    public int getItemCount() {
        return historyList != null ? historyList.size() : 0;
    }

    public void updateList(List<TaskSummary> newList) {
        this.historyList = newList;
        notifyDataSetChanged();
    }

    public static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvTaskName;
        ImageView imgThumbnail;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            // Ánh xạ các view từ item_history_grid.xml
            tvTaskName = itemView.findViewById(R.id.tvTaskNameSmall);
            imgThumbnail = itemView.findViewById(R.id.imgThumbnail);
        }

        // Tách hàm bind để xử lý logic tô màu
        public void bind(final TaskSummary summary, final OnHistoryClickListener listener) {
            tvTaskName.setText(summary.name);
            imgThumbnail.setImageResource(R.drawable.ic_image_placeholder); // Ảnh chờ

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(summary);
                }
            });

            // Xử lý tô màu cho ảnh
            if (summary.imagePath != null && summary.colorPalette != null && !summary.colorPalette.isEmpty()) {
                String firstColorHex = summary.colorPalette.split(",")[0].trim();
                try {
                    int colorToFill = Color.parseColor(firstColorHex);
                    // Chạy tô màu trên luồng nền để không lag UI
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        Bitmap coloredBitmap = createFloodFillPreview(summary.imagePath, colorToFill);
                        itemView.post(() -> {
                            if (coloredBitmap != null) {
                                imgThumbnail.setImageBitmap(coloredBitmap);
                            } else {
                                // Nếu tô màu lỗi, hiển thị ảnh gốc
                                Glide.with(itemView.getContext()).load(new File(summary.imagePath)).into(imgThumbnail);
                            }
                        });
                    });
                } catch (Exception e) {
                    // Nếu màu không hợp lệ, hiển thị ảnh gốc
                    Glide.with(itemView.getContext()).load(new File(summary.imagePath)).into(imgThumbnail);
                }
            } else if (summary.imagePath != null) {
                // Nếu không có bảng màu, hiển thị ảnh gốc
                Glide.with(itemView.getContext()).load(new File(summary.imagePath)).into(imgThumbnail);
            }
        }

        /**
         * Thuật toán tô màu bên trong viền đen (không lem)
         */
        private Bitmap createFloodFillPreview(String imagePath, int fillColor) {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inMutable = true;
                Bitmap bitmap = BitmapFactory.decodeFile(imagePath, options);
                if (bitmap == null) return null;

                int width = bitmap.getWidth();
                int height = bitmap.getHeight();
                Point startPoint = new Point(width / 2, height / 2); // Bắt đầu từ giữa ảnh

                // Nếu điểm bắt đầu là màu tối (viền đen), không tô
                if (Color.red(bitmap.getPixel(startPoint.x, startPoint.y)) < 200) {
                    return bitmap;
                }

                Queue<Point> queue = new LinkedList<>();
                queue.add(startPoint);

                while (!queue.isEmpty()) {
                    Point p = queue.poll();
                    int x = p.x;
                    int y = p.y;

                    // Bỏ qua nếu điểm ra ngoài biên
                    if (x < 0 || x >= width || y < 0 || y >= height) continue;

                    int currentColor = bitmap.getPixel(x, y);

                    // Chỉ tô những pixel màu trắng hoặc rất sáng
                    if (Color.red(currentColor) > 200 && Color.green(currentColor) > 200 && Color.blue(currentColor) > 200) {
                        bitmap.setPixel(x, y, fillColor);
                        // Thêm các điểm lân cận vào hàng đợi
                        queue.add(new Point(x + 1, y));
                        queue.add(new Point(x - 1, y));
                        queue.add(new Point(x, y + 1));
                        queue.add(new Point(x, y - 1));
                    }
                }
                return bitmap;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
    }
}