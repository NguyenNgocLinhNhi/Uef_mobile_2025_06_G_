package com.example.paintapp.ui.user.task;

import android.app.AlertDialog;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.View;
import android.view.animation.*;
import android.widget.*;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.paintapp.R;
import com.example.paintapp.data.dao.TaskAdminDAO;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.*;
import com.example.paintapp.data.repository.ShapeRepository;
import com.example.paintapp.utils.SessionManager;

import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

import nl.dionsegijn.konfetti.core.*;
import nl.dionsegijn.konfetti.core.emitter.Emitter;
import nl.dionsegijn.konfetti.xml.KonfettiView;

public class ColoringActivity extends AppCompatActivity {

    private static final String TAG = "ColoringActivity";

    private CanvasView canvasView;
    private LinearLayout colorPickerLayout;
    private SeekBar brushSizeSeekBar;
    private Button btnFinish;
    private TextView tvTimer, tvLoading;
    private ImageView imgSamplePreview;
    private KonfettiView konfettiView;
    private LinearLayout mainContent;
    private ProgressBar loadingIndicator;

    private int taskId;
    private List<String> colorList = new ArrayList<>();
    private CountDownTimer countDownTimer;
    private Handler handler;
    private Runnable countUpRunnable;

    private AppDatabase db;
    private ShapeRepository shapeRepo;
    private SessionManager sessionManager;
    private TaskAdmin currentTask;
    private Shape currentShape;

    private String targetColorHex = "#FFFFFF";
    private boolean warningShown = false;
    private boolean isFinished = false;
    private int defaultTimerColor;
    private Animation blinkAnimation;

    private final String[] defaultPalette = {
            "#FF5733", "#C70039", "#900C3F", "#581845",
            "#FFC300", "#DAF7A6", "#3498DB", "#2ECC71",
            "#F1C40F", "#E74C3C", "#8E44AD", "#34495E"
    };

    private long startTime;
    private View currentSelectedColorView = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_coloring);

        initViews();
        initDependencies();
        initAnimations();

        taskId = getIntent().getIntExtra("TASK_ADMIN_ID", -1);
        if (taskId == -1) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID nhiệm vụ!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Đăng ký callback xử lý nút Back
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmation();
            }
        });

        loadDataAndSetupUI();
    }

    private void initViews() {
        mainContent = findViewById(R.id.mainContent);
        colorPickerLayout = findViewById(R.id.colorPickerLayout);
        brushSizeSeekBar = findViewById(R.id.brushSizeSeekBar);
        btnFinish = findViewById(R.id.btnFinish);
        tvTimer = findViewById(R.id.tvTimer);
        imgSamplePreview = findViewById(R.id.imgSamplePreview);
        konfettiView = findViewById(R.id.konfettiView);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        tvLoading = findViewById(R.id.tvLoading);

        FrameLayout drawContainer = findViewById(R.id.drawAreaContainer);
        canvasView = new CanvasView(this);
        drawContainer.addView(canvasView);
        defaultTimerColor = tvTimer.getCurrentTextColor();
    }

    private void initDependencies() {
        db = AppDatabase.getInstance(this);
        shapeRepo = new ShapeRepository(this);
        sessionManager = new SessionManager(this);
    }

    private void initAnimations() {
        blinkAnimation = new AlphaAnimation(0.0f, 1.0f);
        blinkAnimation.setDuration(500);
        blinkAnimation.setRepeatCount(Animation.INFINITE);
        blinkAnimation.setRepeatMode(Animation.REVERSE);
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            mainContent.setVisibility(View.GONE);
            loadingIndicator.setVisibility(View.VISIBLE);
            tvLoading.setVisibility(View.VISIBLE);
        } else {
            loadingIndicator.setVisibility(View.GONE);
            tvLoading.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
        }
    }

    private void loadDataAndSetupUI() {
        showLoading(true);
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                TaskAdminDAO dao = db.taskAdminDao();
                currentTask = dao.getTaskById(taskId);
                if (currentTask == null) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(this, "Không tìm thấy nhiệm vụ!", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                    return;
                }

                List<String> dbColors = dao.getColorListForTask(taskId);
                colorList.clear();
                colorList.addAll(Arrays.asList(defaultPalette));
                if (dbColors != null) colorList.addAll(dbColors);

                currentShape = shapeRepo.getShapeById(currentTask.shapeId);
                Bitmap lineart = null;
                Bitmap coloredPreview = null;
                if (currentShape != null && currentShape.imagePath != null) {
                    File f = new File(currentShape.imagePath);
                    if (f.exists()) {
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inMutable = true;
                        lineart = BitmapFactory.decodeFile(currentShape.imagePath, opts);

                        if (currentTask.colorPalette != null && !currentTask.colorPalette.isEmpty()) {
                            targetColorHex = currentTask.colorPalette.split(",")[0].trim();
                            int fillColor = Color.parseColor(targetColorHex);
                            coloredPreview = createFilledPreview(lineart.copy(Bitmap.Config.ARGB_8888, true), fillColor);
                        }
                    }
                }

                Bitmap finalLineart = lineart;
                Bitmap finalPreview = coloredPreview;
                runOnUiThread(() -> {
                    showLoading(false);
                    setupUI(finalLineart, finalPreview);
                });
            } catch (Exception e) {
                Log.e(TAG, "Lỗi tải dữ liệu", e);
                runOnUiThread(() -> showLoading(false));
            }
        });
    }

    private void setupUI(Bitmap lineart, Bitmap coloredPreview) {
        setupColorPicker();
        setupBrushControl();
        startTime = SystemClock.elapsedRealtime();

        if (coloredPreview != null) imgSamplePreview.setImageBitmap(coloredPreview);
        else if (currentShape != null && currentShape.imagePath != null)
            Glide.with(this).load(new File(currentShape.imagePath)).into(imgSamplePreview);

        if (lineart != null) canvasView.setLineartBitmap(lineart);

        int durationSec = currentTask.timerDuration;
        if ("Count Up".equalsIgnoreCase(currentTask.timerType))
            startCountUp(durationSec);
        else startCountDown(durationSec);

        btnFinish.setOnClickListener(v -> finishColoring());
    }

    /** ✅ Khi hết thời gian — tự động lưu */
    private void startCountDown(int seconds) {
        stopTimers();
        if (seconds <= 0) seconds = 180;
        warningShown = false;

        countDownTimer = new CountDownTimer(seconds * 1000L, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                String time = String.format("%02d:%02d",
                        TimeUnit.MILLISECONDS.toMinutes(millisUntilFinished),
                        TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) % 60);
                tvTimer.setText(time);

                if (!warningShown && millisUntilFinished < 11000) {
                    Toast.makeText(ColoringActivity.this, "Còn 10 giây!", Toast.LENGTH_SHORT).show();
                    tvTimer.setTextColor(Color.RED);
                    tvTimer.startAnimation(blinkAnimation);
                    warningShown = true;
                }
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00:00");
                Toast.makeText(ColoringActivity.this, "Hết thời gian! Bài làm đã được lưu.", Toast.LENGTH_SHORT).show();
                finishColoring(); // ✅ chỉ tự lưu khi hết giờ
            }
        }.start();
    }

    private void startCountUp(final int seconds) {
        stopTimers();
        if (seconds <= 0) return;
        handler = new Handler();
        warningShown = false;
        countUpRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsed = (SystemClock.elapsedRealtime() - startTime) / 1000;
                if (!warningShown && seconds - elapsed <= 10) {
                    Toast.makeText(ColoringActivity.this, "Còn 10 giây!", Toast.LENGTH_SHORT).show();
                    tvTimer.setTextColor(Color.RED);
                    tvTimer.startAnimation(blinkAnimation);
                    warningShown = true;
                }
                if (elapsed >= seconds) {
                    Toast.makeText(ColoringActivity.this, "Hết thời gian! Bài làm đã được lưu.", Toast.LENGTH_SHORT).show();
                    finishColoring(); // ✅ chỉ tự lưu khi hết giờ
                    return;
                }
                tvTimer.setText(String.format("%02d:%02d", elapsed / 60, elapsed % 60));
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(countUpRunnable);
    }

    /** ✅ Lưu bài vẽ & tính điểm */
    private void finishColoring() {
        if (isFinished) return;
        isFinished = true;

        stopTimers();
        btnFinish.setEnabled(false);

        long timeTakenMillis = SystemClock.elapsedRealtime() - startTime;
        String timeUsedStr = String.valueOf(timeTakenMillis);

        Bitmap finalDrawingBitmap = Bitmap.createBitmap(canvasView.getWidth(), canvasView.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas finalCanvas = new Canvas(finalDrawingBitmap);
        canvasView.draw(finalCanvas);

        Bitmap userBitmapForScoring = canvasView.getUserBitmap();
        Bitmap maskBitmap = canvasView.getMaskBitmap();

        if (userBitmapForScoring == null || maskBitmap == null || finalDrawingBitmap == null) {
            Toast.makeText(this, "Lỗi: Không thể xử lý ảnh", Toast.LENGTH_SHORT).show();
            return;
        }

        int score = calculateScore(userBitmapForScoring, maskBitmap, targetColorHex);
        String imagePath = saveBitmapToFile(finalDrawingBitmap);

        showCongratulationsEffect();
        String resultMessage = "Điểm: " + score + "/100\nThời gian: " + (timeTakenMillis / 1000) + " giây";
        Toast.makeText(this, resultMessage, Toast.LENGTH_LONG).show();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            String userEmail = sessionManager.getUserEmail();
            TaskDetailDone result = new TaskDetailDone(taskId, userEmail, score, timeUsedStr, "Đã hoàn thành", System.currentTimeMillis(), imagePath);
            db.taskDetailDoneDao().insert(result);
        });

        new Handler().postDelayed(() -> {
            Intent intent = new Intent(ColoringActivity.this, TaskListActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }, 3000);
    }

    private void showExitConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận thoát")
                .setMessage("Nếu bạn thoát bây giờ, bài làm hiện tại sẽ bị mất.\nBạn có chắc chắn muốn thoát không?")
                .setPositiveButton("Thoát", (dialog, which) -> {
                    stopTimers();
                    finish(); // chỉ thoát, không lưu
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String saveBitmapToFile(Bitmap bitmap) {
        ContextWrapper cw = new ContextWrapper(getApplicationContext());
        File directory = cw.getDir("user_drawings", MODE_PRIVATE);
        String fileName = "drawing_" + UUID.randomUUID().toString() + ".png";
        File filePath = new File(directory, fileName);
        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            return filePath.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void setupColorPicker() {
        colorPickerLayout.removeAllViews();
        for (String colorHex : colorList) {
            View colorView = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(100, 100);
            params.setMargins(10, 0, 10, 0);
            colorView.setLayoutParams(params);
            try {
                colorView.setBackgroundColor(Color.parseColor(colorHex));
            } catch (Exception e) {
                colorView.setBackgroundColor(Color.BLACK);
            }
            colorView.setOnClickListener(v -> {
                canvasView.enableEraser(false);
                canvasView.setStrokeColor(colorHex);
                selectColorView(v);
            });
            colorPickerLayout.addView(colorView);
        }
        View resetButton = new View(this);
        LinearLayout.LayoutParams eParams = new LinearLayout.LayoutParams(100, 100);
        eParams.setMargins(10, 0, 10, 0);
        resetButton.setLayoutParams(eParams);
        resetButton.setBackgroundResource(android.R.drawable.ic_menu_revert);
        resetButton.setOnClickListener(v -> canvasView.resetCanvas());
        colorPickerLayout.addView(resetButton);
    }

    private void selectColorView(View colorView) {
        if (currentSelectedColorView != null) {
            currentSelectedColorView.animate().scaleX(1.0f).scaleY(1.0f).setDuration(150);
        }
        colorView.animate().scaleX(1.3f).scaleY(1.3f).setDuration(150);
        currentSelectedColorView = colorView;
    }

    private void setupBrushControl() {
        brushSizeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                canvasView.setStrokeWidth(progress < 1 ? 1 : progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void stopTimers() {
        if (countDownTimer != null) countDownTimer.cancel();
        if (handler != null && countUpRunnable != null) handler.removeCallbacks(countUpRunnable);
        if (tvTimer != null) {
            tvTimer.clearAnimation();
            tvTimer.setTextColor(defaultTimerColor);
        }
    }

    @Override
    protected void onDestroy() {
        stopTimers();
        super.onDestroy();
    }

    private void showCongratulationsEffect() {
        Party party = new PartyFactory(new Emitter(300, TimeUnit.MILLISECONDS).max(300))
                .spread(360)
                .colors(Arrays.asList(0xfce18a, 0xff726d, 0xf4306d, 0xb48def))
                .setSpeedBetween(0f, 30f)
                .position(0.5, 0.25)
                .build();
        konfettiView.start(party);
    }

    private Bitmap createFilledPreview(Bitmap bitmap, int fillColor) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int centerX = width / 2;
        int centerY = height / 2;
        Queue<Point> queue = new LinkedList<>();
        boolean[][] visited = new boolean[width][height];
        queue.add(new Point(centerX, centerY));
        while (!queue.isEmpty()) {
            Point p = queue.poll();
            int x = p.x, y = p.y;
            if (x < 0 || x >= width || y < 0 || y >= height) continue;
            if (visited[x][y]) continue;
            visited[x][y] = true;
            int color = bitmap.getPixel(x, y);
            if (Color.red(color) < 50 && Color.green(color) < 50 && Color.blue(color) < 50)
                continue;
            if (Color.red(color) > 200 && Color.green(color) > 200 && Color.blue(color) > 200) {
                bitmap.setPixel(x, y, fillColor);
                queue.add(new Point(x + 1, y));
                queue.add(new Point(x - 1, y));
                queue.add(new Point(x, y + 1));
                queue.add(new Point(x, y - 1));
            }
        }
        return bitmap;
    }

    private int calculateScore(Bitmap userBitmap, Bitmap maskBitmap, String targetColorHex) {
        int targetColor = Color.parseColor(targetColorHex);
        int width = maskBitmap.getWidth();
        int height = maskBitmap.getHeight();
        double totalMaskPixels = 0;
        double totalScore = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (Color.alpha(maskBitmap.getPixel(x, y)) > 200) {
                    totalMaskPixels++;
                    int userColor = userBitmap.getPixel(x, y);
                    double pixelScore = calculatePixelSimilarity(userColor, targetColor);
                    totalScore += pixelScore;
                }
            }
        }
        if (totalMaskPixels == 0) return 100;
        double score = (totalScore / totalMaskPixels) * 100.0;
        return (int) score;
    }

    private double calculatePixelSimilarity(int userColor, int targetColor) {
        if (Color.alpha(userColor) < 200) {
            return 0.0;
        }
        int r1 = Color.red(userColor);
        int g1 = Color.green(userColor);
        int b1 = Color.blue(userColor);
        int r2 = Color.red(targetColor);
        int g2 = Color.green(targetColor);
        int b2 = Color.blue(targetColor);
        double distance = Math.sqrt(
                Math.pow(r1 - r2, 2) +
                        Math.pow(g1 - g2, 2) +
                        Math.pow(b1 - b2, 2)
        );
        double maxDistance = Math.sqrt(3 * Math.pow(255, 2));
        double similarity = 1.0 - (distance / maxDistance);
        return Math.max(0.0, similarity);
    }
}
