package com.example.nutriscanai;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.Locale;

public class MealDetailsModalActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private String mealId;
    private int calories, protein, carbs, fat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meal_details_modal);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        mealId = getIntent().getStringExtra("mealId");
        String dishName = getIntent().getStringExtra("dishName");
        String mealType = getIntent().getStringExtra("mealType");
        String portionLabel = getIntent().getStringExtra("portionLabel");
        calories = getIntent().getIntExtra("calories", 0);
        protein = getIntent().getIntExtra("protein", 0);
        carbs = getIntent().getIntExtra("carbs", 0);
        fat = getIntent().getIntExtra("fat", 0);

        TextView tvMealTypeBadge = findViewById(R.id.tvMealTypeBadge);
        TextView tvDishTitle = findViewById(R.id.tvDishTitle);
        TextView tvPortionAndTime = findViewById(R.id.tvPortionAndTime);
        TextView tvMealCalories = findViewById(R.id.tvMealCalories);
        TextView tvMealMacros = findViewById(R.id.tvMealMacros);
        MaterialButton btnCloseModal = findViewById(R.id.btnCloseModal);
        MaterialButton btnDoneModal = findViewById(R.id.btnDoneModal);
        MaterialButton btnDeleteMeal = findViewById(R.id.btnDeleteMeal);

        tvMealTypeBadge.setText(mealType != null && !mealType.isEmpty() ? mealType : "Meal");
        tvDishTitle.setText(dishName != null && !dishName.isEmpty() ? dishName : "Logged Food");
        tvPortionAndTime.setText((portionLabel != null ? portionLabel : "Medium") + " • Logged Today");
        tvMealCalories.setText(String.format(Locale.getDefault(), "%,d kcal", calories));
        tvMealMacros.setText(String.format(Locale.getDefault(),
                "Protein: %dg  |  Carbs: %dg  |  Fats: %dg", protein, carbs, fat));

        btnCloseModal.setOnClickListener(v -> finish());
        btnDoneModal.setOnClickListener(v -> finish());
        btnDeleteMeal.setOnClickListener(v -> deleteMealAndRecalculate());
    }

    private void deleteMealAndRecalculate() {
        if (auth.getCurrentUser() == null || mealId == null || mealId.isEmpty()) {
            finish();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference mealRef = userRef.collection("meals").document(mealId);

        WriteBatch batch = db.batch();
        batch.delete(mealRef);
        batch.update(userRef,
                "consumedCalories", FieldValue.increment(-calories),
                "consumedProtein", FieldValue.increment(-protein),
                "consumedCarbs", FieldValue.increment(-carbs),
                "consumedFat", FieldValue.increment(-fat)
        );

        batch.commit()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Meal removed & totals updated", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error deleting meal: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}