package com.example.gamehub;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPassActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private EditText emailEdit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.forgot_pass_page);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();

        // Initialize UI
        emailEdit = findViewById(R.id.email_forgot);
        ImageView backBtn = findViewById(R.id.back_button);
        LinearLayout backToLogin = findViewById(R.id.back_login_button);
        LinearLayout sendBtn = findViewById(R.id.rj5q4r2qqo1); // ID from layout for Send button

        if (backBtn != null) {
            backBtn.setOnClickListener(v -> finish());
        }

        if (backToLogin != null) {
            backToLogin.setOnClickListener(v -> finish());
        }

        if (sendBtn != null) {
            sendBtn.setOnClickListener(v -> sendResetEmail());
        }
    }

    private void sendResetEmail() {
        String email = emailEdit.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            emailEdit.setError("Required");
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEdit.setError("Invalid Email");
            return;
        }

        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(ForgotPassActivity.this, "Reset email sent! Check your inbox.", Toast.LENGTH_LONG).show();
                        finish(); // Return to Login
                    } else {
                        String errorMsg = ErrorHandler.getFriendlyMessage(task.getException());
                        Toast.makeText(ForgotPassActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }
}