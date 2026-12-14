package com.example.nutriscanai;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NutritionChatbotActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "NutriScanPrefs";

    private TextView tvCoachContext;
    private MaterialButton btnPromptProtein, btnPromptBiryani, btnPromptStatus, btnSendMessage;
    private EditText etChatInput;
    private ScrollView scrollChat;
    private LinearLayout layoutChatMessages;

    private int calorieGoal = 2000;
    private int proteinGoal = 130;
    private int carbsGoal = 220;
    private int fatGoal = 65;

    private int consumedCalories = 0;
    private int consumedProtein = 0;
    private int consumedCarbs = 0;
    private int consumedFat = 0;
    private String userGoal = "Maintain";
    private String userName = "User";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nutrition_chatbot);

        loadUserStats();

        tvCoachContext = findViewById(R.id.tvCoachContext);
        btnPromptProtein = findViewById(R.id.btnPromptProtein);
        btnPromptBiryani = findViewById(R.id.btnPromptBiryani);
        btnPromptStatus = findViewById(R.id.btnPromptStatus);
        scrollChat = findViewById(R.id.scrollChat);
        layoutChatMessages = findViewById(R.id.layoutChatMessages);
        etChatInput = findViewById(R.id.etChatInput);
        btnSendMessage = findViewById(R.id.btnSendMessage);

        updateHeaderContext();

        // Keep chat empty on launch; respond only when user asks
        layoutChatMessages.removeAllViews();

        btnSendMessage.setOnClickListener(v -> {
            String query = etChatInput.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "Please enter a question first.", Toast.LENGTH_SHORT).show();
                return;
            }
            sendUserQuestion(query);
            etChatInput.setText("");
        });

        btnPromptProtein.setOnClickListener(v ->
                sendUserQuestion("How can I increase my protein intake today?"));

        btnPromptBiryani.setOnClickListener(v ->
                sendUserQuestion("Give me a smart tip for eating biryani."));

        btnPromptStatus.setOnClickListener(v ->
                sendUserQuestion("What is my calorie and macro status today?"));
    }

    private void loadUserStats() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        calorieGoal = prefs.getInt("dailyCalorieGoal", 2000);
        proteinGoal = prefs.getInt("proteinGoal", 130);
        carbsGoal = prefs.getInt("carbsGoal", 220);
        fatGoal = prefs.getInt("fatGoal", 65);
        userGoal = prefs.getString("goal", "Maintain");

        String savedName = prefs.getString("userName", prefs.getString("name", "User"));
        if (savedName != null && !savedName.trim().isEmpty()) {
            userName = savedName.trim();
        }

        consumedCalories = prefs.getInt("consumedCalories", 0);
        consumedProtein = prefs.getInt("consumedProtein", 0);
        consumedCarbs = prefs.getInt("consumedCarbs", 0);
        consumedFat = prefs.getInt("consumedFat", 0);
    }

    private void updateHeaderContext() {
        if (tvCoachContext != null) {
            int remaining = Math.max(0, calorieGoal - consumedCalories);
            tvCoachContext.setText(String.format(Locale.getDefault(),
                    "Goal: %s  •  %,d kcal left today", userGoal, remaining));
        }
    }

    private void sendUserQuestion(String query) {
        addBubble("You: " + query, true);
        String answer = generateAnswer(query);
        addBubble("AI Coach: " + answer, false);
        scrollChat.post(() -> scrollChat.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void addBubble(String text, boolean isUser) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 10);
        card.setLayoutParams(params);
        card.setRadius(12f);
        card.setCardElevation(1.5f);
        card.setCardBackgroundColor(isUser ? Color.parseColor("#E8F5E9") : Color.WHITE);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#1A2E1A"));
        tv.setTextSize(13.5f);
        tv.setLineSpacing(4f, 1.15f);
        tv.setPadding(28, 22, 28, 22);
        card.addView(tv);

        layoutChatMessages.addView(card);
    }

    private String extractName(String rawQuery) {
        Pattern p = Pattern.compile("(?:my name is|call me|name is|say my name)\\s+([a-zA-Z]+)", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(rawQuery);
        if (m.find()) {
            String found = m.group(1);
            if (found != null && !found.isEmpty()) {
                return found.substring(0, 1).toUpperCase(Locale.ROOT) + found.substring(1).toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }

    private String generateAnswer(String rawQuery) {
        String trimmed = rawQuery.trim();
        String q = trimmed.toLowerCase(Locale.ROOT);

        // Name detection / greeting
        String detectedName = extractName(trimmed);
        if (detectedName != null) {
            userName = detectedName;
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putString("userName", userName).apply();
            return "Hello, " + userName + ". I have noted your name and will tailor guidance to your " + userGoal + " goal.";
        }

        if (q.equals("hello") || q.equals("hi") || q.equals("hey") || q.contains("my name")) {
            return "Hello, " + userName + ". How can I help you with your nutrition, daily meals, or general questions today?";
        }

        if (q.equals("in english") || q.contains("speak english") || q.contains("english please")) {
            return "Sure, " + userName + ". All responses are in clear English. Ask me about your daily diet, macros, meals, study tips, or coding.";
        }

        int remainingKcal = calorieGoal - consumedCalories;
        int proteinLeft = Math.max(0, proteinGoal - consumedProtein);
        int carbsLeft = Math.max(0, carbsGoal - consumedCarbs);
        int fatLeft = Math.max(0, fatGoal - consumedFat);

        // Date & Time
        if (q.contains("time") || q.contains("date") || q.contains("today's date") || q.contains("what day")) {
            String now = new SimpleDateFormat("EEEE, MMM dd, yyyy — hh:mm a", Locale.US).format(new Date());
            return "Current date and time: " + now + ".";
        }

        // Biryani advice
        if (q.contains("biryani")) {
            return "For biryani, keep portions measured (around 1 standard bowl/plate), pair it with plain yogurt/raita and fresh salad, and avoid excess oil pooled at the bottom.";
        }

        // Calorie & macro status
        if (q.contains("status") || q.contains("calorie") || q.contains("kcal") || q.contains("left") || q.contains("remaining") || q.contains("macro")) {
            String calorieLine = (remainingKcal >= 0)
                    ? String.format(Locale.US, "You have consumed %,d of %,d kcal today (%,d kcal remaining).", consumedCalories, calorieGoal, remainingKcal)
                    : String.format(Locale.US, "You have consumed %,d kcal, which is %,d kcal above your %,d kcal target.", consumedCalories, Math.abs(remainingKcal), calorieGoal);

            return calorieLine + String.format(Locale.US,
                    "\nMacros — Protein: %dg/%dg (%dg left) • Carbs: %dg/%dg (%dg left) • Fats: %dg/%dg (%dg left).",
                    consumedProtein, proteinGoal, proteinLeft,
                    consumedCarbs, carbsGoal, carbsLeft,
                    consumedFat, fatGoal, fatLeft);
        }

        // Today's diet / meals / protein
        if (q.contains("diet") || q.contains("meal") || q.contains("breakfast") || q.contains("lunch") || q.contains("dinner") || q.contains("eat") || q.contains("food") || q.contains("protein")) {
            String mealFocus;
            if ("Lose Weight".equalsIgnoreCase(userGoal)) {
                mealFocus = "prioritize lean protein, high-fiber vegetables, and controlled carb portions";
            } else if ("Gain Muscle".equalsIgnoreCase(userGoal)) {
                mealFocus = "include consistent protein servings alongside complex carbs like oats, rice, or potatoes";
            } else {
                mealFocus = "keep balanced plates with protein, whole grains/carbs, healthy fats, and vegetables";
            }

            return String.format(Locale.US,
                    "For your %s goal, you have %,d kcal and %dg protein remaining today. Aim to %s—good options include eggs, grilled chicken or fish, lentils, Greek yogurt/plain yogurt, and salads.",
                    userGoal, Math.max(0, remainingKcal), proteinLeft, mealFocus);
        }

        // Hydration
        if (q.contains("water") || q.contains("hydrat")) {
            return "Aim for roughly 7–8 glasses of water throughout the day, especially around meals and physical activity, to support energy and digestion.";
        }

        // Coding / Android / Technical questions
        if (q.contains("error") || q.contains("xml") || q.contains("android") || q.contains("java") || q.contains("code") || q.contains("bug") || q.contains("gradle") || q.contains("programming")) {
            return "To resolve a coding or Android issue efficiently:\n" +
                    "1. Check the exact error message, file name, and line number.\n" +
                    "2. Verify view IDs, imports, and resource names match across XML and Java.\n" +
                    "3. Run Clean Project and Rebuild Project.\n" +
                    "Share the specific error or snippet if you need targeted help.";
        }

        // Study / productivity questions
        if (q.contains("study") || q.contains("exam") || q.contains("focus") || q.contains("assignment") || q.contains("productive")) {
            return "For steady focus and retention:\n" +
                    "1. Work in focused 25–40 minute blocks with short 5–10 minute breaks.\n" +
                    "2. Tackle the highest-priority or most challenging topic first.\n" +
                    "3. Summarize key points in your own words after each session.";
        }

        // Clean, professional general fallback
        return "I can help with your daily diet, calorie and macro tracking, meal ideas, study habits, or general coding questions. Please share a bit more detail on what you would like to focus on.";
    }
}