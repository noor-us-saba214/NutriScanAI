package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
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

public class QuickCustomMealActivity extends AppCompatActivity {

    private TextInputEditText etDish, etCalories, etProtein, etCarbs, etFat;
    private Spinner spinnerMealType;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quick_custom_meal);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etDish = findViewById(R.id.etCustomDishName);
        etCalories = findViewById(R.id.etCustomCalories);
        etProtein = findViewById(R.id.etCustomProtein);
        etCarbs = findViewById(R.id.etCustomCarbs);
        etFat = findViewById(R.id.etCustomFat);
        spinnerMealType = findViewById(R.id.spinnerCustomMealType);
        MaterialButton btnSave = findViewById(R.id.btnSaveCustomMeal);

        setupSpinner();
        btnSave.setOnClickListener(v -> saveCustomMeal());
    }

    private void setupSpinner() {
        String[] types = {"Breakfast", "Lunch", "Snack", "Dinner"};
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, types) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView tv = (TextView) view;
                tv.setTextColor(Color.parseColor("#1A2E1A"));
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
        spinnerMealType.setAdapter(adapter);
    }

    private void saveCustomMeal() {
        String dish = etDish.getText() != null ? etDish.getText().toString().trim() : "";
        String calStr = etCalories.getText() != null ? etCalories.getText().toString().trim() : "";

        if (dish.isEmpty() || calStr.isEmpty()) {
            Toast.makeText(this, "Enter dish name and calories", Toast.LENGTH_SHORT).show();
            return;
        }

        int calories = parseIntOrZero(calStr);
        int protein = parseIntOrZero(etProtein.getText() != null ? etProtein.getText().toString().trim() : "0");
        int carbs = parseIntOrZero(etCarbs.getText() != null ? etCarbs.getText().toString().trim() : "0");
        int fat = parseIntOrZero(etFat.getText() != null ? etFat.getText().toString().trim() : "0");

        if (calories <= 0) {
            Toast.makeText(this, "Calories must be greater than zero", Toast.LENGTH_SHORT).show();
            return;
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Complete Goal Setup first", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String mealType = spinnerMealType.getSelectedItem() != null
                ? spinnerMealType.getSelectedItem().toString() : "Meal";

        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference mealRef = userRef.collection("meals").document();

        Map<String, Object> mealData = new HashMap<>();
        mealData.put("dishName", dish);
        mealData.put("mealType", mealType);
        mealData.put("portionLabel", "Custom Entry");
        mealData.put("calories", calories);
        mealData.put("protein", protein);
        mealData.put("carbs", carbs);
        mealData.put("fat", fat);
        mealData.put("date", today);
        mealData.put("timestamp", System.currentTimeMillis());

        WriteBatch batch = db.batch();
        batch.set(mealRef, mealData);
        batch.update(userRef,
                "consumedCalories", FieldValue.increment(calories),
                "consumedProtein", FieldValue.increment(protein),
                "consumedCarbs", FieldValue.increment(carbs),
                "consumedFat", FieldValue.increment(fat),
                "lastResetDate", today
        );

        batch.commit().addOnSuccessListener(unused -> {
            Toast.makeText(this, dish + " logged!", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(QuickCustomMealActivity.this, HomeDashboardActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    private int parseIntOrZero(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}