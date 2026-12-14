package com.example.nutriscanai;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FavoriteMealsActivity extends AppCompatActivity {

    private static class FavMeal {
        final String name;
        final String type;
        final int cal;
        final int pro;
        final int carb;
        final int fat;

        FavMeal(String name, String type, int cal, int pro, int carb, int fat) {
            this.name = name;
            this.type = type;
            this.cal = cal;
            this.pro = pro;
            this.carb = carb;
            this.fat = fat;
        }
    }

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorite_meals);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        LinearLayout container = findViewById(R.id.layoutFavoritesList);
        List<FavMeal> favorites = Arrays.asList(
                new FavMeal("Chicken Biryani", "Lunch", 540, 28, 65, 18),
                new FavMeal("2 Boiled Eggs + Roti", "Breakfast", 280, 16, 28, 11),
                new FavMeal("Grilled Chicken + Salad", "Dinner", 350, 40, 12, 14),
                new FavMeal("Daal Chawal Bowl", "Lunch", 420, 17, 62, 10)
        );

        for (FavMeal fav : favorites) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, 12);
            card.setLayoutParams(params);
            card.setRadius(14f);
            card.setCardBackgroundColor(Color.WHITE);
            card.setCardElevation(2f);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(32, 24, 24, 24);

            TextView tv = new TextView(this);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setText(fav.name + "  (" + fav.cal + " kcal)\n" + fav.type + " • P:" + fav.pro + "g C:" + fav.carb + "g F:" + fav.fat + "g");
            tv.setTextColor(Color.parseColor("#1A2E1A"));
            tv.setTextSize(14f);

            MaterialButton btnAdd = new MaterialButton(this);
            btnAdd.setText("+ Log");
            btnAdd.setAllCaps(false);
            btnAdd.setBackgroundColor(Color.parseColor("#2E7D32"));
            btnAdd.setTextColor(Color.WHITE);
            btnAdd.setOnClickListener(v -> quickLogFavorite(fav));

            row.addView(tv);
            row.addView(btnAdd);
            card.addView(row);
            container.addView(card);
        }
    }

    private void quickLogFavorite(FavMeal fav) {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Complete Goal Setup first", Toast.LENGTH_SHORT).show();
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference mealRef = userRef.collection("meals").document();

        Map<String, Object> data = new HashMap<>();
        data.put("dishName", fav.name);
        data.put("mealType", fav.type);
        data.put("portionLabel", "Favorite");
        data.put("calories", fav.cal);
        data.put("protein", fav.pro);
        data.put("carbs", fav.carb);
        data.put("fat", fav.fat);
        data.put("date", today);
        data.put("timestamp", System.currentTimeMillis());

        WriteBatch batch = db.batch();
        batch.set(mealRef, data);
        batch.update(userRef,
                "consumedCalories", FieldValue.increment(fav.cal),
                "consumedProtein", FieldValue.increment(fav.pro),
                "consumedCarbs", FieldValue.increment(fav.carb),
                "consumedFat", FieldValue.increment(fav.fat),
                "lastResetDate", today
        );
        batch.commit().addOnSuccessListener(unused ->
                Toast.makeText(this, fav.name + " added to Today's Log!", Toast.LENGTH_SHORT).show());
    }
}