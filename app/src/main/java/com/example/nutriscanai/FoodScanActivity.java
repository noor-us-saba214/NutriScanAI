package com.example.nutriscanai;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

public class FoodScanActivity extends AppCompatActivity {

    private ImageView ivFoodPreview;
    private EditText etDishName;
    private TextView tvConfidence, tvNutritionInfo, tvDailyLogList;
    private FoodClassifier foodClassifier;

    private Bitmap selectedBitmap;

    private final ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        try {
                            selectedBitmap = uriToBitmap(imageUri);
                            ivFoodPreview.setImageBitmap(selectedBitmap);
                        } catch (IOException e) {
                            Toast.makeText(this, "Failed to load the image.", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getExtras() != null) {
                    Bitmap photo = (Bitmap) result.getData().getExtras().get("data");
                    if (photo != null) {
                        selectedBitmap = photo;
                        ivFoodPreview.setImageBitmap(selectedBitmap);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_scan);

        ivFoodPreview = findViewById(R.id.ivFoodPreview);
        etDishName = findViewById(R.id.etDishName);
        tvConfidence = findViewById(R.id.tvConfidence);
        tvNutritionInfo = findViewById(R.id.tvNutritionInfo);
        tvDailyLogList = findViewById(R.id.tvDailyLogList);

        Button btnGallery = findViewById(R.id.btnGallery);
        Button btnCamera = findViewById(R.id.btnCamera);
        Button btnAnalyze = findViewById(R.id.btnAnalyze);
        Button btnAddToLog = findViewById(R.id.btnAddToLog);

        // Sab text aur hints ko black / dark grey rakhein
        etDishName.setTextColor(Color.BLACK);
        etDishName.setHintTextColor(Color.DKGRAY);
        tvConfidence.setTextColor(Color.BLACK);
        tvNutritionInfo.setTextColor(Color.BLACK);
        tvDailyLogList.setTextColor(Color.BLACK);

        // Screen khulte hi jo items LogStore mein hain unhein dikhayein
        refreshDailyLogView();

        try {
            foodClassifier = new FoodClassifier(this, "food_classifier.tflite", "labels.txt");
        } catch (IOException e) {
            Toast.makeText(this, "There was a problem loading the model. Please try again.", Toast.LENGTH_LONG).show();
        }

        btnGallery.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            galleryLauncher.launch(intent);
        });

        btnCamera.setOnClickListener(v -> {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(intent);
        });

        btnAnalyze.setOnClickListener(v -> {
            if (selectedBitmap == null) {
                Toast.makeText(this, "Take or choose a photo from Gallery or Camera first.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (foodClassifier == null) {
                Toast.makeText(this, "The AI model is not ready yet. Please try again in a moment.", Toast.LENGTH_SHORT).show();
                return;
            }

            FoodClassifier.Result res = foodClassifier.classify(selectedBitmap);
            int percent = Math.round(res.confidence * 100);

            etDishName.setTextColor(Color.BLACK);
            etDishName.setText(res.label);

            tvConfidence.setTextColor(Color.BLACK);
            tvConfidence.setText(percent + "% Match");

            tvNutritionInfo.setTextColor(Color.BLACK);
            tvNutritionInfo.setText(getNutritionText(res.label));
        });

        btnAddToLog.setOnClickListener(v -> {
            String foodName = etDishName.getText().toString().trim();
            if (foodName.isEmpty()) {
                Toast.makeText(this, "Please wait for or enter a food name first.", Toast.LENGTH_SHORT).show();
                return;
            }

            String nutrition = getNutritionText(foodName);
            tvNutritionInfo.setTextColor(Color.BLACK);
            tvNutritionInfo.setText(nutrition);

            LogStore.addFood(foodName + " (" + nutrition + ")");
            tvDailyLogList.setTextColor(Color.BLACK);
            refreshDailyLogView();
            Toast.makeText(this, foodName + "Added to Today's Log.", Toast.LENGTH_SHORT).show();
        });
    }

    private String getNutritionText(String label) {
        if (label == null) return "Calories: -- | Protein: -- | Carbs: -- | Fats: --";
        switch (label.trim().toLowerCase()) {
            case "biryani":
            case "chicken biryani":
                return "Calories: 540 kcal | Protein: 28g | Carbs: 65g | Fats: 18g";
            case "chocolate":
                return "Calories: 220 kcal | Protein: 3g | Carbs: 25g | Fats: 12g";
            case "egg":
                return "Calories: 78 kcal | Protein: 6g | Carbs: 0.6g | Fats: 5g";
            case "fruits":
                return "Calories: 95 kcal | Protein: 1g | Carbs: 25g | Fats: 0.3g";
            case "roti":
                return "Calories: 120 kcal | Protein: 3.5g | Carbs: 22g | Fats: 2g";
            case "salad":
                return "Calories: 65 kcal | Protein: 2g | Carbs: 10g | Fats: 2g";
            case "vegetable":
                return "Calories: 140 kcal | Protein: 4g | Carbs: 18g | Fats: 6g";
            default:
                return "Calories: 250 kcal | Protein: 10g | Carbs: 30g | Fats: 9g";
        }
    }

    private void refreshDailyLogView() {
        tvDailyLogList.setTextColor(Color.BLACK);
        String logText = LogStore.getFormattedList();

        if (logText == null || logText.trim().isEmpty() || logText.contains("Abhi koi item add nahi hua")) {
            logText = "No items added yet.";
        }

        tvDailyLogList.setText("Today's Log:\n" + logText);
    }

    private Bitmap uriToBitmap(Uri uri) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            return ImageDecoder.decodeBitmap(source, (decoder, info, src) ->
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE));
        } else {
            return MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (foodClassifier != null) {
            foodClassifier.close();
        }
    }
}