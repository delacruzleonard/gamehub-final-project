package com.example.gamehub;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private EditText firstNameEdit, lastNameEdit, emailEdit, passEdit, confirmPassEdit;
    private boolean isPassVisible = false;
    private boolean isConfirmPassVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.register_page);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Initialize UI Elements
        firstNameEdit = findViewById(R.id.first_name);
        lastNameEdit = findViewById(R.id.last_name);
        emailEdit = findViewById(R.id.email_create_acc);
        passEdit = findViewById(R.id.create_pass);
        confirmPassEdit = findViewById(R.id.confirm_create_pass);

        ImageView backBtn = findViewById(R.id.back_button2);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> finish());
        }

        TextView signInLink = findViewById(R.id.already_login_button);
        if (signInLink != null) {
            signInLink.setOnClickListener(v -> finish());
        }

        // Parent Toggle Eye Icon
        ImageView eyeIcon = findViewById(R.id.register_eye_icon);
        if (eyeIcon != null) {
            eyeIcon.setOnClickListener(v -> togglePassword(passEdit, eyeIcon, true));
        }

        ImageView eyeIcon2 = findViewById(R.id.register_eye_icon2);
        if (eyeIcon2 != null) {
            eyeIcon2.setOnClickListener(v -> togglePassword(confirmPassEdit, eyeIcon2, false));
        }

        LinearLayout registerBtn = findViewById(R.id.register_button);
        if (registerBtn != null) {
            registerBtn.setOnClickListener(v -> registerUser());
        }
    }

    private void togglePassword(EditText editText, ImageView icon, boolean first) {
        if (first) {
            isPassVisible = !isPassVisible;
            if (isPassVisible) {
                editText.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                icon.setAlpha(1.0f);
            } else {
                editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                icon.setAlpha(0.6f);
            }
        } else {
            isConfirmPassVisible = !isConfirmPassVisible;
            if (isConfirmPassVisible) {
                editText.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                icon.setAlpha(1.0f);
            } else {
                editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                icon.setAlpha(0.6f);
            }
        }
        editText.setSelection(editText.getText().length());
    }

    private void registerUser() {
        String firstName = firstNameEdit.getText().toString().trim();
        String lastName = lastNameEdit.getText().toString().trim();
        String email = emailEdit.getText().toString().trim();
        String password = passEdit.getText().toString().trim();
        String confirmPassword = confirmPassEdit.getText().toString().trim();

        // Precision Validation
        if (TextUtils.isEmpty(firstName)) {
            firstNameEdit.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(lastName)) {
            lastNameEdit.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(email)) {
            emailEdit.setError("Required");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEdit.setError("Invalid Email");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            passEdit.setError("Required");
            return;
        }
        if (password.length() < 6) {
            passEdit.setError("Password must be at least 6 characters");
            return;
        }
        if (!password.equals(confirmPassword)) {
            confirmPassEdit.setError("Passwords do not match");
            return;
        }

        // Firebase Auth Creation
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            saveUserProfile(user.getUid(), firstName, lastName);
                        }
                    } else {
                        String errorMsg = ErrorHandler.getFriendlyMessage(task.getException());
                        Toast.makeText(RegisterActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserProfile(String uid, String fName, String lName) {
        HashMap<String, Object> userData = new HashMap<>();
        userData.put("firstName", fName);
        userData.put("lastName", lName);
        userData.put("gamesCount", 0);
        userData.put("savedGamesCount", 0);

        mDatabase.child("Users").child(uid).setValue(userData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(RegisterActivity.this, "Account Created Successfully!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
                    startActivity(intent);
                    finishAffinity(); // Clear stack
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(RegisterActivity.this, "Profile error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}