package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class GoalSetupActivity extends AppCompatActivity {

    private TextInputEditText etName, etAge, etWeight, etHeight;
    private RadioGroup rgGender, rgGoal;
    private Spinner spinnerActivity;
    private ProgressBar progressBar;
    private MaterialButton btnSaveGoal;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_goal_setup);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etName);
        etAge = findViewById(R.id.etAge);
        etWeight = findViewById(R.id.etWeight);
        etHeight = findViewById(R.id.etHeight);
        rgGender = findViewById(R.id.rgGender);
        rgGoal = findViewById(R.id.rgGoal);
        spinnerActivity = findViewById(R.id.spinnerActivity);
        progressBar = findViewById(R.id.progressBar);
        btnSaveGoal = findViewById(R.id.btnSaveGoal);

        setupActivitySpinner();
        btnSaveGoal.setOnClickListener(v -> validateAndSaveProfile());
    }

    private void setupActivitySpinner() {
        String[] activities = {
                "Sedentary (Little or no exercise)",
                "Lightly Active (1-3 days/week)",
                "Moderately Active (3-5 days/week)",
                "Very Active (6-7 days/week)"
        };

        ArrayAdapter<String> activityAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, activities) {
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

        activityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerActivity.setAdapter(activityAdapter);
    }

    private void validateAndSaveProfile() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String ageStr = etAge.getText() != null ? etAge.getText().toString().trim() : "";
        String weightStr = etWeight.getText() != null ? etWeight.getText().toString().trim() : "";
        String heightStr = etHeight.getText() != null ? etHeight.getText().toString().trim() : "";

        if (name.isEmpty() || ageStr.isEmpty() || weightStr.isEmpty() || heightStr.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        int age;
        double weight, height;
        try {
            age = Integer.parseInt(ageStr);
            weight = Double.parseDouble(weightStr);
            height = Double.parseDouble(heightStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numbers for age, weight & height", Toast.LENGTH_SHORT).show();
            return;
        }

        if (age <= 0 || weight <= 0 || height <= 0) {
            Toast.makeText(this, "Age, weight & height must be greater than zero", Toast.LENGTH_SHORT).show();
            return;
        }

        String gender = (rgGender.getCheckedRadioButtonId() == R.id.rbMale) ? "Male" : "Female";

        int selectedGoalId = rgGoal.getCheckedRadioButtonId();
        String goal;
        if (selectedGoalId == R.id.rbLoseWeight) {
            goal = "Lose Weight";
        } else if (selectedGoalId == R.id.rbMuscleGain) {
            goal = "Build Muscle";
        } else {
            goal = "Maintain";
        }

        // --- AI NUTRITION & MACRO ENGINE (Mifflin-St Jeor + Goal Adjustment) ---
        double heightMeters = height / 100.0;
        double bmi = Math.round((weight / (heightMeters * heightMeters)) * 10.0) / 10.0;
        double bmr = (10.0 * weight) + (6.25 * height) - (5.0 * age) + (gender.equals("Male") ? 5.0 : -161.0);

        double multiplier;
        switch (spinnerActivity.getSelectedItemPosition()) {
            case 1:
                multiplier = 1.375;
                break;
            case 2:
                multiplier = 1.55;
                break;
            case 3:
                multiplier = 1.725;
                break;
            default:
                multiplier = 1.2;
                break;
        }

        int tdee = (int) Math.round(bmr * multiplier);

        int dailyCalorieGoal;
        if (goal.equals("Lose Weight")) {
            dailyCalorieGoal = Math.max(1200, tdee - 400);
        } else if (goal.equals("Build Muscle")) {
            dailyCalorieGoal = tdee + 350;
        } else {
            dailyCalorieGoal = tdee;
        }

        int proteinGoal = (int) Math.round((dailyCalorieGoal * 0.30) / 4.0);
        int carbsGoal = (int) Math.round((dailyCalorieGoal * 0.45) / 4.0);
        int fatGoal = (int) Math.round((dailyCalorieGoal * 0.25) / 9.0);

        saveToFirebase(name, age, weight, height, gender, goal, bmi,
                dailyCalorieGoal, proteinGoal, carbsGoal, fatGoal);
    }

    private void saveToFirebase(String name, int age, double weight, double height,
                                String gender, String goal, double bmi,
                                int dailyCalories, int proteinGoal, int carbsGoal, int fatGoal) {
        progressBar.setVisibility(View.VISIBLE);
        btnSaveGoal.setEnabled(false);

        if (auth.getCurrentUser() != null) {
            writeUserDocument(auth.getCurrentUser().getUid(), name, age, weight, height,
                    gender, goal, bmi, dailyCalories, proteinGoal, carbsGoal, fatGoal);
        } else {
            auth.signInAnonymously()
                    .addOnSuccessListener(authResult -> {
                        if (authResult.getUser() != null) {
                            writeUserDocument(authResult.getUser().getUid(), name, age, weight, height,
                                    gender, goal, bmi, dailyCalories, proteinGoal, carbsGoal, fatGoal);
                        }
                    })
                    .addOnFailureListener(e -> {
                        progressBar.setVisibility(View.GONE);
                        btnSaveGoal.setEnabled(true);
                        Toast.makeText(this, "Auth Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }

    private void writeUserDocument(String uid, String name, int age, double weight, double height,
                                   String gender, String goal, double bmi,
                                   int dailyCalories, int proteinGoal, int carbsGoal, int fatGoal) {
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Map<String, Object> userProfile = new HashMap<>();
        userProfile.put("uid", uid);
        userProfile.put("name", name);
        userProfile.put("age", age);
        userProfile.put("weight", weight);
        userProfile.put("height", height);
        userProfile.put("gender", gender);
        userProfile.put("goal", goal);
        userProfile.put("bmi", bmi);
        userProfile.put("dailyCalorieGoal", dailyCalories);
        userProfile.put("proteinGoal", proteinGoal);
        userProfile.put("carbsGoal", carbsGoal);
        userProfile.put("fatGoal", fatGoal);
        userProfile.put("consumedCalories", 0);
        userProfile.put("consumedProtein", 0);
        userProfile.put("consumedCarbs", 0);
        userProfile.put("consumedFat", 0);
        userProfile.put("lastResetDate", todayDate);

        db.collection("users").document(uid)
                .set(userProfile)
                .addOnSuccessListener(unused -> {
                    progressBar.setVisibility(View.GONE);
                    startActivity(new Intent(GoalSetupActivity.this, HomeDashboardActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnSaveGoal.setEnabled(true);
                    Toast.makeText(this, "Database Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}