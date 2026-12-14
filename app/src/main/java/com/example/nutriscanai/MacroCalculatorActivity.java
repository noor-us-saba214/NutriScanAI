package com.example.nutriscanai;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MacroCalculatorActivity extends AppCompatActivity {

    private TextInputEditText etSimCalories;
    private TextView tvSimSplitLabel, tvSimGrams;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int proPct = 30;
    private int carbPct = 45;
    private int fatPct = 25;

    private int calcCalories = 2000;
    private int calcProtein = 150;
    private int calcCarbs = 225;
    private int calcFat = 56;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_macro_calculator);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etSimCalories = findViewById(R.id.etSimCalories);
        tvSimSplitLabel = findViewById(R.id.tvSimSplitLabel);
        tvSimGrams = findViewById(R.id.tvSimGrams);

        MaterialButton btnBalanced = findViewById(R.id.btnPresetBalanced);
        MaterialButton btnHighPro = findViewById(R.id.btnPresetHighPro);
        MaterialButton btnLowCarb = findViewById(R.id.btnPresetLowCarb);
        MaterialButton btnSave = findViewById(R.id.btnSaveSimTargets);

        btnBalanced.setOnClickListener(v -> setRatio(30, 45, 25));
        btnHighPro.setOnClickListener(v -> setRatio(40, 35, 25));
        btnLowCarb.setOnClickListener(v -> setRatio(35, 25, 40));
        btnSave.setOnClickListener(v -> saveTargets());

        recalculate();
    }

    private void setRatio(int p, int c, int f) {
        proPct = p;
        carbPct = c;
        fatPct = f;
        recalculate();
    }

    private void recalculate() {
        String raw = etSimCalories.getText() != null ? etSimCalories.getText().toString().trim() : "";
        int cal = 2000;
        try {
            if (!raw.isEmpty()) {
                cal = Integer.parseInt(raw);
            }
        } catch (NumberFormatException ignored) {
        }
        calcCalories = Math.max(1000, Math.min(6000, cal));
        calcProtein = Math.round((calcCalories * (proPct / 100f)) / 4f);
        calcCarbs = Math.round((calcCalories * (carbPct / 100f)) / 4f);
        calcFat = Math.round((calcCalories * (fatPct / 100f)) / 9f);

        tvSimSplitLabel.setText(String.format(Locale.getDefault(),
                "Split: %d%% Protein • %d%% Carbs • %d%% Fats", proPct, carbPct, fatPct));
        tvSimGrams.setText(String.format(Locale.getDefault(),
                "Protein: %dg  |  Carbs: %dg  |  Fats: %dg", calcProtein, calcCarbs, calcFat));
    }

    private void saveTargets() {
        recalculate();
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Preview ready (Complete Goal Setup to sync cloud)", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("dailyCalorieGoal", calcCalories);
        updates.put("proteinGoal", calcProtein);
        updates.put("carbsGoal", calcCarbs);
        updates.put("fatGoal", calcFat);

        db.collection("users").document(auth.getCurrentUser().getUid())
                .update(updates)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Custom macro targets saved!", Toast.LENGTH_SHORT).show());
    }
}