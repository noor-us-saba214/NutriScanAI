package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProfileAnalyticsActivity extends AppCompatActivity {

    private TextView tvProfileName, tvProfileMeta, tvTargetSummary, tvMacroTargets, tvWeeklyAvg;
    private LinearLayout layoutWeeklyBars;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int dailyGoal = 2000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_analytics);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileMeta = findViewById(R.id.tvProfileMeta);
        tvTargetSummary = findViewById(R.id.tvTargetSummary);
        tvMacroTargets = findViewById(R.id.tvMacroTargets);
        tvWeeklyAvg = findViewById(R.id.tvWeeklyAvg);
        layoutWeeklyBars = findViewById(R.id.layoutWeeklyBars);

        MaterialButton btnEditProfileGoals = findViewById(R.id.btnEditProfileGoals);
        MaterialButton btnResetTodayLog = findViewById(R.id.btnResetTodayLog);

        btnEditProfileGoals.setOnClickListener(v ->
                startActivity(new Intent(ProfileAnalyticsActivity.this, GoalSetupActivity.class)));

        btnResetTodayLog.setOnClickListener(v -> resetTodayIntake());

        loadProfileAndAnalytics();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileAndAnalytics();
    }

    private void loadProfileAndAnalytics() {
        if (auth.getCurrentUser() == null) {
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String name = doc.getString("name");
                        String goal = doc.getString("goal");
                        Double bmi = doc.getDouble("bmi");
                        dailyGoal = getIntSafe(doc, "dailyCalorieGoal", 2000);
                        int pGoal = getIntSafe(doc, "proteinGoal", 130);
                        int cGoal = getIntSafe(doc, "carbsGoal", 220);
                        int fGoal = getIntSafe(doc, "fatGoal", 65);
                        int conCal = getIntSafe(doc, "consumedCalories", 0);

                        tvProfileName.setText(name != null && !name.isEmpty() ? name : "NutriScan User");
                        String bmiText = (bmi != null && bmi > 0) ? String.format(Locale.getDefault(), "%.1f", bmi) : "--";
                        tvProfileMeta.setText("Goal: " + (goal != null ? goal : "Maintain") + "  •  BMI: " + bmiText);
                        tvTargetSummary.setText(String.format(Locale.getDefault(), "Daily Calorie Target: %,d kcal", dailyGoal));
                        tvMacroTargets.setText(String.format(Locale.getDefault(),
                                "Protein: %dg  •  Carbs: %dg  •  Fats: %dg", pGoal, cGoal, fGoal));
                        tvWeeklyAvg.setText(String.format(Locale.getDefault(),
                                "Today's Intake: %,d / %,d kcal", conCal, dailyGoal));
                    }
                });

        db.collection("users").document(uid).collection("meals")
                .whereEqualTo("date", todayDate)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    layoutWeeklyBars.removeAllViews();
                    int mealCount = querySnapshot.size();
                    int totalKcal = 0;

                    for (QueryDocumentSnapshot snap : querySnapshot) {
                        totalKcal += getIntSafe(snap, "calories", 0);
                    }

                    tvWeeklyAvg.setText(String.format(Locale.getDefault(),
                            "Today's Meals: %d  •  Total: %,d kcal", mealCount, totalKcal));

                    addProgressBarRow("Daily Goal Progress", totalKcal, Math.max(1, dailyGoal));
                    addProgressBarRow("Meal Logging Activity", mealCount * 250, 1000);
                });
    }

    private void addProgressBarRow(String label, int current, int max) {
        TextView tv = new TextView(this);
        tv.setText(label + ": " + current + " / " + max);
        tv.setTextColor(Color.parseColor("#1B5E20"));
        tv.setTextSize(12f);

        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(max);
        pb.setProgress(Math.min(max, Math.max(0, current)));
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#2E7D32")));

        LinearLayout.LayoutParams pbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24);
        pbParams.setMargins(0, 6, 0, 12);
        pb.setLayoutParams(pbParams);

        layoutWeeklyBars.addView(tv);
        layoutWeeklyBars.addView(pb);
    }

    private void resetTodayIntake() {
        if (auth.getCurrentUser() == null) {
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        db.collection("users").document(uid).collection("meals")
                .whereEqualTo("date", todayDate)
                .get()
                .addOnSuccessListener(snapshots -> {
                    WriteBatch batch = db.batch();
                    for (QueryDocumentSnapshot d : snapshots) {
                        batch.delete(d.getReference());
                    }
                    batch.update(db.collection("users").document(uid),
                            "consumedCalories", 0,
                            "consumedProtein", 0,
                            "consumedCarbs", 0,
                            "consumedFat", 0,
                            "lastResetDate", todayDate
                    );
                    batch.commit().addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Today's intake reset", Toast.LENGTH_SHORT).show();
                        loadProfileAndAnalytics();
                    });
                });
    }

    private int getIntSafe(DocumentSnapshot doc, String field, int def) {
        Long v = doc.getLong(field);
        return v != null ? v.intValue() : def;
    }
}