package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MealHistoryActivity extends AppCompatActivity {

    private static class MealItem {
        final String id;
        final String dishName;
        final String mealType;
        final String portionLabel;
        final int calories;
        final int protein;
        final int carbs;
        final int fat;

        MealItem(String id, String dishName, String mealType, String portionLabel,
                 int calories, int protein, int carbs, int fat) {
            this.id = id;
            this.dishName = dishName;
            this.mealType = mealType;
            this.portionLabel = portionLabel;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
        }
    }

    private TextView tvHistorySummary;
    private LinearLayout layoutHistoryMeals;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private final List<MealItem> allMeals = new ArrayList<>();
    private String activeFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_history);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvHistorySummary = findViewById(R.id.tvHistorySummary);
        layoutHistoryMeals = findViewById(R.id.layoutHistoryMeals);

        MaterialButton btnAll = findViewById(R.id.btnFilterAll);
        MaterialButton btnBreakfast = findViewById(R.id.btnFilterBreakfast);
        MaterialButton btnLunch = findViewById(R.id.btnFilterLunch);
        MaterialButton btnSnack = findViewById(R.id.btnFilterSnack);
        MaterialButton btnDinner = findViewById(R.id.btnFilterDinner);

        btnAll.setOnClickListener(v -> applyFilter("All"));
        btnBreakfast.setOnClickListener(v -> applyFilter("Breakfast"));
        btnLunch.setOnClickListener(v -> applyFilter("Lunch"));
        btnSnack.setOnClickListener(v -> applyFilter("Snack"));
        btnDinner.setOnClickListener(v -> applyFilter("Dinner"));

        loadMealsHistory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMealsHistory();
    }

    private void applyFilter(String filter) {
        activeFilter = filter;
        renderFilteredMeals();
    }

    private void loadMealsHistory() {
        if (auth.getCurrentUser() == null) {
            renderEmpty("Sign in or complete Goal Setup to view meal history.");
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("meals")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    allMeals.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String dish = doc.getString("dishName");
                        String type = doc.getString("mealType");
                        String portion = doc.getString("portionLabel");
                        int cal = getIntSafe(doc, "calories");
                        int pro = getIntSafe(doc, "protein");
                        int carb = getIntSafe(doc, "carbs");
                        int fat = getIntSafe(doc, "fat");

                        allMeals.add(new MealItem(
                                doc.getId(),
                                dish != null ? dish : "Logged Meal",
                                type != null ? type : "Meal",
                                portion != null ? portion : "Medium",
                                cal, pro, carb, fat
                        ));
                    }
                    renderFilteredMeals();
                })
                .addOnFailureListener(e -> renderEmpty("Could not load meals: " + e.getMessage()));
    }

    private void renderFilteredMeals() {
        layoutHistoryMeals.removeAllViews();

        int count = 0;
        int totalCal = 0;

        for (MealItem item : allMeals) {
            if ("All".equalsIgnoreCase(activeFilter) || activeFilter.equalsIgnoreCase(item.mealType)) {
                count++;
                totalCal += item.calories;
                addMealRowCard(item);
            }
        }

        tvHistorySummary.setText(String.format(Locale.getDefault(),
                "%s • %d meal(s) • %,d kcal", activeFilter, count, totalCal));

        if (count == 0) {
            renderEmpty("No meals found for filter: " + activeFilter);
        }
    }

    private void addMealRowCard(MealItem item) {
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
        tv.setText(item.dishName + "  (" + item.calories + " kcal)\n" +
                item.mealType + "  •  P: " + item.protein + "g  C: " + item.carbs + "g  F: " + item.fat + "g");
        tv.setTextColor(Color.parseColor("#1A2E1A"));
        tv.setTextSize(14f);
        tv.setPadding(34, 24, 34, 24);
        card.addView(tv);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(MealHistoryActivity.this, MealDetailsModalActivity.class);
            intent.putExtra("mealId", item.id);
            intent.putExtra("dishName", item.dishName);
            intent.putExtra("mealType", item.mealType);
            intent.putExtra("portionLabel", item.portionLabel);
            intent.putExtra("calories", item.calories);
            intent.putExtra("protein", item.protein);
            intent.putExtra("carbs", item.carbs);
            intent.putExtra("fat", item.fat);
            startActivity(intent);
        });

        layoutHistoryMeals.addView(card);
    }

    private void renderEmpty(String message) {
        TextView tv = new TextView(this);
        tv.setText(message);
        tv.setTextColor(Color.parseColor("#546E7A"));
        tv.setTextSize(14f);
        tv.setPadding(12, 16, 12, 16);
        layoutHistoryMeals.addView(tv);
    }

    private int getIntSafe(QueryDocumentSnapshot doc, String field) {
        Long val = doc.getLong(field);
        return val != null ? val.intValue() : 0;
    }
}