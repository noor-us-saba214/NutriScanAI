package com.example.nutriscanai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomeDashboardActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "NutriScanPrefs";

    private TextView tvGreeting, tvCaloriesLeft, tvCaloriesProgressText, tvMacrosSummary, tvAiTip;
    private ProgressBar pbCalories;
    private LinearLayout layoutMealsList;
    private BottomNavigationView bottomNavView;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int calorieGoal = 2000;
    private int proteinGoal = 130;
    private int carbsGoal = 220;
    private int fatGoal = 65;

    private int consumedCalories = 0;
    private int consumedProtein = 0;
    private int consumedCarbs = 0;
    private int consumedFat = 0;
    private String userGoal = "Maintain";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home_dashboard);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvGreeting = findViewById(R.id.tvGreeting);
        tvCaloriesLeft = findViewById(R.id.tvCaloriesLeft);
        tvCaloriesProgressText = findViewById(R.id.tvCaloriesProgressText);
        tvMacrosSummary = findViewById(R.id.tvMacrosSummary);
        tvAiTip = findViewById(R.id.tvAiTip);
        pbCalories = findViewById(R.id.pbCalories);
        layoutMealsList = findViewById(R.id.layoutMealsList);
        bottomNavView = findViewById(R.id.bottomNavView);

        setupButtons();
        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavView != null) {
            bottomNavView.setSelectedItemId(R.id.nav_home);
        }
        loadDashboardData();
    }

    private void setupButtons() {
        MaterialButton btnProfile = findViewById(R.id.btnProfile);
        MaterialButton btnEditGoals = findViewById(R.id.btnEditGoals);
        MaterialButton btnQuickScan = findViewById(R.id.btnQuickScan);

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileAnalyticsActivity.class)));

        btnEditGoals.setOnClickListener(v ->
                startActivity(new Intent(this, GoalSetupActivity.class)));

        btnQuickScan.setOnClickListener(v ->
                startActivity(new Intent(this, FoodScanActivity.class)));
    }

    private void setupBottomNav() {
        bottomNavView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                return true;
            } else if (id == R.id.nav_scan) {
                startActivity(new Intent(this, FoodScanActivity.class));
                return true;
            } else if (id == R.id.nav_planner) {
                startActivity(new Intent(this, MealPlannerSetupActivity.class));
                return true;
            } else if (id == R.id.nav_picks) {
                startActivity(new Intent(this, FoodRecommendationsActivity.class));
                return true;
            } else if (id == R.id.nav_coach) {
                startActivity(new Intent(this, NutritionChatbotActivity.class));
                return true;
            }
            return false;
        });
    }

    private void loadOfflineFallback() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedName = prefs.getString("user_name", "User");
        tvGreeting.setText("Hello, " + savedName + " 👋");

        calorieGoal = prefs.getInt("dailyCalorieGoal", 2000);
        proteinGoal = prefs.getInt("proteinGoal", 130);
        carbsGoal = prefs.getInt("carbsGoal", 220);
        fatGoal = prefs.getInt("fatGoal", 65);
        userGoal = prefs.getString("goal", "Maintain");

        consumedCalories = prefs.getInt("consumedCalories", 0);
        consumedProtein = prefs.getInt("consumedProtein", 0);
        consumedCarbs = prefs.getInt("consumedCarbs", 0);
        consumedFat = prefs.getInt("consumedFat", 0);

        updateSummaryUI();

        layoutMealsList.removeAllViews();
        String savedLog = LogStore.getFormattedList();
        if (savedLog == null || savedLog.trim().isEmpty()) {
            renderEmptyMealsState(true);
        } else {
            MaterialCardView logCard = new MaterialCardView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, 12);
            logCard.setLayoutParams(params);
            logCard.setRadius(12f);
            logCard.setCardBackgroundColor(Color.WHITE);
            logCard.setCardElevation(1.5f);

            TextView logView = new TextView(this);
            logView.setText("Offline Mode Log\n\n" + savedLog);
            logView.setTextColor(Color.parseColor("#1B5E20"));
            logView.setTextSize(14f);
            logView.setPadding(36, 28, 36, 28);
            logCard.addView(logView);
            layoutMealsList.addView(logCard);

            addDailyTargetCard();
        }
    }

    private void loadDashboardData() {
        if (auth.getCurrentUser() == null) {
            loadOfflineFallback();
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        loadOfflineFallback();
                        return;
                    }

                    String name = doc.getString("name");
                    if (name != null && !name.trim().isEmpty()) {
                        tvGreeting.setText("Hello, " + name + " 👋");
                    }

                    String goal = doc.getString("goal");
                    if (goal != null && !goal.isEmpty()) {
                        userGoal = goal;
                    }

                    calorieGoal = getIntSafe(doc, "dailyCalorieGoal", 2000);
                    proteinGoal = getIntSafe(doc, "proteinGoal", 130);
                    carbsGoal = getIntSafe(doc, "carbsGoal", 220);
                    fatGoal = getIntSafe(doc, "fatGoal", 65);

                    String lastResetDate = doc.getString("lastResetDate");
                    if (lastResetDate != null && !lastResetDate.equals(todayDate)) {
                        consumedCalories = 0;
                        consumedProtein = 0;
                        consumedCarbs = 0;
                        consumedFat = 0;
                        db.collection("users").document(uid).update(
                                "consumedCalories", 0,
                                "consumedProtein", 0,
                                "consumedCarbs", 0,
                                "consumedFat", 0,
                                "lastResetDate", todayDate
                        );
                    } else {
                        consumedCalories = getIntSafe(doc, "consumedCalories", 0);
                        consumedProtein = getIntSafe(doc, "consumedProtein", 0);
                        consumedCarbs = getIntSafe(doc, "consumedCarbs", 0);
                        consumedFat = getIntSafe(doc, "consumedFat", 0);
                    }

                    updateSummaryUI();
                    loadTodayMeals(uid, todayDate);
                })
                .addOnFailureListener(e -> {
                    loadOfflineFallback();
                    Toast.makeText(this, "Offline view active", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateSummaryUI() {
        int remaining = calorieGoal - consumedCalories;
        if (remaining >= 0) {
            tvCaloriesLeft.setText(String.format(Locale.getDefault(), "%,d kcal left", remaining));
            tvCaloriesLeft.setTextColor(Color.parseColor("#1B5E20"));
        } else {
            tvCaloriesLeft.setText(String.format(Locale.getDefault(), "%,d kcal over", Math.abs(remaining)));
            tvCaloriesLeft.setTextColor(Color.parseColor("#C62828"));
        }

        tvCaloriesProgressText.setText(String.format(Locale.getDefault(),
                "%,d / %,d kcal consumed", consumedCalories, calorieGoal));

        pbCalories.setMax(Math.max(1, calorieGoal));
        pbCalories.setProgress(Math.min(calorieGoal, Math.max(0, consumedCalories)));

        tvMacrosSummary.setText(String.format(Locale.getDefault(),
                "Protein: %dg/%dg  •  Carbs: %dg/%dg  •  Fats: %dg/%dg",
                consumedProtein, proteinGoal, consumedCarbs, carbsGoal, consumedFat, fatGoal));

        tvAiTip.setText(generateSmartDailyTip(remaining));
    }

    private String generateSmartDailyTip(int remainingCalories) {
        if (tvAiTip == null) return "";

        int proteinLeft = Math.max(0, proteinGoal - consumedProtein);
        String safeGoal = (userGoal == null || userGoal.trim().isEmpty()) ? "Maintain" : userGoal.trim();

        if (consumedCalories == 0) {
            return String.format(Locale.US,
                    "Start your day strong for your %s goal. Scan a meal or choose a balanced option from Smart Picks.",
                    safeGoal);
        }
        if (remainingCalories < 0) {
            return String.format(Locale.US,
                    "You are %,d kcal above your %,d kcal %s target. Choose light, high-fiber foods and stay well hydrated.",
                    Math.abs(remainingCalories), calorieGoal, safeGoal);
        }
        if (remainingCalories == 0) {
            return String.format(Locale.US,
                    "You have reached your %,d kcal target for your %s goal. Drink water and keep any extra snacks light.",
                    calorieGoal, safeGoal);
        }
        if (proteinLeft > 35 && remainingCalories >= 250) {
            return String.format(Locale.US,
                    "You have %,d kcal and %dg protein left today. Grilled chicken, eggs, lentils, or yogurt with salad fit well.",
                    remainingCalories, proteinLeft);
        }
        return String.format(Locale.US,
                "You are on track for your %s goal with %,d kcal left today. Keep meals balanced and stay well hydrated.",
                safeGoal, remainingCalories);
    }

    private void loadTodayMeals(String uid, String todayDate) {
        db.collection("users").document(uid)
                .collection("meals")
                .whereEqualTo("date", todayDate)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    layoutMealsList.removeAllViews();

                    if (querySnapshot.isEmpty()) {
                        renderEmptyMealsState(false);
                        return;
                    }

                    int mealCount = 0;
                    for (DocumentSnapshot mealDoc : querySnapshot.getDocuments()) {
                        mealCount++;
                        String dishName = mealDoc.getString("dishName");
                        String mealType = mealDoc.getString("mealType");
                        String portionLabel = mealDoc.getString("portionLabel");
                        int kcal = getIntSafe(mealDoc, "calories", 0);
                        int protein = getIntSafe(mealDoc, "protein", 0);
                        int carbs = getIntSafe(mealDoc, "carbs", 0);
                        int fat = getIntSafe(mealDoc, "fat", 0);

                        MaterialCardView card = new MaterialCardView(this);
                        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );
                        cardParams.setMargins(0, 0, 0, 10);
                        card.setLayoutParams(cardParams);
                        card.setRadius(12f);
                        card.setCardBackgroundColor(Color.WHITE);
                        card.setCardElevation(1.5f);

                        TextView tvMeal = new TextView(this);
                        String safeDish = (dishName != null && !dishName.trim().isEmpty()) ? dishName : "Meal";
                        String safeType = (mealType != null && !mealType.trim().isEmpty()) ? mealType : "Meal";
                        String safePortion = (portionLabel != null && !portionLabel.trim().isEmpty()) ? portionLabel : "Medium";

                        String title = safeDish + " (" + safeType + ") — " + kcal + " kcal";
                        String sub = safePortion + "  •  P: " + protein + "g  C: " + carbs + "g  F: " + fat + "g";

                        tvMeal.setText(title + "\n" + sub);
                        tvMeal.setTextColor(Color.parseColor("#1B5E20"));
                        tvMeal.setTextSize(14f);
                        tvMeal.setPadding(36, 28, 36, 28);
                        card.addView(tvMeal);

                        card.setOnClickListener(v -> new AlertDialog.Builder(HomeDashboardActivity.this)
                                .setTitle(safeDish)
                                .setMessage("Type: " + safeType +
                                        "\nPortion: " + safePortion +
                                        "\nCalories: " + kcal + " kcal" +
                                        "\nProtein: " + protein + "g  |  Carbs: " + carbs + "g  |  Fats: " + fat + "g")
                                .setPositiveButton("OK", null)
                                .show());

                        layoutMealsList.addView(card);
                    }

                    addBottomFillCard(mealCount);
                })
                .addOnFailureListener(e -> {
                    layoutMealsList.removeAllViews();
                    renderEmptyMealsState(false);
                });
    }

    private void addBottomFillCard(int mealCount) {
        MaterialCardView summaryCard = new MaterialCardView(this);
        LinearLayout.LayoutParams sParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        sParams.setMargins(0, 4, 0, 16);
        summaryCard.setLayoutParams(sParams);
        summaryCard.setRadius(14f);
        summaryCard.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
        summaryCard.setCardElevation(1.5f);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(36, 28, 36, 28);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Today's Overview (" + mealCount + " meal" + (mealCount == 1 ? "" : "s") + " logged)");
        tvTitle.setTextColor(Color.parseColor("#1B5E20"));
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(null, Typeface.BOLD);

        int remaining = calorieGoal - consumedCalories;
        TextView tvBody = new TextView(this);
        tvBody.setText(String.format(Locale.US,
                "Goal: %s  •  Calories Left: %,d kcal\nTargets: %,d kcal  •  P: %dg  •  C: %dg  •  F: %dg",
                userGoal, Math.max(0, remaining), calorieGoal, proteinGoal, carbsGoal, fatGoal));
        tvBody.setTextColor(Color.parseColor("#2E7D32"));
        tvBody.setTextSize(13f);
        tvBody.setPadding(0, 8, 0, 14);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        MaterialButton btnScan = new MaterialButton(this);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        b1.setMarginEnd(8);
        btnScan.setLayoutParams(b1);
        btnScan.setText("+ Scan Meal");
        btnScan.setAllCaps(false);
        btnScan.setTextColor(Color.WHITE);
        btnScan.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
        btnScan.setCornerRadius(16);
        btnScan.setOnClickListener(v -> startActivity(new Intent(this, FoodScanActivity.class)));

        MaterialButton btnPicks = new MaterialButton(this);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        b2.setMarginStart(8);
        btnPicks.setLayoutParams(b2);
        btnPicks.setText("Smart Picks");
        btnPicks.setAllCaps(false);
        btnPicks.setTextColor(Color.parseColor("#1B5E20"));
        btnPicks.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        btnPicks.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#A5D6A7")));
        btnPicks.setStrokeWidth(2);
        btnPicks.setCornerRadius(16);
        btnPicks.setOnClickListener(v -> startActivity(new Intent(this, FoodRecommendationsActivity.class)));

        btnRow.addView(btnScan);
        btnRow.addView(btnPicks);

        inner.addView(tvTitle);
        inner.addView(tvBody);
        inner.addView(btnRow);
        summaryCard.addView(inner);
        layoutMealsList.addView(summaryCard);
    }

    private void renderEmptyMealsState(boolean isOffline) {
        MaterialCardView emptyCard = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 12);
        emptyCard.setLayoutParams(cardParams);
        emptyCard.setRadius(14f);
        emptyCard.setCardBackgroundColor(Color.WHITE);
        emptyCard.setCardElevation(2f);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(36, 32, 36, 32);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(isOffline ? "Offline Mode: No meals logged yet" : "No meals logged today");
        tvTitle.setTextColor(Color.parseColor("#1B5E20"));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, Typeface.BOLD);

        TextView tvSub = new TextView(this);
        tvSub.setText("Scan your food or browse Smart Picks to log your first meal and track progress.");
        tvSub.setTextColor(Color.parseColor("#4E6E52"));
        tvSub.setTextSize(13f);
        tvSub.setPadding(0, 8, 0, 16);

        MaterialButton btnScanMeal = new MaterialButton(this);
        btnScanMeal.setText("Scan a Meal");
        btnScanMeal.setAllCaps(false);
        btnScanMeal.setTextColor(Color.WHITE);
        btnScanMeal.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
        btnScanMeal.setCornerRadius(20);
        btnScanMeal.setOnClickListener(v ->
                startActivity(new Intent(this, FoodScanActivity.class)));

        inner.addView(tvTitle);
        inner.addView(tvSub);
        inner.addView(btnScanMeal);
        emptyCard.addView(inner);
        layoutMealsList.addView(emptyCard);

        addDailyTargetCard();
    }

    private void addDailyTargetCard() {
        MaterialCardView targetCard = new MaterialCardView(this);
        LinearLayout.LayoutParams tParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        targetCard.setLayoutParams(tParams);
        targetCard.setRadius(14f);
        targetCard.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
        targetCard.setCardElevation(1.5f);

        LinearLayout tInner = new LinearLayout(this);
        tInner.setOrientation(LinearLayout.VERTICAL);
        tInner.setPadding(36, 28, 36, 28);

        TextView tvTargetTitle = new TextView(this);
        tvTargetTitle.setText("Daily Targets (" + userGoal + ")");
        tvTargetTitle.setTextColor(Color.parseColor("#1B5E20"));
        tvTargetTitle.setTextSize(14f);
        tvTargetTitle.setTypeface(null, Typeface.BOLD);

        TextView tvTargetBody = new TextView(this);
        tvTargetBody.setText(String.format(Locale.US,
                "Calories: %,d kcal  •  Protein: %dg  •  Carbs: %dg  •  Fats: %dg",
                calorieGoal, proteinGoal, carbsGoal, fatGoal));
        tvTargetBody.setTextColor(Color.parseColor("#2E7D32"));
        tvTargetBody.setTextSize(13f);
        tvTargetBody.setPadding(0, 6, 0, 0);

        tInner.addView(tvTargetTitle);
        tInner.addView(tvTargetBody);
        targetCard.addView(tInner);
        layoutMealsList.addView(targetCard);
    }

    private int getIntSafe(DocumentSnapshot doc, String field, int defaultVal) {
        Long val = doc.getLong(field);
        return val != null ? val.intValue() : defaultVal;
    }
}