package com.example.paintapp.utils;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.io.InputStream;
import java.security.MessageDigest;

public class FileUtils {
    /**
     * Tính toán chuỗi MD5 hash từ một Uri của file.
     * Dùng để tạo "dấu vân tay" cho ảnh, kiểm tra sự trùng lặp.
     */
    public static String getHashFromUri(Context context, Uri uri) {
        if (uri == null) return null;
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
            byte[] md5sum = digest.digest();
            StringBuilder hexString = new StringBuilder();
            for (byte b : md5sum) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    private static final String TAG = "FileUtils";
    public static String getBitmapHash(Context context, Uri uri) {
        if (uri == null) {
            Log.e(TAG, "getBitmapHash: Uri is null");
            return null;
        }

        InputStream is = null;
        try {
            // Lấy MessageDigest (MD5)
            MessageDigest md = MessageDigest.getInstance("MD5");

            // Mở luồng đọc file từ Uri
            is = context.getContentResolver().openInputStream(uri);
            if (is == null) {
                Log.e(TAG, "getBitmapHash: Unable to open InputStream for Uri: " + uri.toString());
                return null;
            }

            // Đọc file và cập nhật hash
            byte[] buffer = new byte[8192]; // 8KB buffer
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                md.update(buffer, 0, bytesRead);
            }

            // Lấy kết quả hash
            byte[] digest = md.digest();

            // Chuyển byte array sang chuỗi Hex
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();

        } catch (java.io.FileNotFoundException e) {
            Log.e(TAG, "File not found for hash: " + uri.toString(), e);
            return null;
        } catch (java.security.NoSuchAlgorithmException e) {
            Log.e(TAG, "MD5 algorithm not found", e);
            return null;
        } catch (java.io.IOException e) {
            Log.e(TAG, "IO error reading file for hash: " + uri.toString(), e);
            return null;
        } finally {
            // Luôn đóng InputStream
            if (is != null) {
                try {
                    is.close();
                } catch (java.io.IOException e) {
                    Log.e(TAG, "Error closing InputStream", e);
                }
            }
        }
    }
}