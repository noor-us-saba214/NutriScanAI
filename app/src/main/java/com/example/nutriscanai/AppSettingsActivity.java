package com.example.nutriscanai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AppSettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_settings);

        TextView tvSyncStatus = findViewById(R.id.tvSyncStatus);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            tvSyncStatus.setText("Connected to Firebase • UID: " + user.getUid().substring(0, Math.min(8, user.getUid().length())) + "...");
        } else {
            tvSyncStatus.setText("Local mode • Complete Goal Setup to link Firebase user");
        }

        MaterialButton btnWater = findViewById(R.id.btnOpenWaterFromSettings);
        MaterialButton btnHistory = findViewById(R.id.btnOpenHistoryFromSettings);
        MaterialButton btnFavorites = findViewById(R.id.btnOpenFavoritesFromSettings);

        btnWater.setOnClickListener(v -> startActivity(new Intent(this, WaterTrackerActivity.class)));
        btnHistory.setOnClickListener(v -> startActivity(new Intent(this, MealHistoryActivity.class)));
        btnFavorites.setOnClickListener(v -> startActivity(new Intent(this, FavoriteMealsActivity.class)));
    }
}