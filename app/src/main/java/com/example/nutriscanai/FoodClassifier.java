package com.example.nutriscanai;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public class FoodClassifier {

    private static final int INPUT_SIZE = 224;
    private static final int PIXEL_SIZE = 3;
    private static final int BYTES_PER_CHANNEL = 4;

    // 0 = [0..255], 1 = [0..1], 2 = [-1..1]
    private static final int NORM_MODE = 0;
    private static final float MIN_CONFIDENCE = 0.65f;

    private final Interpreter interpreter;
    private final List<String> labels;

    public static class Result {
        public final String label;
        public final float confidence;
        public final boolean isConfident;

        public Result(String label, float confidence, boolean isConfident) {
            this.label = label;
            this.confidence = confidence;
            this.isConfident = isConfident;
        }
    }

    public FoodClassifier(Context context, String modelPath, String labelsPath) throws IOException {
        MappedByteBuffer modelBuffer = loadModelFile(context, modelPath);
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);
        this.interpreter = new Interpreter(modelBuffer, options);
        this.labels = loadLabels(context, labelsPath);
    }

    private MappedByteBuffer loadModelFile(Context context, String modelPath) throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd(modelPath);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    private List<String> loadLabels(Context context, String labelsPath) throws IOException {
        List<String> labelList = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.getAssets().open(labelsPath))
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    labelList.add(trimmed);
                }
            }
        }
        return labelList;
    }

    public Result classify(Bitmap bitmap) {
        Bitmap safeBitmap = bitmap.getConfig() == Bitmap.Config.ARGB_8888
                ? bitmap
                : bitmap.copy(Bitmap.Config.ARGB_8888, false);
        Bitmap resized = Bitmap.createScaledBitmap(safeBitmap, INPUT_SIZE, INPUT_SIZE, true);

        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(
                INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE * BYTES_PER_CHANNEL
        );
        inputBuffer.order(ByteOrder.nativeOrder());

        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
        resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);

        for (int pixel : pixels) {
            float r = (pixel >> 16) & 0xFF;
            float g = (pixel >> 8) & 0xFF;
            float b = pixel & 0xFF;

            if (NORM_MODE == 1) {
                r /= 255.0f;
                g /= 255.0f;
                b /= 255.0f;
            } else if (NORM_MODE == 2) {
                r = r / 127.5f - 1.0f;
                g = g / 127.5f - 1.0f;
                b = b / 127.5f - 1.0f;
            }

            inputBuffer.putFloat(r);
            inputBuffer.putFloat(g);
            inputBuffer.putFloat(b);
        }

        float[][] output = new float[1][labels.size()];
        interpreter.run(inputBuffer, output);

        int bestIdx = 0;
        float bestScore = output[0][0];
        for (int i = 1; i < output[0].length; i++) {
            if (output[0][i] > bestScore) {
                bestScore = output[0][i];
                bestIdx = i;
            }
        }

        float clampedConfidence = Math.max(0.0f, Math.min(1.0f, bestScore));
        String predictedLabel = bestIdx < labels.size() ? labels.get(bestIdx) : "unknown";
        boolean confident = clampedConfidence >= MIN_CONFIDENCE;
        return new Result(predictedLabel, clampedConfidence, confident);
    }

    public void close() {
        if (interpreter != null) {
            interpreter.close();
        }
    }
}