package com.example.paintapp.ui.user.task;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class CanvasView extends View {

    // --- BITMAPS & CANVASES ---
    private Bitmap lineartBitmap;     // Ảnh viền đen gốc (nền trắng)
    private Bitmap userBitmap;        // Nơi lưu các nét vẽ đã hoàn thành
    private Canvas userCanvas;        // Canvas để vẽ lên userBitmap
    private Bitmap maskBitmap;        // Mask: TRONG SUỐT ở viền/ngoài, TRẮNG ở trong
    private Bitmap bufferBitmap;      // Buffer tạm để vẽ và áp dụng mask
    private Canvas bufferCanvas;      // Canvas để vẽ lên bufferBitmap

    // --- VẼ ---
    private Stroke currentStroke;     // Nét đang vẽ
    private float lastX, lastY;

    // --- CÀI ĐẶT BÚT VẼ ---
    private int strokeWidth = 20;
    private int strokeColor = Color.RED;
    private boolean isEraser = false;

    // --- PAINT OBJECTS ---
    private Paint maskPaint; // Paint đặc biệt để áp dụng mask

    public CanvasView(Context context) {
        super(context);
        init();
    }

    public CanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        // Paint để áp dụng mask, dùng Xfermode DST_IN
        // DST_IN: Chỉ giữ lại phần của Destination (nét vẽ) mà giao với Source (mask)
        maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    // ================== CÁC HÀM CÔNG KHAI ĐỂ ACTIVITY GỌI ==================

    public void setLineartBitmap(Bitmap bmp) {
        if (bmp == null) return;
        lineartBitmap = bmp.copy(Bitmap.Config.ARGB_8888, false); // Chỉ cần copy, không cần mutable

        userBitmap = Bitmap.createBitmap(bmp.getWidth(), bmp.getHeight(), Bitmap.Config.ARGB_8888);
        userCanvas = new Canvas(userBitmap);
        userCanvas.drawColor(Color.TRANSPARENT); // Nền của nét vẽ phải trong suốt

        bufferBitmap = Bitmap.createBitmap(bmp.getWidth(), bmp.getHeight(), Bitmap.Config.ARGB_8888);
        bufferCanvas = new Canvas(bufferBitmap);

        // Tạo mask chính xác từ ảnh lineart
        createMaskFromLineart(bmp);

        invalidate();
    }

    /** Đổi màu bút vẽ (nhận HEX string từ ColoringActivity) */
    public void setStrokeColor(String hexColor) {
        try {
            strokeColor = Color.parseColor(hexColor);
            isEraser = false;
        } catch (Exception e) {
            strokeColor = Color.BLACK;
        }
    }

    /** Đổi kích thước bút vẽ (nhận float từ SeekBar) */
    public void setStrokeWidth(float w) {
        strokeWidth = (int) w;
        if (strokeWidth < 1) strokeWidth = 1;
    }

    /** Kích hoạt cục tẩy */
    public void enableEraser(boolean enable) {
        isEraser = enable;
    }

    /** Lấy ảnh người dùng vẽ để chấm điểm */
    public Bitmap getUserBitmap() {
        return this.userBitmap;
    }

    /** Lấy ảnh mask "khuôn" để chấm điểm */
    public Bitmap getMaskBitmap() {
        return this.maskBitmap;
    }

    /** HÀM MỚI: Reset lại canvas về trạng thái trống */
    public void resetCanvas() {
        if (userBitmap == null || userCanvas == null) return;

        // Xóa sạch userBitmap (nơi lưu các nét đã vẽ)
        userBitmap.eraseColor(Color.TRANSPARENT);

        // Hủy nét đang vẽ (nếu có)
        currentStroke = null;

        // Yêu cầu vẽ lại
        invalidate();
    }

    // ================== LOGIC VẼ VÀ HIỂN THỊ ==================

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (lineartBitmap == null || maskBitmap == null) return;

        // --- 1. Tính toán tỷ lệ co giãn ---
        float scale = Math.min(
                (float) getWidth() / lineartBitmap.getWidth(),
                (float) getHeight() / lineartBitmap.getHeight()
        );
        float dx = (getWidth() - lineartBitmap.getWidth() * scale) / 2f;
        float dy = (getHeight() - lineartBitmap.getHeight() * scale) / 2f;

        // --- 2. VẼ VÀO BUFFER TẠM ---
        // Xóa sạch buffer về trong suốt
        bufferCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);

        // Vẽ các nét đã lưu (userBitmap) vào buffer
        bufferCanvas.drawBitmap(userBitmap, 0, 0, null);

        // Vẽ nét đang vẽ (currentStroke) vào buffer
        if (currentStroke != null) {
            bufferCanvas.drawPath(currentStroke.path, currentStroke.paint);
        }

        // --- 3. ÁP DỤNG MASK ĐỂ CẮT GỌT NÉT VẼ ---
        // bufferBitmap (DST) sẽ được giữ lại ở những nơi maskBitmap (SRC) là opaque (Color.WHITE)
        // và bị xóa ở những nơi maskBitmap là transparent (Color.TRANSPARENT)
        bufferCanvas.drawBitmap(maskBitmap, 0, 0, maskPaint);

        // --- 4. HIỂN THỊ LÊN MÀN HÌNH ---
        canvas.save();
        canvas.translate(dx, dy);
        canvas.scale(scale, scale);

        // 4a. Vẽ ảnh lineart (nền trắng + viền đen) LÊN TRƯỚC
        canvas.drawBitmap(lineartBitmap, 0, 0, null);

        // 4b. Vẽ buffer (chỉ chứa màu đã được cắt gọt) LÊN TRÊN CÙNG
        canvas.drawBitmap(bufferBitmap, 0, 0, null);

        canvas.restore();
    }

    // ================== XỬ LÝ CHẠM TAY ==================

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (userCanvas == null || lineartBitmap == null || maskBitmap == null) return false;

        float scale = Math.min(
                (float) getWidth() / lineartBitmap.getWidth(),
                (float) getHeight() / lineartBitmap.getHeight()
        );
        float dx = (getWidth() - lineartBitmap.getWidth() * scale) / 2f;
        float dy = (getHeight() - lineartBitmap.getHeight() * scale) / 2f;
        float x = (e.getX() - dx) / scale;
        float y = (e.getY() - dy) / scale;

        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (!canDrawHere(x, y)) return false;

                currentStroke = new Stroke(isEraser ? Color.TRANSPARENT : strokeColor, strokeWidth, isEraser);
                currentStroke.path.moveTo(x, y);
                lastX = x;
                lastY = y;
                return true;

            case MotionEvent.ACTION_MOVE:
                if (currentStroke != null) {
                    currentStroke.path.quadTo(lastX, lastY, (x + lastX) / 2f, (y + lastY) / 2f);
                    lastX = x;
                    lastY = y;
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (currentStroke != null) {
                    currentStroke.path.lineTo(x, y);
                    // Vẽ nét hoàn chỉnh vào userBitmap để lưu lại
                    userCanvas.drawPath(currentStroke.path, currentStroke.paint);
                    currentStroke = null;
                    invalidate();
                }
                return true;
        }
        return true;
    }

    // ================== LOGIC TẠO MASK (ĐÚNG) ==================

    /** Tạo mask: TRẮNG bên trong, TRONG SUỐT bên ngoài và ở viền */
    private void createMaskFromLineart(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        // Mask phải là ARGB_8888 để chứa kênh Alpha
        maskBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);

        // Bước 1: Phân loại pixel
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = bmp.getPixel(x, y);
                float luminance = (Color.red(pixel) * 0.299f + Color.green(pixel) * 0.587f + Color.blue(pixel) * 0.114f) / 255f;

                if (luminance > 0.8f) {
                    maskBitmap.setPixel(x, y, Color.WHITE); // Vùng nền sáng -> Trắng (cho phép)
                } else {
                    maskBitmap.setPixel(x, y, Color.TRANSPARENT); // Vùng viền tối -> TRONG SUỐT (cấm)
                }
            }
        }
        // Bước 2: Tô TRONG SUỐT hết những vùng trắng nằm BÊN NGOÀI
        floodFillEdges(maskBitmap);
    }

    /** Dùng Flood Fill để tô TRONG SUỐT vùng nền bên ngoài */
    private void floodFillEdges(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();

        int targetColor = Color.WHITE;
        int fillColor = Color.TRANSPARENT;

        Queue<Point> queue = new LinkedList<>();

        for (int x = 0; x < w; x++) {
            if (bmp.getPixel(x, 0) == targetColor) queue.add(new Point(x, 0));
            if (bmp.getPixel(x, h - 1) == targetColor) queue.add(new Point(x, h - 1));
        }
        for (int y = 0; y < h; y++) {
            if (bmp.getPixel(0, y) == targetColor) queue.add(new Point(0, y));
            if (bmp.getPixel(w - 1, y) == targetColor) queue.add(new Point(w - 1, y));
        }

        while (!queue.isEmpty()) {
            Point p = queue.poll();
            if (p.x < 0 || p.y < 0 || p.x >= w || p.y >= h) continue;

            if (bmp.getPixel(p.x, p.y) == targetColor) {
                bmp.setPixel(p.x, p.y, fillColor); // Tô pixel trắng thành TRONG SUỐT

                queue.add(new Point(p.x + 1, p.y));
                queue.add(new Point(p.x - 1, p.y));
                queue.add(new Point(p.x, p.y + 1));
                queue.add(new Point(p.x, p.y - 1));
            }
        }
    }

    /** Kiểm tra xem có được phép vẽ tại tọa độ (x, y) không */
    private boolean canDrawHere(float x, float y) {
        int px = (int) x;
        int py = (int) y;
        if (px < 0 || py < 0 || px >= maskBitmap.getWidth() || py >= maskBitmap.getHeight()) return false;

        // Chỉ được vẽ nếu pixel trên mask là "đặc" (Opaque)
        // (Color.WHITE có alpha là 255)
        return Color.alpha(maskBitmap.getPixel(px, py)) > 200;
    }

    // ================== LỚP LƯU NÉT VẼ ==================

    private static class Stroke {
        Path path;
        Paint paint;

        Stroke(int color, int width, boolean isEraser) {
            path = new Path();
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(color);
            paint.setStrokeWidth(width);

            if (isEraser) {
                // Tẩy bằng cách vẽ MÀU TRONG SUỐT với mode CLEAR
                paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            }
        }
    }
}