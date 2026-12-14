package com.example.nutriscanai;

import android.os.Bundle;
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

public class WeightTrackerActivity extends AppCompatActivity {

    private TextView tvCurrentWeightStatus, tvCurrentBmiStatus;
    private TextInputEditText etNewWeight;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private double heightCm = 165.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weight_tracker);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvCurrentWeightStatus = findViewById(R.id.tvCurrentWeightStatus);
        tvCurrentBmiStatus = findViewById(R.id.tvCurrentBmiStatus);
        etNewWeight = findViewById(R.id.etNewWeight);
        MaterialButton btnUpdateWeight = findViewById(R.id.btnUpdateWeight);

        btnUpdateWeight.setOnClickListener(v -> saveWeightAndBmi());
        loadCurrentMetrics();
    }

    private void loadCurrentMetrics() {
        if (auth.getCurrentUser() == null) {
            return;
        }
        db.collection("users").document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double w = doc.getDouble("weight");
                        Double h = doc.getDouble("height");
                        Double bmi = doc.getDouble("bmi");

                        if (h != null && h > 0) {
                            heightCm = h;
                        }
                        String wText = (w != null && w > 0)
                                ? String.format(Locale.getDefault(), "%.1f kg", w) : "-- kg";
                        String bmiText = (bmi != null && bmi > 0)
                                ? String.format(Locale.getDefault(), "%.1f", bmi) : "--";

                        tvCurrentWeightStatus.setText("Current Weight: " + wText);
                        tvCurrentBmiStatus.setText(String.format(Locale.getDefault(),
                                "BMI: %s  •  Height: %.0f cm", bmiText, heightCm));
                    }
                });
    }

    private void saveWeightAndBmi() {
        String raw = etNewWeight.getText() != null ? etNewWeight.getText().toString().trim() : "";
        if (raw.isEmpty()) {
            Toast.makeText(this, "Enter weight in kg", Toast.LENGTH_SHORT).show();
            return;
        }

        double newWeight;
        try {
            newWeight = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Enter a valid number", Toast.LENGTH_SHORT).show();
            return;
        }

        if (newWeight <= 20 || newWeight > 350) {
            Toast.makeText(this, "Enter a realistic weight (20 - 350 kg)", Toast.LENGTH_SHORT).show();
            return;
        }

        double heightMeters = heightCm / 100.0;
        double newBmi = Math.round((newWeight / (heightMeters * heightMeters)) * 10.0) / 10.0;

        tvCurrentWeightStatus.setText(String.format(Locale.getDefault(),
                "Current Weight: %.1f kg", newWeight));
        tvCurrentBmiStatus.setText(String.format(Locale.getDefault(),
                "BMI: %.1f  •  Height: %.0f cm", newBmi, heightCm));
        etNewWeight.setText("");

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "BMI updated locally", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Map<String, Object> updates = new HashMap<>();
        updates.put("weight", newWeight);
        updates.put("bmi", newBmi);

        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("weight", newWeight);
        logEntry.put("bmi", newBmi);
        logEntry.put("date", today);
        logEntry.put("timestamp", System.currentTimeMillis());

        db.collection("users").document(uid).update(updates);
        db.collection("users").document(uid).collection("weightLogs").add(logEntry)
                .addOnSuccessListener(ref ->
                        Toast.makeText(this, "Weight & BMI saved!", Toast.LENGTH_SHORT).show());
    }
}