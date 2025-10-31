package com.example.paintapp.utils;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * PasswordUtils:
 *  - Hỗ trợ sinh "salt" ngẫu nhiên cho mỗi user.
 *  - Băm (hash) mật khẩu bằng PBKDF2WithHmacSHA256.
 *  - Kiểm tra mật khẩu nhập vào có khớp với mật khẩu lưu trong DB hay không.
 *
 *  Mục tiêu: Bảo mật tài khoản người dùng (không lưu mật khẩu dạng plain text)
 */
public class PasswordUtils {

    /**
     * Tạo salt ngẫu nhiên (chuỗi byte 16 bytes → mã hóa Base64)
     * - Salt giúp tránh việc hai user có cùng password sẽ có hash giống nhau.
     */
    public static String generateSalt() {
        try {
            byte[] salt = new byte[16];
            SecureRandom random = new SecureRandom();
            random.nextBytes(salt); // sinh ngẫu nhiên 16 bytes
            return Base64.encodeToString(salt, Base64.NO_WRAP); // trả về dạng chuỗi Base64
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Băm mật khẩu bằng thuật toán PBKDF2WithHmacSHA256.
     *
     * @param password   Mật khẩu người dùng (plaintext)
     * @param saltBase64 Salt đã mã hóa Base64
     * @return Chuỗi hash (mã hóa Base64)
     */
    public static String hashPassword(String password, String saltBase64) {
        try {
            // Giải mã salt từ Base64 sang byte[]
            byte[] salt = Base64.decode(saltBase64, Base64.NO_WRAP);

            // Sử dụng thuật toán PBKDF2 để sinh ra hash 256-bit
            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 10000, 256);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();

            // Trả về hash dạng Base64 (để lưu trong DB)
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Kiểm tra mật khẩu nhập vào có đúng không.
     * - So sánh hash của inputPassword với hash lưu trong DB.
     */
    public static boolean verifyPassword(String inputPassword, String storedHashBase64, String saltBase64) {
        String inputHash = hashPassword(inputPassword, saltBase64); // băm lại mật khẩu nhập vào

        try {
            // So sánh 2 hash dưới dạng byte[]
            byte[] a = inputHash.getBytes("UTF-8");
            byte[] b = storedHashBase64.getBytes("UTF-8");

            // Dùng MessageDigest.isEqual để tránh timing attack (bảo mật hơn)
            return MessageDigest.isEqual(a, b);
        } catch (Exception e) {
            return false;
        }
    }
}
