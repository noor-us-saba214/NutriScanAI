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
import java.util.ArrayList;

public class ScanActivity extends AppCompatActivity {

    private ImageView ivFoodPreview;
    private EditText etDishName;
    private TextView tvConfidence, tvDailyLogList;
    private FoodClassifier foodClassifier;

    // Jo photo gallery ya camera se aati hai woh yahan save hoti hai
    private Bitmap selectedBitmap;

    // Daily log mein jo items add honge unki list
    private static final ArrayList<String> dailyLogItems = new ArrayList<>();

    private final ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        try {
                            selectedBitmap = uriToBitmap(imageUri);
                            ivFoodPreview.setImageBitmap(selectedBitmap);
                        } catch (IOException e) {
                            Toast.makeText(this, "Image load nahi ho saki", Toast.LENGTH_SHORT).show();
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
        setContentView(R.layout.activity_scan);

        ivFoodPreview = findViewById(R.id.ivFoodPreview);
        etDishName = findViewById(R.id.etDishName);
        tvConfidence = findViewById(R.id.tvConfidence);
        tvDailyLogList = findViewById(R.id.tvDailyLogList);

        Button btnGallery = findViewById(R.id.btnGallery);
        Button btnCamera = findViewById(R.id.btnCamera);
        Button btnAnalyze = findViewById(R.id.btnAnalyze);
        Button btnAddToLog = findViewById(R.id.btnAddToLog);

        // Sab text ko black rakhein taake white background par saaf nazar aaye
        etDishName.setTextColor(Color.BLACK);
        etDishName.setHintTextColor(Color.DKGRAY);
        tvConfidence.setTextColor(Color.BLACK);
        tvDailyLogList.setTextColor(Color.BLACK);

        // Agar pehle se koi log items hain to dikha dein
        refreshDailyLogView();

        try {
            foodClassifier = new FoodClassifier(this, "food_classifier.tflite", "labels.txt");
        } catch (IOException e) {
            Toast.makeText(this, "Model load karne mein masla aaya", Toast.LENGTH_LONG).show();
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
                Toast.makeText(this, "Pehle Gallery ya Camera se photo lein", Toast.LENGTH_SHORT).show();
                return;
            }
            if (foodClassifier == null) {
                Toast.makeText(this, "Model tayyar nahi hai", Toast.LENGTH_SHORT).show();
                return;
            }

            FoodClassifier.Result res = foodClassifier.classify(selectedBitmap);
            int percent = Math.round(res.confidence * 100);

            etDishName.setTextColor(Color.BLACK);
            etDishName.setText(res.label);

            tvConfidence.setTextColor(Color.BLACK);
            tvConfidence.setText("Match: " + percent + "%");
        });

        btnAddToLog.setOnClickListener(v -> {
            String foodName = etDishName.getText().toString().trim();
            if (foodName.isEmpty()) {
                Toast.makeText(this, "Pehle khane ka naam aane dein ya likhein", Toast.LENGTH_SHORT).show();
                return;
            }

            dailyLogItems.add(foodName);
            refreshDailyLogView();
            Toast.makeText(this, foodName + " list mein add ho gaya", Toast.LENGTH_SHORT).show();
        });
    }

    private void refreshDailyLogView() {
        tvDailyLogList.setTextColor(Color.BLACK);
        if (dailyLogItems.isEmpty()) {
            tvDailyLogList.setText("Today's Log: Abhi koi item add nahi hua.");
            return;
        }

        StringBuilder sb = new StringBuilder("Today's Log:\n");
        for (int i = 0; i < dailyLogItems.size(); i++) {
            sb.append(i + 1).append(". ").append(dailyLogItems.get(i)).append("\n");
        }
        tvDailyLogList.setText(sb.toString());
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