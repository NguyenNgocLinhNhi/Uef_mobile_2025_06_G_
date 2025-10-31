package com.example.paintapp.ui.auth;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.paintapp.R;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.User;
import com.example.paintapp.data.repository.UserRepository;
import com.example.paintapp.utils.PasswordUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class RegisterActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPassword, etRePassword, etYob;
    private RadioButton rbMale, rbFemale;
    private Button btnRegister;
    private UserRepository repo;
    private Calendar selectedDobCalendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etRePassword = findViewById(R.id.etRePassword);
        etYob = findViewById(R.id.etYob);
        rbMale = findViewById(R.id.rbMale);
        rbFemale = findViewById(R.id.rbFemale);
        btnRegister = findViewById(R.id.btnRegister);

        repo = new UserRepository(this);

        etYob.setFocusable(false);
        etYob.setClickable(true);
        etYob.setOnClickListener(v -> showDatePicker());

        btnRegister.setOnClickListener(v -> handleRegister());

        selectedDobCalendar.add(Calendar.YEAR, -18);
    }

    private void handleRegister() {
        String name = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        String rePass = etRePassword.getText().toString();
        String dobStr = etYob.getText().toString().trim();
        String gender = rbMale.isChecked() ? "Nam" : rbFemale.isChecked() ? "Nữ" : "";

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(pass)
                || TextUtils.isEmpty(rePass) || TextUtils.isEmpty(dobStr) || TextUtils.isEmpty(gender)) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!email.matches("^[a-zA-Z0-9._%+-]+@uef\\.edu\\.vn$")) {
            Toast.makeText(this, "Email phải có dạng abc@uef.edu.vn", Toast.LENGTH_SHORT).show();
            return;
        }

        if (pass.length() < 6) {
            Toast.makeText(this, "Mật khẩu phải có ít nhất 6 ký tự", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!pass.equals(rePass)) {
            Toast.makeText(this, "Mật khẩu không khớp", Toast.LENGTH_SHORT).show();
            return;
        }

        long dobTimestamp;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            sdf.setLenient(false);
            Date date = sdf.parse(dobStr);
            dobTimestamp = (date != null) ? date.getTime() : 0;
        } catch (ParseException e) {
            Toast.makeText(this, "Ngày sinh không hợp lệ (dd/MM/yyyy)", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dobTimestamp <= 0) {
            Toast.makeText(this, "Vui lòng chọn ngày sinh hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        String salt = PasswordUtils.generateSalt();
        User user = new User();
        user.fullName = name;
        user.email = email;
        user.salt = salt;
        user.passwordHash = PasswordUtils.hashPassword(pass, salt);
        user.role = "PLAYER";
        user.dobTimestamp = dobTimestamp;
        user.gender = gender;
        user.createdAt = System.currentTimeMillis();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            User existingUser = repo.getUserByEmail(email);
            if (existingUser != null) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Email đã tồn tại.", Toast.LENGTH_SHORT).show());
            } else {
                long newId = repo.insertUser(user);
                runOnUiThread(() -> {
                    if (newId > 0) {
                        Toast.makeText(this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show();

                        Intent resultIntent = new Intent();
                        resultIntent.putExtra("email", email);
                        resultIntent.putExtra("password", pass); // ✅ gửi password về Login
                        setResult(RESULT_OK, resultIntent);
                        finish();
                    } else {
                        Toast.makeText(this, "Đăng ký thất bại. Lỗi không xác định.", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void showDatePicker() {
        DatePickerDialog dp = new DatePickerDialog(this,
                (DatePicker view, int year, int month, int dayOfMonth) -> {
                    selectedDobCalendar.set(Calendar.YEAR, year);
                    selectedDobCalendar.set(Calendar.MONTH, month);
                    selectedDobCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    etYob.setText(sdf.format(selectedDobCalendar.getTime()));
                },
                selectedDobCalendar.get(Calendar.YEAR),
                selectedDobCalendar.get(Calendar.MONTH),
                selectedDobCalendar.get(Calendar.DAY_OF_MONTH));

        Calendar minDate = Calendar.getInstance();
        minDate.set(1900, Calendar.JANUARY, 1);
        dp.getDatePicker().setMinDate(minDate.getTimeInMillis());
        dp.getDatePicker().setMaxDate(System.currentTimeMillis());
        dp.show();
    }
}
