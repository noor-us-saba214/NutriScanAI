package com.example.nutriscanai;

import java.util.ArrayList;

public class LogStore {
    public static final ArrayList<String> items = new ArrayList<>();

    public static void addFood(String foodName) {
        if (foodName != null && !foodName.trim().isEmpty()) {
            items.add(foodName.trim());
        }
    }

    public static String getFormattedList() {
        if (items.isEmpty()) {
            return "Abhi koi item add nahi hua.";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            sb.append(i + 1).append(". ").append(items.get(i)).append("\n");
        }
        return sb.toString();
    }
}