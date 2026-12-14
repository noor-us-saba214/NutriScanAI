package com.example.nutriscanai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class NutritionAnalysisActivity extends AppCompatActivity {

    private TextInputEditText etDishName;
    private Spinner spinnerMealType;
    private TextView tvEstimatedCalories, tvEstimatedMacros, tvAnalysisTip;
    private MaterialButton btnPortionSmall, btnPortionMedium, btnPortionLarge, btnAddToDailyLog;
    private ProgressBar progressSaveMeal;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int baseCalories, baseProtein, baseCarbs, baseFat;
    private double currentMultiplier = 1.0;
    private String currentPortionLabel = "Medium (1.0x)";

    private int scaledCalories, scaledProtein, scaledCarbs, scaledFat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nutrition_analysis);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etDishName = findViewById(R.id.etDishName);
        spinnerMealType = findViewById(R.id.spinnerMealType);
        TextView tvConfidenceBadge = findViewById(R.id.tvConfidenceBadge);
        tvEstimatedCalories = findViewById(R.id.tvEstimatedCalories);
        tvEstimatedMacros = findViewById(R.id.tvEstimatedMacros);
        tvAnalysisTip = findViewById(R.id.tvAnalysisTip);
        btnPortionSmall = findViewById(R.id.btnPortionSmall);
        btnPortionMedium = findViewById(R.id.btnPortionMedium);
        btnPortionLarge = findViewById(R.id.btnPortionLarge);
        btnAddToDailyLog = findViewById(R.id.btnAddToDailyLog);
        progressSaveMeal = findViewById(R.id.progressSaveMeal);

        String dishName = getIntent().getStringExtra("dishName");
        int confidence = getIntent().getIntExtra("confidence", 92);
        String mealType = getIntent().getStringExtra("mealType");
        String tip = getIntent().getStringExtra("aiTip");
        baseCalories = getIntent().getIntExtra("baseCalories", 350);
        baseProtein = getIntent().getIntExtra("baseProtein", 20);
        baseCarbs = getIntent().getIntExtra("baseCarbs", 40);
        baseFat = getIntent().getIntExtra("baseFat", 12);

        etDishName.setText(dishName != null ? dishName : "Scanned Meal");
        tvConfidenceBadge.setText(confidence + "% Match");
        if (tip != null && !tip.isEmpty()) {
            tvAnalysisTip.setText(tip);
        }

        String[] mealTypes = {"Breakfast", "Lunch", "Snack", "Dinner"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, mealTypes);
        spinnerMealType.setAdapter(adapter);
        if (mealType != null) {
            for (int i = 0; i < mealTypes.length; i++) {
                if (mealTypes[i].equalsIgnoreCase(mealType)) {
                    spinnerMealType.setSelection(i);
                    break;
                }
            }
        }

        btnPortionSmall.setOnClickListener(v -> applyPortion(0.75, "Small (0.75x)"));
        btnPortionMedium.setOnClickListener(v -> applyPortion(1.0, "Medium (1.0x)"));
        btnPortionLarge.setOnClickListener(v -> applyPortion(1.35, "Large (1.35x)"));

        applyPortion(1.0, "Medium (1.0x)");

        btnAddToDailyLog.setOnClickListener(v -> saveMealToFirestore());
    }

    private void applyPortion(double multiplier, String label) {
        currentMultiplier = multiplier;
        currentPortionLabel = label;

        scaledCalories = (int) Math.round(baseCalories * currentMultiplier);
        scaledProtein = (int) Math.round(baseProtein * currentMultiplier);
        scaledCarbs = (int) Math.round(baseCarbs * currentMultiplier);
        scaledFat = (int) Math.round(baseFat * currentMultiplier);

        tvEstimatedCalories.setText(String.format(Locale.getDefault(), "%,d kcal", scaledCalories));
        tvEstimatedMacros.setText(String.format(Locale.getDefault(),
                "Protein: %dg  |  Carbs: %dg  |  Fats: %dg",
                scaledProtein, scaledCarbs, scaledFat));
    }

    private void saveMealToFirestore() {
        String finalDish = etDishName.getText() != null ? etDishName.getText().toString().trim() : "";
        if (finalDish.isEmpty()) {
            finalDish = "Logged Meal";
        }
        String selectedMealType = spinnerMealType.getSelectedItem() != null
                ? spinnerMealType.getSelectedItem().toString() : "Meal";

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please complete Goal Setup first", Toast.LENGTH_SHORT).show();
            return;
        }

        progressSaveMeal.setVisibility(View.VISIBLE);
        btnAddToDailyLog.setEnabled(false);

        String uid = auth.getCurrentUser().getUid();
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference newMealRef = userRef.collection("meals").document();

        Map<String, Object> mealData = new HashMap<>();
        mealData.put("dishName", finalDish);
        mealData.put("mealType", selectedMealType);
        mealData.put("portionLabel", currentPortionLabel);
        mealData.put("calories", scaledCalories);
        mealData.put("protein", scaledProtein);
        mealData.put("carbs", scaledCarbs);
        mealData.put("fat", scaledFat);
        mealData.put("date", todayDate);
        mealData.put("timestamp", System.currentTimeMillis());

        WriteBatch batch = db.batch();
        batch.set(newMealRef, mealData);
        batch.update(userRef,
                "consumedCalories", FieldValue.increment(scaledCalories),
                "consumedProtein", FieldValue.increment(scaledProtein),
                "consumedCarbs", FieldValue.increment(scaledCarbs),
                "consumedFat", FieldValue.increment(scaledFat),
                "lastResetDate", todayDate
        );

        String finalDishForToast = finalDish;
        batch.commit()
                .addOnSuccessListener(unused -> {
                    progressSaveMeal.setVisibility(View.GONE);
                    Toast.makeText(this, finalDishForToast + " added to Today's Log!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(NutritionAnalysisActivity.this, HomeDashboardActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressSaveMeal.setVisibility(View.GONE);
                    btnAddToDailyLog.setEnabled(true);
                    Toast.makeText(this, "Error saving meal: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}