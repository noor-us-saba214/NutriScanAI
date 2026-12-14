package com.example.nutriscanai;

import java.util.Locale;

public class NutritionLookup {

    public static class BaseNutrition {
        public final int calories;
        public final int protein;
        public final int carbs;
        public final int fat;

        public BaseNutrition(int calories, int protein, int carbs, int fat) {
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
        }
    }

    public static BaseNutrition getBaseNutrition(String dishName) {
        if (dishName == null) {
            return new BaseNutrition(350, 18, 40, 12);
        }
        String d = dishName.toLowerCase(Locale.getDefault());
        if (d.contains("biryani")) {
            return new BaseNutrition(540, 28, 65, 18);
        } else if (d.contains("salad")) {
            return new BaseNutrition(340, 36, 16, 14);
        } else if (d.contains("oat") || d.contains("egg")) {
            return new BaseNutrition(380, 22, 42, 13);
        } else if (d.contains("paratha")) {
            return new BaseNutrition(430, 9, 52, 20);
        } else {
            return new BaseNutrition(360, 20, 42, 12);
        }
    }
}