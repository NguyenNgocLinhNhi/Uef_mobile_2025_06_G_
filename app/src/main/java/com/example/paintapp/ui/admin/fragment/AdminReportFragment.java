package com.example.paintapp.ui.admin.fragment; // Điều chỉnh package nếu cần

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
// Bỏ import ProgressBar
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.paintapp.R; // Import R
import com.example.paintapp.data.dao.TaskAdminDAO;
import com.example.paintapp.data.dao.TaskDetailDoneDAO;
import com.example.paintapp.data.dao.UserDAO;
import com.example.paintapp.data.db.AppDatabase;
import com.example.paintapp.data.model.TaskAdmin;
import com.example.paintapp.data.model.User;
import com.example.paintapp.utils.SessionManager; // Import SessionManager

// MPAndroidChart Imports
import com.github.mikephil.charting.charts.CombinedChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis; // Import YAxis
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.CombinedData;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors; // Uses Stream API (requires min API 24+)

public class AdminReportFragment extends Fragment {

    private static final String TAG = "AdminReportFragment";

    // --- Views ---
    private Spinner spinnerReportGender, spinnerReportAge, spinnerReportTask;
    private Button btnGenerateReport;
    private TextView tvReportTitle, tvReportTotalUsers, tvReportAverageScore;
    private CombinedChart combinedChart; // Combined Chart view from XML
    private PieChart pieChartReport;     // Pie Chart view from XML
    // private ProgressBar reportProgressBar; // ❌ Đã xóa ProgressBar

    // --- Database & Data ---
    private AppDatabase db;
    private UserDAO userDao;
    private TaskAdminDAO taskAdminDao;
    private TaskDetailDoneDAO taskDetailDoneDao;
    private SessionManager sessionManager; // For getting current admin email
    private List<TaskAdmin> allTasks = new ArrayList<>();
    private List<User> allUsers = new ArrayList<>();

    // --- Filter Constants ---
    private static final String GENDER_ALL = "Tất cả giới tính";
    private static final String GENDER_MALE = "Nam";
    private static final String GENDER_FEMALE = "Nữ";
    private static final String GENDER_UNKNOWN = "Không XĐ";

    private static final String AGE_ALL = "Tất cả độ tuổi";
    private static final String AGE_UNDER_18 = "Dưới 18";
    private static final String AGE_18_25 = "18-25";
    private static final String AGE_26_40 = "26-40";
    private static final String AGE_OVER_40 = "Trên 40";
    private static final String AGE_UNKNOWN = "Không XĐ";

    private static final String TASK_ALL = "Tất cả nhiệm vụ";

    // Labels for CombinedChart X-Axis (must match getAgeGroup order)
    private final List<String> ageGroupLabels = Arrays.asList(AGE_UNDER_18, AGE_18_25, AGE_26_40, AGE_OVER_40, AGE_UNKNOWN);


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout you provided
        View view = inflater.inflate(R.layout.fragment_admin_report, container, false);

        // Initialize Database, DAOs, and SessionManager
        try {
            db = AppDatabase.getInstance(requireContext());
            userDao = db.userDao();
            taskAdminDao = db.taskAdminDao();
            taskDetailDoneDao = db.taskDetailDoneDao();
            sessionManager = new SessionManager(requireContext()); // Initialize SessionManager
        } catch (IllegalStateException e) {
            Log.e(TAG, "Fragment not attached to context during initialization.", e);
            Toast.makeText(getContext(), "Lỗi khởi tạo báo cáo.", Toast.LENGTH_SHORT).show();
            return view; // Return partially initialized view
        }

        // Find Views by ID from your XML layout
        tvReportTitle = view.findViewById(R.id.tvReportTitle);
        spinnerReportGender = view.findViewById(R.id.spinnerReportGender);
        spinnerReportAge = view.findViewById(R.id.spinnerReportAge);
        spinnerReportTask = view.findViewById(R.id.spinnerReportTask);
        btnGenerateReport = view.findViewById(R.id.btnGenerateReport);
        tvReportTotalUsers = view.findViewById(R.id.tvReportTotalUsers);
        tvReportAverageScore = view.findViewById(R.id.tvReportAverageScore);
        combinedChart = view.findViewById(R.id.combinedChart); // Find CombinedChart
        pieChartReport = view.findViewById(R.id.pieChartReport); // Find PieChart
        // reportProgressBar = view.findViewById(R.id.reportProgressBar); // ❌ Đã xóa ProgressBar

        // Setup Spinners
        setupSpinners();
        // Setup initial chart appearance
        setupCharts();

        // Load initial data
        loadTasksForSpinner();
        loadAllUsersInBackground();

        // Set button listener
        btnGenerateReport.setOnClickListener(v -> generateReport());

        return view;
    }

    // Setup adapters and static data for filter Spinners
    private void setupSpinners() {
        try {
            // Gender Spinner
            List<String> genderOptions = Arrays.asList(GENDER_ALL, GENDER_MALE, GENDER_FEMALE);
            ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, genderOptions);
            genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerReportGender.setAdapter(genderAdapter);

            // Age Spinner
            List<String> ageOptions = Arrays.asList(AGE_ALL, AGE_UNDER_18, AGE_18_25, AGE_26_40, AGE_OVER_40);
            ArrayAdapter<String> ageAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, ageOptions);
            ageAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerReportAge.setAdapter(ageAdapter);

            // Task Spinner (initial empty adapter)
            List<String> taskOptions = new ArrayList<>(Arrays.asList(TASK_ALL));
            ArrayAdapter<String> taskAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, taskOptions);
            taskAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerReportTask.setAdapter(taskAdapter);
        } catch (IllegalStateException e) {
            Log.e(TAG, "Fragment not attached to context during setupSpinners.", e);
        }
    }

    // Setup initial appearance for both charts, including separate Y-axes
    private void setupCharts() {
        // --- Combined Chart ---
        if (combinedChart != null) {
            combinedChart.getDescription().setEnabled(false);
            combinedChart.setBackgroundColor(Color.WHITE);
            combinedChart.setDrawGridBackground(false);
            combinedChart.setDrawBarShadow(false);
            combinedChart.setHighlightFullBarEnabled(false);
            // Draw orders: bars first, then line
            combinedChart.setDrawOrder(new CombinedChart.DrawOrder[]{
                    CombinedChart.DrawOrder.BAR, CombinedChart.DrawOrder.LINE
            });

            // Legend configuration
            Legend l = combinedChart.getLegend();
            l.setWordWrapEnabled(true);
            l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
            l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
            l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
            l.setDrawInside(false);

            // ✅ Configure RIGHT Y Axis (for Line - Score)
            YAxis rightAxis = combinedChart.getAxisRight();
            rightAxis.setEnabled(true); // Enable this axis
            rightAxis.setDrawGridLines(false); // No grid lines usually needed for secondary axis
            rightAxis.setAxisMinimum(0f); // Min score 0
            // Optional: Set max score if fixed, e.g., rightAxis.setAxisMaximum(100f);
            // Optional: Set text color to match line color
            try {
                rightAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.line_color_1));
            } catch (Exception e) { Log.w(TAG, "Could not set right axis color"); }


            // ✅ Configure LEFT Y Axis (for Bar - Count)
            YAxis leftAxis = combinedChart.getAxisLeft();
            leftAxis.setEnabled(true); // Ensure enabled
            leftAxis.setDrawGridLines(true); // Keep grid lines for primary axis if desired
            leftAxis.setAxisMinimum(0f); // Count starts at 0
            // Optional: Set text color to match bar color
            try {
                leftAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.bar_color_1));
            } catch (Exception e) { Log.w(TAG, "Could not set left axis color"); }


            // Configure X Axis
            XAxis xAxis = combinedChart.getXAxis();
            xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
            xAxis.setAxisMinimum(-0.5f); // Adjust padding at the start
            xAxis.setGranularity(1f); // Only show integer values (indices)
            xAxis.setValueFormatter(new IndexAxisValueFormatter(ageGroupLabels)); // Set age group labels
            xAxis.setLabelCount(ageGroupLabels.size(), true); // Force label count

            combinedChart.setNoDataText("Chọn bộ lọc và nhấn 'Xem Báo Cáo'.");
            combinedChart.invalidate();
        } else {
            Log.e(TAG, "combinedChart is null in setupCharts");
        }

        // --- Pie Chart ---
        if (pieChartReport != null) {
            pieChartReport.setUsePercentValues(true);
            pieChartReport.getDescription().setEnabled(false);
            pieChartReport.setExtraOffsets(5, 10, 5, 5);
            pieChartReport.setDragDecelerationFrictionCoef(0.95f);
            pieChartReport.setDrawHoleEnabled(true);
            pieChartReport.setHoleColor(Color.WHITE);
            pieChartReport.setTransparentCircleRadius(61f);
            pieChartReport.setRotationAngle(0);
            pieChartReport.setRotationEnabled(true);
            pieChartReport.setHighlightPerTapEnabled(true);

            Legend pieLegend = pieChartReport.getLegend();
            pieLegend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
            pieLegend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
            pieLegend.setOrientation(Legend.LegendOrientation.VERTICAL);
            pieLegend.setDrawInside(false);
            pieLegend.setEnabled(true);

            pieChartReport.setEntryLabelColor(Color.BLACK);
            pieChartReport.setEntryLabelTextSize(12f);
            pieChartReport.setNoDataText("Chưa có dữ liệu.");
            pieChartReport.invalidate();
        } else {
            Log.e(TAG, "pieChartReport is null in setupCharts");
        }
    }

    // Load tasks for the spinner
    private void loadTasksForSpinner() {
        if (taskAdminDao == null) return;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try { allTasks = taskAdminDao.getAllTasks(); }
            catch (Exception e) { Log.e(TAG, "Error loading tasks", e); allTasks = new ArrayList<>(); }

            final List<String> taskNames = new ArrayList<>();
            taskNames.add(TASK_ALL);
            for (TaskAdmin task : allTasks) { if(task != null && task.name != null) taskNames.add(task.name); }

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    try {
                        ArrayAdapter<String> taskAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, taskNames);
                        taskAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                        spinnerReportTask.setAdapter(taskAdapter);
                        spinnerReportTask.setSelection(0);
                    } catch (IllegalStateException e) { Log.e(TAG, "Fragment detached when updating task spinner.", e); }
                });
            }
        });
    }

    // Load all users into memory for filtering
    private void loadAllUsersInBackground() {
        if (userDao == null) return;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try { allUsers = userDao.getAllUsers(); }
            catch (Exception e) { Log.e(TAG, "Error loading users", e); allUsers = new ArrayList<>(); }
            Log.d(TAG, "Loaded " + (allUsers != null ? allUsers.size() : 0) + " users into memory.");
        });
    }

    // Generate the report based on filters
    private void generateReport() {
        Log.d(TAG, "Generating report...");
        if (userDao == null || taskDetailDoneDao == null || allUsers == null || sessionManager == null) {
            Toast.makeText(getContext(), "Lỗi dữ liệu, không thể tạo báo cáo.", Toast.LENGTH_SHORT).show();
            return;
        }
        final String currentAdminEmail = sessionManager.getUserEmail();
        if (currentAdminEmail == null || currentAdminEmail.isEmpty()) {
            Toast.makeText(getContext(), "Lỗi xác thực admin.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading (if you had ProgressBar)
        // reportProgressBar.setVisibility(View.VISIBLE);

        // Clear previous results
        tvReportTotalUsers.setText("👥 Tổng số người dùng khớp: ...");
        tvReportAverageScore.setText("⭐ Điểm trung bình: ...");
        if (combinedChart != null) combinedChart.clear();
        if (pieChartReport != null) pieChartReport.clear();

        String selectedGender = spinnerReportGender.getSelectedItem().toString();
        String selectedAgeRange = spinnerReportAge.getSelectedItem().toString();
        String selectedTaskName = spinnerReportTask.getSelectedItem().toString();
        int selectedTaskId = -1;

        if (!selectedTaskName.equals(TASK_ALL)) {
            selectedTaskId = allTasks.stream()
                    .filter(t -> t != null && t.name != null && t.name.equals(selectedTaskName))
                    .mapToInt(t -> t.id)
                    .findFirst()
                    .orElse(-1);
            if(selectedTaskId == -1) Log.w(TAG,"Task ID not found for: "+selectedTaskName);
        }
        final int finalSelectedTaskId = selectedTaskId;
        Log.d(TAG, "Filters - Gender: " + selectedGender + ", Age: " + selectedAgeRange + ", Task ID: " + finalSelectedTaskId);

        // --- Start background processing ---
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // 1. Filter Users (excluding current admin)
            List<User> filteredUsers = allUsers.stream()
                    .filter(user -> user != null && user.email != null)
                    .filter(user -> !user.email.equals(currentAdminEmail)) // Exclude admin
                    .filter(user -> selectedGender.equals(GENDER_ALL) || (user.gender != null && user.gender.equals(selectedGender)))
                    .filter(user -> {
                        if (selectedAgeRange.equals(AGE_ALL)) return true;
                        int age = calculateAge(user.dobTimestamp);
                        switch (selectedAgeRange) {
                            case AGE_UNDER_18: return age >= 0 && age < 18;
                            case AGE_18_25:    return age >= 18 && age <= 25;
                            case AGE_26_40:    return age >= 26 && age <= 40;
                            case AGE_OVER_40:  return age > 40;
                            default:           return true;
                        }
                    })
                    .collect(Collectors.toList());
            Log.d(TAG, "Filtering complete (admin excluded): " + filteredUsers.size() + " users match.");

            // 2. Get Emails
            List<String> filteredUserEmails = filteredUsers.stream()
                    .map(user -> user.email)
                    .collect(Collectors.toList());

            // 3. Calculate Summary Results
            final int totalFilteredUsers = filteredUsers.size();
            final String averageScoreResult;
            List<Integer> scoresList = new ArrayList<>();
            if (!filteredUserEmails.isEmpty()) {
                try {
                    scoresList = (finalSelectedTaskId == -1)
                            ? taskDetailDoneDao.getAllScoresForUsers(filteredUserEmails)
                            : taskDetailDoneDao.getScoresForUsersAndTask(filteredUserEmails, finalSelectedTaskId);
                } catch (Exception e) { Log.e(TAG, "Error fetching scores", e); }
            }
            averageScoreResult = scoresList.isEmpty()
                    ? "N/A"
                    : new DecimalFormat("#.#").format(scoresList.stream().mapToInt(Integer::intValue).average().orElse(0.0));
            Log.d(TAG, "Average score: " + averageScoreResult);

            // 4. Prepare Chart Data
            final Map<String, Long> genderCount = filteredUsers.stream()
                    .collect(Collectors.groupingBy( user -> (user.gender == null || user.gender.isEmpty()) ? GENDER_UNKNOWN : user.gender, Collectors.counting() ));
            final Map<String, Long> ageGroupCount = filteredUsers.stream()
                    .collect(Collectors.groupingBy(this::getAgeGroup, Collectors.counting()));
            final Map<String, Double> avgScorePerAgeGroup = filteredUsers.stream()
                    .collect(Collectors.groupingBy( this::getAgeGroup, Collectors.averagingDouble(user -> getAverageScoreForUser(user.email, finalSelectedTaskId)) ));

            // 5. Update UI
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    tvReportTotalUsers.setText("👥 Tổng số người dùng khớp: " + totalFilteredUsers);
                    tvReportAverageScore.setText("⭐ Điểm trung bình: " + averageScoreResult);
                    updatePieChart(genderCount);
                    updateCombinedChart(ageGroupCount, avgScorePerAgeGroup); // Pass both maps
                    // reportProgressBar.setVisibility(View.GONE); // ❌ Đã xóa ProgressBar
                    Log.d(TAG, "Report UI updated.");
                });
            } else { Log.w(TAG, "Activity is null, cannot update report UI."); }
        }); // --- End background execution ---
    }

    // Helper to get average score for a single user (run in background)
    private double getAverageScoreForUser(String email, int taskId) {
        if (email == null || taskDetailDoneDao == null) return 0.0;
        List<Integer> userScores;
        try {
            userScores = (taskId == -1)
                    ? taskDetailDoneDao.getAllScoresForUser(email)
                    : taskDetailDoneDao.getAllScoresForUserAndTask(email, taskId);
        } catch (Exception e) { return 0.0; } // Return 0 on error
        return userScores.stream().mapToInt(Integer::intValue).average().orElse(0.0);
    }

    // Update Pie Chart
    private void updatePieChart(Map<String, Long> genderData) {
        if (pieChartReport == null || getContext() == null) return;

        ArrayList<PieEntry> entries = new ArrayList<>();
        boolean hasData = false;
        long maleCount = genderData.getOrDefault(GENDER_MALE, 0L);
        long femaleCount = genderData.getOrDefault(GENDER_FEMALE, 0L);
        long unknownCount = genderData.getOrDefault(GENDER_UNKNOWN, 0L);

        if (maleCount > 0) { entries.add(new PieEntry(maleCount, GENDER_MALE)); hasData = true;}
        if (femaleCount > 0) { entries.add(new PieEntry(femaleCount, GENDER_FEMALE)); hasData = true;}
        if (unknownCount > 0) { entries.add(new PieEntry(unknownCount, GENDER_UNKNOWN)); hasData = true;}

        if (!hasData) {
            pieChartReport.clear();
            pieChartReport.setNoDataText("Không có dữ liệu giới tính.");
            pieChartReport.invalidate();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);

        ArrayList<Integer> colors = new ArrayList<>();
        try {
            colors.add(ContextCompat.getColor(requireContext(), R.color.pie_color_1)); // Male
            colors.add(ContextCompat.getColor(requireContext(), R.color.pie_color_2)); // Female
            colors.add(ContextCompat.getColor(requireContext(), R.color.pie_color_3)); // Unknown
        } catch(Exception e) { colors.addAll(ColorTemplate.createColors(ColorTemplate.PASTEL_COLORS)); } // Fallback
        dataSet.setColors(colors);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(pieChartReport));
        data.setValueTextSize(11f);
        data.setValueTextColor(Color.BLACK);

        pieChartReport.setData(data);
        pieChartReport.highlightValues(null);
        pieChartReport.setUsePercentValues(true);
        pieChartReport.invalidate();
        pieChartReport.animateY(1400);
        pieChartReport.getLegend().setEnabled(true);
    }

    // Update Combined Chart with separate axes
    // Cập nhật CombinedChart với trục Y riêng biệt
    private void updateCombinedChart(Map<String, Long> ageGroupCount, Map<String, Double> avgScorePerAgeGroup) {
        if (combinedChart == null || getContext() == null) return;

        ArrayList<BarEntry> barEntries = new ArrayList<>();
        ArrayList<Entry> lineEntries = new ArrayList<>();
        boolean hasData = false;

        for (int i = 0; i < ageGroupLabels.size(); i++) {
            String label = ageGroupLabels.get(i);
            long count = ageGroupCount.getOrDefault(label, 0L);
            double avgScore = avgScorePerAgeGroup.getOrDefault(label, 0.0);
            barEntries.add(new BarEntry(i, count));
            lineEntries.add(new Entry(i, (float) avgScore));
            if (count > 0) hasData = true;
        }

        if (!hasData) {
            combinedChart.clear();
            combinedChart.setNoDataText("Không có dữ liệu độ tuổi.");
            combinedChart.invalidate();
            return;
        }

        // --- Bar Data (Số lượng User) ---
        BarDataSet barDataSet = new BarDataSet(barEntries, "Số lượng User");
        try { barDataSet.setColor(ContextCompat.getColor(requireContext(), R.color.bar_color_1)); }
        catch (Exception e) { barDataSet.setColor(ColorTemplate.MATERIAL_COLORS[0]); }
        // barDataSet.setValueTextColor(Color.BLACK); // Có thể bỏ nếu không vẽ giá trị
        // barDataSet.setValueTextSize(10f);
        barDataSet.setAxisDependency(YAxis.AxisDependency.LEFT); // Dùng trục TRÁI
        barDataSet.setDrawValues(false); // ✅ TẮT hiển thị giá trị trên cột

        BarData barData = new BarData(barDataSet);
        barData.setBarWidth(0.45f);

        // --- Line Data (Điểm TB) ---
        LineDataSet lineDataSet = new LineDataSet(lineEntries, "Điểm TB");
        try {
            lineDataSet.setColor(ContextCompat.getColor(requireContext(), R.color.line_color_1));
            lineDataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.line_color_1));
        } catch (Exception e) {
            lineDataSet.setColor(ColorTemplate.MATERIAL_COLORS[1]);
            lineDataSet.setCircleColor(ColorTemplate.MATERIAL_COLORS[1]);
        }
        lineDataSet.setLineWidth(2.5f);
        lineDataSet.setCircleRadius(5f);
        lineDataSet.setDrawCircleHole(false);
        lineDataSet.setValueTextSize(10f);
        lineDataSet.setValueTextColor(Color.BLACK);
        lineDataSet.setAxisDependency(YAxis.AxisDependency.RIGHT); // Dùng trục PHẢI
        lineDataSet.setDrawValues(true); // ✅ BẬT hiển thị giá trị (điểm TB) trên đường line (nếu muốn)

        LineData lineData = new LineData(lineDataSet);

        // --- Combined Data ---
        CombinedData data = new CombinedData();
        data.setData(barData);
        data.setData(lineData);

        // --- Cấu hình trục X ---
        XAxis xAxis = combinedChart.getXAxis();
        xAxis.setAxisMaximum(ageGroupLabels.size() - 0.5f);
        xAxis.setLabelCount(ageGroupLabels.size(), true);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(ageGroupLabels));


        combinedChart.setData(data);
        combinedChart.invalidate();
        combinedChart.animateY(1500);
    }

    // Get age group string including "Unknown"
    private String getAgeGroup(User user) {
        if (user == null) return AGE_UNKNOWN;
        int age = calculateAge(user.dobTimestamp);
        if (age < 0) return AGE_UNKNOWN;
        if (age < 18) return AGE_UNDER_18;
        if (age <= 25) return AGE_18_25;
        if (age <= 40) return AGE_26_40;
        return AGE_OVER_40;
    }

    // Calculate age from timestamp
    private int calculateAge(long dobTimestamp) {
        if (dobTimestamp <= 0) return -1;
        Calendar dob = Calendar.getInstance();
        dob.setTimeInMillis(dobTimestamp);
        Calendar today = Calendar.getInstance();
        int age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR);
        if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) {
            age--;
        }
        return age;
    }
}