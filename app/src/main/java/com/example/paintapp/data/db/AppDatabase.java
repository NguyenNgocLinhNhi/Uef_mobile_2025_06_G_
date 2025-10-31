package com.example.paintapp.data.db;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.paintapp.data.dao.TaskAdminDAO;
import com.example.paintapp.data.dao.TaskDetailDoneDAO;
import com.example.paintapp.data.dao.UserDAO;
import com.example.paintapp.data.dao.ShapeDao;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.model.TaskDetailDone;
import com.example.paintapp.data.model.User;
import com.example.paintapp.data.model.Shape;
import com.example.paintapp.utils.PasswordUtils;

@Database(entities = {User.class, TaskDetailDone.class, Shape.class, TaskAdmin.class}, version = 8, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract UserDAO userDao();
    public abstract TaskDetailDoneDAO taskDetailDoneDao();
    public abstract ShapeDao shapeDao();
    public abstract TaskAdminDAO taskAdminDao();

    private static volatile AppDatabase INSTANCE;

    // --- Các Migration cũ giữ nguyên ---
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT, status TEXT, imageRes TEXT)");
        }
    };

    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS detail_done (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, taskId INTEGER NOT NULL, userEmail TEXT, score INTEGER NOT NULL, timeUsed TEXT, timestamp INTEGER NOT NULL)");
        }
    };

    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS shapes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT, category TEXT, imagePath TEXT, description TEXT, createdAt INTEGER NOT NULL)");
        }
    };

    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE shapes ADD COLUMN imageHash TEXT");
        }
    };

    static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS tasks_admin (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT, " +
                    "shapeId INTEGER NOT NULL, " +
                    "category TEXT, " +
                    "colorPalette TEXT, " +
                    "timerType TEXT, " +
                    "timerDuration INTEGER NOT NULL, " +
                    "createdAt INTEGER NOT NULL, " +
                    "FOREIGN KEY(shapeId) REFERENCES shapes(id) ON DELETE CASCADE)");
        }
    };

    // ✅ MIGRATION mới để xóa bảng "tasks"
    static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("DROP TABLE IF EXISTS tasks");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "paintapp_db")
                            .addMigrations(
                                    MIGRATION_2_3,
                                    MIGRATION_3_4,
                                    MIGRATION_4_5,
                                    MIGRATION_5_6,
                                    MIGRATION_6_7,
                                    MIGRATION_7_8
                            )
                            .addCallback(new Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    AppDatabase.databaseWriteExecutor.execute(() -> {
                                        try {
                                            User admin = new User();
                                            admin.fullName = "Super Admin";
                                            admin.email = "admin@uef.edu.vn";
                                            admin.role = "ADMIN";
                                            admin.createdAt = System.currentTimeMillis();

                                            String salt = PasswordUtils.generateSalt();
                                            admin.salt = salt;
                                            admin.passwordHash = PasswordUtils.hashPassword("admin123", salt);

                                            getInstance(context).userDao().insert(admin);
                                            Log.d("AppDatabase", "Admin user created: " + admin.email);
                                        } catch (Exception e) {
                                            Log.e("AppDatabase", "Error creating admin: " + e.getMessage());
                                        }
                                    });
                                }
                            })
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    private static final int NUMBER_OF_THREADS = 4;
    public static final java.util.concurrent.ExecutorService databaseWriteExecutor =
            java.util.concurrent.Executors.newFixedThreadPool(NUMBER_OF_THREADS);
}
