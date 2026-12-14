package com.example.nutriscanai;

import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WaterTrackerActivity extends AppCompatActivity {

    private static final int DAILY_WATER_GOAL_ML = 2500;

    private TextView tvWaterProgress, tvWaterRemaining, tvWaterTip;
    private ProgressBar pbWater;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private int consumedWaterMl = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_water_tracker);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvWaterProgress = findViewById(R.id.tvWaterProgress);
        tvWaterRemaining = findViewById(R.id.tvWaterRemaining);
        tvWaterTip = findViewById(R.id.tvWaterTip);
        pbWater = findViewById(R.id.pbWater);
        pbWater.setMax(DAILY_WATER_GOAL_ML);

        MaterialButton btnAdd250ml = findViewById(R.id.btnAdd250ml);
        MaterialButton btnAdd500ml = findViewById(R.id.btnAdd500ml);
        MaterialButton btnResetWater = findViewById(R.id.btnResetWater);

        btnAdd250ml.setOnClickListener(v -> addWater(250));
        btnAdd500ml.setOnClickListener(v -> addWater(500));
        btnResetWater.setOnClickListener(v -> resetWater());

        loadWaterFromFirestore();
    }

    private void loadWaterFromFirestore() {
        if (auth.getCurrentUser() == null) {
            updateWaterUi();
            return;
        }
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        db.collection("users").document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String lastDate = doc.getString("lastWaterDate");
                        Long ml = doc.getLong("waterConsumedMl");
                        if (todayDate.equals(lastDate) && ml != null) {
                            consumedWaterMl = Math.max(0, ml.intValue());
                        } else {
                            consumedWaterMl = 0;
                        }
                    }
                    updateWaterUi();
                })
                .addOnFailureListener(e -> updateWaterUi());
    }

    private void addWater(int mlToAdd) {
        consumedWaterMl += mlToAdd;
        updateWaterUi();

        if (auth.getCurrentUser() == null) {
            return;
        }
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        db.collection("users").document(auth.getCurrentUser().getUid())
                .update(
                        "waterConsumedMl", FieldValue.increment(mlToAdd),
                        "lastWaterDate", todayDate
                )
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "+" + mlToAdd + " ml logged", Toast.LENGTH_SHORT).show());
    }

    private void resetWater() {
        consumedWaterMl = 0;
        updateWaterUi();

        if (auth.getCurrentUser() == null) {
            return;
        }
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        db.collection("users").document(auth.getCurrentUser().getUid())
                .update(
                        "waterConsumedMl", 0,
                        "lastWaterDate", todayDate
                )
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Water intake reset", Toast.LENGTH_SHORT).show());
    }

    private void updateWaterUi() {
        int glasses = consumedWaterMl / 250;
        int totalGlasses = DAILY_WATER_GOAL_ML / 250;
        int remaining = Math.max(0, DAILY_WATER_GOAL_ML - consumedWaterMl);

        tvWaterProgress.setText(String.format(Locale.getDefault(),
                "%,d / %,d ml (%d / %d glasses)",
                consumedWaterMl, DAILY_WATER_GOAL_ML, glasses, totalGlasses));
        tvWaterRemaining.setText(String.format(Locale.getDefault(),
                "%,d ml remaining today", remaining));

        pbWater.setProgress(Math.min(DAILY_WATER_GOAL_ML, consumedWaterMl));

        if (consumedWaterMl >= DAILY_WATER_GOAL_ML) {
            tvWaterTip.setText("Great job! You've hit your 2,500 ml hydration goal for today.");
        } else if (remaining <= 750) {
            tvWaterTip.setText("Almost there! Just " + remaining + " ml left to reach today's hydration target.");
        } else {
            tvWaterTip.setText("Drinking a glass of water 20 minutes before meals helps support portion control and digestion.");
        }
    }
}