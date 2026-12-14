package com.example.nutriscanai;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FoodRecommendationsActivity extends AppCompatActivity {

    private static class FoodPick {
        final String dishName;
        final String mealType;
        final int calories;
        final int protein;
        final int carbs;
        final int fat;
        final String reason;

        FoodPick(String dishName, String mealType, int calories, int protein, int carbs, int fat, String reason) {
            this.dishName = dishName;
            this.mealType = mealType;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
            this.reason = reason;
        }
    }

    private TextView tvRemainingBudget, tvRemainingMacros;
    private LinearLayout layoutRecommendations;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int remainingCalories = 2000;
    private int remainingProtein = 130;
    private int remainingCarbs = 220;
    private int remainingFat = 65;
    private int pickOffset = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_recommendations);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvRemainingBudget = findViewById(R.id.tvRemainingBudget);
        tvRemainingMacros = findViewById(R.id.tvRemainingMacros);
        layoutRecommendations = findViewById(R.id.layoutRecommendations);
        MaterialButton btnRefreshPicks = findViewById(R.id.btnRefreshPicks);

        btnRefreshPicks.setOnClickListener(v -> {
            pickOffset++;
            renderRecommendations();
        });

        loadRemainingBudgets();
    }

    private void loadRemainingBudgets() {
        if (auth.getCurrentUser() == null) {
            renderRecommendations();
            return;
        }

        db.collection("users").document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        int goalCal = getIntSafe(doc, "dailyCalorieGoal", 2000);
                        int conCal = getIntSafe(doc, "consumedCalories", 0);
                        int goalPro = getIntSafe(doc, "proteinGoal", 130);
                        int conPro = getIntSafe(doc, "consumedProtein", 0);
                        int goalCarb = getIntSafe(doc, "carbsGoal", 220);
                        int conCarb = getIntSafe(doc, "consumedCarbs", 0);
                        int goalFat = getIntSafe(doc, "fatGoal", 65);
                        int conFat = getIntSafe(doc, "consumedFat", 0);

                        remainingCalories = Math.max(0, goalCal - conCal);
                        remainingProtein = Math.max(0, goalPro - conPro);
                        remainingCarbs = Math.max(0, goalCarb - conCarb);
                        remainingFat = Math.max(0, goalFat - conFat);
                    }
                    renderRecommendations();
                })
                .addOnFailureListener(e -> renderRecommendations());
    }

    private void renderRecommendations() {
        tvRemainingBudget.setText(String.format(Locale.getDefault(),
                "Remaining: %,d kcal", remainingCalories));
        tvRemainingMacros.setText(String.format(Locale.getDefault(),
                "Protein left: %dg  •  Carbs left: %dg  •  Fats left: %dg",
                remainingProtein, remainingCarbs, remainingFat));

        layoutRecommendations.removeAllViews();

        List<FoodPick> catalog = new ArrayList<>();
        catalog.add(new FoodPick("Grilled Chicken Breast + Steamed Broccoli", "Lunch / Dinner",
                360, 42, 12, 14, "High protein boost with low calorie footprint."));
        catalog.add(new FoodPick("Moong Daal Bowl + Salad", "Lunch",
                290, 18, 38, 6, "Light, fiber-rich desi option that fits tight calorie budgets."));
        catalog.add(new FoodPick("Greek Yogurt + Chia & Berries", "Snack",
                210, 17, 22, 6, "Great afternoon protein snack to curb cravings."));
        catalog.add(new FoodPick("2 Boiled Eggs + 1 Whole Wheat Roti", "Breakfast",
                280, 16, 28, 11, "Steady energy and clean morning protein."));
        catalog.add(new FoodPick("Chicken Tikka Skewer + Cucumber Salad", "Dinner",
                320, 38, 10, 13, "Lean evening meal that supports muscle & fat loss."));

        List<FoodPick> selected = new ArrayList<>();
        for (int i = 0; i < catalog.size(); i++) {
            FoodPick item = catalog.get((i + pickOffset) % catalog.size());
            if (remainingCalories == 0 || item.calories <= remainingCalories + 120) {
                selected.add(item);
            }
            if (selected.size() == 3) {
                break;
            }
        }
        if (selected.isEmpty() && !catalog.isEmpty()) {
            selected.add(catalog.get(0));
        }

        for (FoodPick pick : selected) {
            addPickCard(pick);
        }
    }

    private void addPickCard(FoodPick pick) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 12);
        card.setLayoutParams(cardParams);
        card.setRadius(14f);
        card.setCardBackgroundColor(Color.WHITE);
        card.setCardElevation(2f);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(32, 26, 26, 26);

        TextView info = new TextView(this);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        info.setLayoutParams(infoParams);
        info.setText(pick.dishName + "  (" + pick.calories + " kcal)\n" +
                "P: " + pick.protein + "g  •  C: " + pick.carbs + "g  •  F: " + pick.fat + "g\n" +
                pick.reason);
        info.setTextColor(Color.parseColor("#1A2E1A"));
        info.setTextSize(13f);

        MaterialButton btnLog = new MaterialButton(this);
        btnLog.setText("+ Log");
        btnLog.setAllCaps(false);
        btnLog.setBackgroundColor(Color.parseColor("#2E7D32"));
        btnLog.setTextColor(Color.WHITE);
        btnLog.setOnClickListener(v -> logRecommendation(pick));

        row.addView(info);
        row.addView(btnLog);
        card.addView(row);
        layoutRecommendations.addView(card);
    }

    private void logRecommendation(FoodPick pick) {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please complete Goal Setup first", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference mealRef = userRef.collection("meals").document();

        Map<String, Object> mealData = new HashMap<>();
        mealData.put("dishName", pick.dishName);
        mealData.put("mealType", pick.mealType);
        mealData.put("portionLabel", "Smart Pick");
        mealData.put("calories", pick.calories);
        mealData.put("protein", pick.protein);
        mealData.put("carbs", pick.carbs);
        mealData.put("fat", pick.fat);
        mealData.put("date", todayDate);
        mealData.put("timestamp", System.currentTimeMillis());

        WriteBatch batch = db.batch();
        batch.set(mealRef, mealData);
        batch.update(userRef,
                "consumedCalories", FieldValue.increment(pick.calories),
                "consumedProtein", FieldValue.increment(pick.protein),
                "consumedCarbs", FieldValue.increment(pick.carbs),
                "consumedFat", FieldValue.increment(pick.fat),
                "lastResetDate", todayDate
        );

        batch.commit()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, pick.dishName + " logged!", Toast.LENGTH_SHORT).show();
                    loadRemainingBudgets();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error logging meal: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private int getIntSafe(com.google.firebase.firestore.DocumentSnapshot doc, String field, int def) {
        Long v = doc.getLong(field);
        return v != null ? v.intValue() : def;
    }
}