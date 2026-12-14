package com.example.nutriscanai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "NutriScanPrefs";
    private static final String KEY_OFFLINE_MODE = "offline_mode";

    private TextView tvAuthTitle, tvForgotPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLoginSubmit, btnToggleMode, btnGuestLogin;
    private ProgressBar progressAuth;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private boolean isRegisterMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvAuthTitle = findViewById(R.id.tvAuthTitle);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLoginSubmit = findViewById(R.id.btnLoginSubmit);
        btnToggleMode = findViewById(R.id.btnToggleMode);
        btnGuestLogin = findViewById(R.id.btnGuestLogin);
        progressAuth = findViewById(R.id.progressAuth);

        btnToggleMode.setOnClickListener(v -> toggleAuthMode());
        btnLoginSubmit.setOnClickListener(v -> handleEmailAuth());
        tvForgotPassword.setOnClickListener(v -> handlePasswordReset());
        btnGuestLogin.setOnClickListener(v -> handleGuestSignIn());
    }

    private void toggleAuthMode() {
        isRegisterMode = !isRegisterMode;
        if (isRegisterMode) {
            tvAuthTitle.setText("Create Account");
            btnLoginSubmit.setText("Create Account");
            btnToggleMode.setText("Already have an account? Sign In");
        } else {
            tvAuthTitle.setText("Welcome Back");
            btnLoginSubmit.setText("Sign In");
            btnToggleMode.setText("New here? Create an Account");
        }
    }

    private void handleEmailAuth() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        if (isRegisterMode) {
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> routeAfterAuth())
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Toast.makeText(this, "Offline mode mein ja rahe hain", Toast.LENGTH_SHORT).show();
                        enterOfflineMode();
                    });
        } else {
            auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> routeAfterAuth())
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Toast.makeText(this, "Offline mode mein ja rahe hain", Toast.LENGTH_SHORT).show();
                        enterOfflineMode();
                    });
        }
    }

    private void handleGuestSignIn() {
        setLoading(true);
        auth.signInAnonymously()
                .addOnSuccessListener(result -> routeAfterAuth())
                .addOnFailureListener(e -> {
                    // Net band ho to guest login ko rokein nahi, seedha offline mode mein le jayein
                    setLoading(false);
                    enterOfflineMode();
                });
    }

    private void enterOfflineMode() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_OFFLINE_MODE, true).apply();

        Intent next = new Intent(LoginActivity.this, HomeDashboardActivity.class);
        next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(next);
        finish();
    }

    private void handlePasswordReset() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "Enter your email above first", Toast.LENGTH_SHORT).show();
            return;
        }
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Password reset email sent", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Net nahi hai, reset email nahi bheji ja saki", Toast.LENGTH_SHORT).show());
    }

    private void routeAfterAuth() {
        if (auth.getCurrentUser() == null) {
            setLoading(false);
            enterOfflineMode();
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    setLoading(false);
                    boolean hasGoal = doc.exists() && doc.getLong("dailyCalorieGoal") != null
                            && doc.getLong("dailyCalorieGoal") > 0;
                    Intent next = new Intent(LoginActivity.this,
                            hasGoal ? HomeDashboardActivity.class : GoalSetupActivity.class);
                    next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(next);
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Intent next = new Intent(LoginActivity.this, HomeDashboardActivity.class);
                    next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(next);
                    finish();
                });
    }

    private void setLoading(boolean loading) {
        progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLoginSubmit.setEnabled(!loading);
        btnGuestLogin.setEnabled(!loading);
        btnToggleMode.setEnabled(!loading);
    }
}