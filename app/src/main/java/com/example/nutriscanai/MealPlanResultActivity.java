package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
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

public class MealPlanResultActivity extends AppCompatActivity {

    private static class PlannedMeal {
        final String mealType;
        final String dishName;
        final int calories;
        final int protein;
        final int carbs;
        final int fat;

        PlannedMeal(String mealType, String dishName, int calories, int protein, int carbs, int fat) {
            this.mealType = mealType;
            this.dishName = dishName;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
        }
    }

    private TextView tvPlanTotalCalories, tvPlanMeta;
    private LinearLayout layoutPlanMeals;
    private ProgressBar progressApplyPlan;
    private MaterialButton btnRegeneratePlan, btnApplyPlan;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int targetCalories;
    private int mealsPerDay;
    private String cuisine;
    private String avoidFoods;
    private int variantIndex = 0;

    private final List<PlannedMeal> currentPlan = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_plan_result);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvPlanTotalCalories = findViewById(R.id.tvPlanTotalCalories);
        tvPlanMeta = findViewById(R.id.tvPlanMeta);
        layoutPlanMeals = findViewById(R.id.layoutPlanMeals);
        progressApplyPlan = findViewById(R.id.progressApplyPlan);
        btnRegeneratePlan = findViewById(R.id.btnRegeneratePlan);
        btnApplyPlan = findViewById(R.id.btnApplyPlan);

        targetCalories = getIntent().getIntExtra("targetCalories", 2000);
        mealsPerDay = getIntent().getIntExtra("mealsPerDay", 4);
        cuisine = getIntent().getStringExtra("cuisine");
        avoidFoods = getIntent().getStringExtra("avoidFoods");

        if (cuisine == null || cuisine.isEmpty()) {
            cuisine = "Pakistani / Desi Healthy";
        }
        if (avoidFoods == null) {
            avoidFoods = "";
        }

        buildAndRenderPlan();

        btnRegeneratePlan.setOnClickListener(v -> {
            variantIndex++;
            buildAndRenderPlan();
        });

        btnApplyPlan.setOnClickListener(v -> applyPlanToDailyLog());
    }

    // --- AI FULL-DAY MEAL PLAN GENERATOR ---
    private void buildAndRenderPlan() {
        currentPlan.clear();
        layoutPlanMeals.removeAllViews();

        String[] breakfasts = {"2 Boiled Eggs + Whole Wheat Toast", "Oats Porridge with Chia & Banana", "Scrambled Eggs + Sautéed Spinach"};
        String[] lunches = {"Grilled Chicken + Brown Rice + Salad", "Daal Chawal + Cucumber Raita", "Chicken Tikka Bowl + Quinoa/Salad"};
        String[] snacks = {"Greek Yogurt / Plain Yogurt + Almonds", "Roasted Chickpeas + Apple", "Boiled Egg + Green Tea"};
        String[] dinners = {"Baked Fish / Chicken + Steamed Veggies", "Tarka Daal + 1 Roti + Mixed Salad", "Grilled Paneer/Chicken + Sautéed Greens"};

        String bf = pickSafeDish(breakfasts, variantIndex);
        String lu = pickSafeDish(lunches, variantIndex);
        String sn = pickSafeDish(snacks, variantIndex);
        String di = pickSafeDish(dinners, variantIndex);

        if (mealsPerDay == 3) {
            int c1 = (int) Math.round(targetCalories * 0.28);
            int c2 = (int) Math.round(targetCalories * 0.40);
            int c3 = targetCalories - c1 - c2;
            currentPlan.add(createMeal("Breakfast", bf, c1));
            currentPlan.add(createMeal("Lunch", lu, c2));
            currentPlan.add(createMeal("Dinner", di, Math.max(200, c3)));
        } else {
            int c1 = (int) Math.round(targetCalories * 0.25);
            int c2 = (int) Math.round(targetCalories * 0.35);
            int c3 = (int) Math.round(targetCalories * 0.12);
            int c4 = targetCalories - c1 - c2 - c3;
            currentPlan.add(createMeal("Breakfast", bf, c1));
            currentPlan.add(createMeal("Lunch", lu, c2));
            currentPlan.add(createMeal("Snack", sn, Math.max(120, c3)));
            currentPlan.add(createMeal("Dinner", di, Math.max(200, c4)));
        }

        int totalPlannedKcal = 0;
        for (PlannedMeal m : currentPlan) {
            totalPlannedKcal += m.calories;
            addMealCard(m);
        }

        tvPlanTotalCalories.setText(String.format(Locale.getDefault(), "%,d kcal planned", totalPlannedKcal));
        String meta = cuisine + " • " + mealsPerDay + " Meals" + (variantIndex > 0 ? " • Option #" + (variantIndex + 1) : "");
        tvPlanMeta.setText(meta);
    }

    private String pickSafeDish(String[] pool, int offset) {
        String avoidLower = avoidFoods.toLowerCase(Locale.getDefault()).trim();
        for (int i = 0; i < pool.length; i++) {
            String candidate = pool[(i + offset) % pool.length];
            if (avoidLower.isEmpty() || !matchesAvoid(candidate.toLowerCase(Locale.getDefault()), avoidLower)) {
                return candidate;
            }
        }
        return pool[offset % pool.length];
    }

    private boolean matchesAvoid(String dishLower, String avoidLower) {
        String[] tokens = avoidLower.split("[,\\s]+");
        for (String token : tokens) {
            if (token.length() >= 3 && dishLower.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private PlannedMeal createMeal(String mealType, String dishName, int kcal) {
        int protein = Math.max(10, (int) Math.round((kcal * 0.30) / 4.0));
        int carbs = Math.max(15, (int) Math.round((kcal * 0.45) / 4.0));
        int fat = Math.max(5, (int) Math.round((kcal * 0.25) / 9.0));
        return new PlannedMeal(mealType, dishName, kcal, protein, carbs, fat);
    }

    private void addMealCard(PlannedMeal m) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 10);
        card.setLayoutParams(params);
        card.setRadius(14f);
        card.setCardBackgroundColor(Color.WHITE);
        card.setCardElevation(2f);

        TextView tv = new TextView(this);
        tv.setText(m.mealType + " — " + m.dishName + " (" + m.calories + " kcal)\n" +
                "Protein: " + m.protein + "g  •  Carbs: " + m.carbs + "g  •  Fats: " + m.fat + "g");
        tv.setTextColor(Color.parseColor("#1A2E1A"));
        tv.setTextSize(14f);
        tv.setPadding(36, 28, 36, 28);
        card.addView(tv);

        layoutPlanMeals.addView(card);
    }

    private void applyPlanToDailyLog() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please complete Goal Setup first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentPlan.isEmpty()) {
            return;
        }

        progressApplyPlan.setVisibility(View.VISIBLE);
        btnApplyPlan.setEnabled(false);
        btnRegeneratePlan.setEnabled(false);

        String uid = auth.getCurrentUser().getUid();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        long baseTime = System.currentTimeMillis();

        DocumentReference userRef = db.collection("users").document(uid);
        WriteBatch batch = db.batch();

        int sumKcal = 0, sumPro = 0, sumCarb = 0, sumFat = 0;

        for (int i = 0; i < currentPlan.size(); i++) {
            PlannedMeal m = currentPlan.get(i);
            DocumentReference mealDoc = userRef.collection("meals").document();

            Map<String, Object> data = new HashMap<>();
            data.put("dishName", m.dishName);
            data.put("mealType", m.mealType);
            data.put("portionLabel", "Planned (" + m.calories + " kcal)");
            data.put("calories", m.calories);
            data.put("protein", m.protein);
            data.put("carbs", m.carbs);
            data.put("fat", m.fat);
            data.put("date", todayDate);
            data.put("timestamp", baseTime + i);

            batch.set(mealDoc, data);
            sumKcal += m.calories;
            sumPro += m.protein;
            sumCarb += m.carbs;
            sumFat += m.fat;
        }

        batch.update(userRef,
                "consumedCalories", FieldValue.increment(sumKcal),
                "consumedProtein", FieldValue.increment(sumPro),
                "consumedCarbs", FieldValue.increment(sumCarb),
                "consumedFat", FieldValue.increment(sumFat),
                "lastResetDate", todayDate
        );

        batch.commit()
                .addOnSuccessListener(unused -> {
                    progressApplyPlan.setVisibility(View.GONE);
                    Toast.makeText(this, "Meal plan applied to Today's Log!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(MealPlanResultActivity.this, HomeDashboardActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressApplyPlan.setVisibility(View.GONE);
                    btnApplyPlan.setEnabled(true);
                    btnRegeneratePlan.setEnabled(true);
                    Toast.makeText(this, "Failed to apply plan: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}