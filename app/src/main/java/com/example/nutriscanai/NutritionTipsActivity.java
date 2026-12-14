package com.example.nutriscanai;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.Arrays;
import java.util.List;

public class NutritionTipsActivity extends AppCompatActivity {

    private static class TipItem {
        final String category;
        final String title;
        final String body;

        TipItem(String category, String title, String body) {
            this.category = category;
            this.title = title;
            this.body = body;
        }
    }

    private LinearLayout container;
    private String selectedCategory = "All";
    private final List<TipItem> tips = Arrays.asList(
            new TipItem("Fat Loss", "Prioritize Protein & Fiber", "Protein and vegetables increase fullness while keeping calorie density lower."),
            new TipItem("Desi Swaps", "Baked or Grilled Over Deep-Fried", "Swapping deep-fried snacks for grilled chicken or air-fried items saves heavy oil calories."),
            new TipItem("Fat Loss", "Watch Liquid Calories", "Sugary drinks and heavy cream coffees add calories fast without strong satiety."),
            new TipItem("Desi Swaps", "Portion Rice & Add Raita/Salad", "Use a smaller bowl for rice/biryani and pair with cucumber salad for volume and micronutrients.")
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nutrition_tips);

        container = findViewById(R.id.layoutTipsContainer);
        MaterialButton btnAll = findViewById(R.id.btnTipAll);
        MaterialButton btnFatLoss = findViewById(R.id.btnTipFatLoss);
        MaterialButton btnDesi = findViewById(R.id.btnTipDesi);

        btnAll.setOnClickListener(v -> {
            selectedCategory = "All";
            renderTips();
        });
        btnFatLoss.setOnClickListener(v -> {
            selectedCategory = "Fat Loss";
            renderTips();
        });
        btnDesi.setOnClickListener(v -> {
            selectedCategory = "Desi Swaps";
            renderTips();
        });

        renderTips();
    }

    private void renderTips() {
        container.removeAllViews();
        for (TipItem item : tips) {
            if ("All".equals(selectedCategory) || selectedCategory.equals(item.category)) {
                MaterialCardView card = new MaterialCardView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(0, 0, 0, 12);
                card.setLayoutParams(params);
                card.setRadius(14f);
                card.setCardBackgroundColor(Color.WHITE);
                card.setCardElevation(2f);

                TextView tv = new TextView(this);
                tv.setText("[" + item.category + "]  " + item.title + "\n" + item.body);
                tv.setTextColor(Color.parseColor("#1A2E1A"));
                tv.setTextSize(14f);
                tv.setPadding(32, 24, 32, 24);
                card.addView(tv);
                container.addView(card);
            }
        }
    }
}