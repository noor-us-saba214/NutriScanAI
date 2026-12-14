package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class MealPlannerSetupActivity extends AppCompatActivity {

    private TextInputEditText etTargetCalories, etAvoidFoods;
    private RadioGroup rgMealsPerDay;
    private Spinner spinnerCuisine;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_planner_setup);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etTargetCalories = findViewById(R.id.etTargetCalories);
        etAvoidFoods = findViewById(R.id.etAvoidFoods);
        rgMealsPerDay = findViewById(R.id.rgMealsPerDay);
        spinnerCuisine = findViewById(R.id.spinnerCuisine);
        MaterialButton btnGeneratePlan = findViewById(R.id.btnGeneratePlan);

        setupCuisineSpinner();
        loadUserCalorieGoal();

        btnGeneratePlan.setOnClickListener(v -> launchMealPlanResult());
    }

    private void setupCuisineSpinner() {
        String[] cuisines = {
                "Pakistani / Desi Healthy",
                "High Protein Fitness",
                "Balanced Everyday"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, cuisines) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView tv = (TextView) view;
                tv.setTextColor(Color.parseColor("#1A2E1A"));
                tv.setTextSize(14f);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView tv = (TextView) view;
                tv.setTextColor(Color.parseColor("#1A2E1A"));
                tv.setBackgroundColor(Color.WHITE);
                return view;
            }
        };

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCuisine.setAdapter(adapter);
    }

    private void loadUserCalorieGoal() {
        if (auth.getCurrentUser() == null) {
            return;
        }
        db.collection("users").document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists() && doc.getLong("dailyCalorieGoal") != null) {
                        int goal = doc.getLong("dailyCalorieGoal").intValue();
                        etTargetCalories.setText(String.valueOf(goal));
                    }
                });
    }

    private void launchMealPlanResult() {
        String calStr = etTargetCalories.getText() != null ? etTargetCalories.getText().toString().trim() : "";
        if (calStr.isEmpty()) {
            Toast.makeText(this, "Please enter target calories", Toast.LENGTH_SHORT).show();
            return;
        }

        int targetCalories;
        try {
            targetCalories = Integer.parseInt(calStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter a valid calorie number", Toast.LENGTH_SHORT).show();
            return;
        }

        if (targetCalories < 1000 || targetCalories > 6000) {
            Toast.makeText(this, "Enter calories between 1,000 and 6,000 kcal", Toast.LENGTH_SHORT).show();
            return;
        }

        int mealsPerDay = (rgMealsPerDay.getCheckedRadioButtonId() == R.id.rbThreeMeals) ? 3 : 4;
        String cuisine = spinnerCuisine.getSelectedItem() != null
                ? spinnerCuisine.getSelectedItem().toString() : "Pakistani / Desi Healthy";
        String avoidFoods = etAvoidFoods.getText() != null ? etAvoidFoods.getText().toString().trim() : "";

        Intent intent = new Intent(MealPlannerSetupActivity.this, MealPlanResultActivity.class);
        intent.putExtra("targetCalories", targetCalories);
        intent.putExtra("mealsPerDay", mealsPerDay);
        intent.putExtra("cuisine", cuisine);
        intent.putExtra("avoidFoods", avoidFoods);
        startActivity(intent);
    }
}