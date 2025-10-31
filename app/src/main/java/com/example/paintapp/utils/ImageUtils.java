package com.example.paintapp.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;

/**
 * Tạo lineart trắng đen cơ bản chỉ bằng Android API.
 * Không cần OpenCV.
 */
public class ImageUtils {

    public static Bitmap toLineart(Bitmap src) {
        if (src == null) return null;

        // 1️⃣ Chuyển sang grayscale
        Bitmap gray = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(gray);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0);
        Paint p = new Paint();
        p.setColorFilter(new ColorMatrixColorFilter(cm));
        c.drawBitmap(src, 0, 0, p);

        // 2️⃣ Tạo ảnh viền đen bằng phép tính chênh lệch giữa pixel kề nhau
        Bitmap edge = Bitmap.createBitmap(gray.getWidth(), gray.getHeight(), Bitmap.Config.ARGB_8888);
        for (int y = 1; y < gray.getHeight() - 1; y++) {
            for (int x = 1; x < gray.getWidth() - 1; x++) {
                int c1 = gray.getPixel(x, y);
                int c2 = gray.getPixel(x + 1, y);
                int c3 = gray.getPixel(x, y + 1);

                int diff = Math.abs(Color.red(c1) - Color.red(c2)) + Math.abs(Color.red(c1) - Color.red(c3));
                diff = Math.min(255, diff * 3);

                int edgeColor = Color.rgb(255 - diff, 255 - diff, 255 - diff); // viền đen nền trắng
                edge.setPixel(x, y, edgeColor);
            }
        }

        return edge;
    }
}
