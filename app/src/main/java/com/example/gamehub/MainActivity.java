package com.example.gamehub;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.animation.CycleInterpolator;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;

public class MainActivity extends AppCompatActivity {
    
    private FirebaseAuth mAuth;
    private boolean isPassVisible = false;

    // UI Elements
    private TextInputLayout emailLayout, passwordLayout;
    private EditText emailEdit, passwordEdit;
    private View loginBtn;
    private ProgressBar loginProgress;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();

        // Show the loading screen first
        setContentView(R.layout.loading_screen);

        ProgressBar initProgress = findViewById(R.id.loading_progress);
        TextView loadingText = findViewById(R.id.loading_text);

        // Simulate loading progress
        new Thread(() -> {
            for (int i = 0; i <= 100; i++) {
                try {
                    Thread.sleep(25);
                    int finalI = i;
                    runOnUiThread(() -> {
                        initProgress.setProgress(finalI);
                        loadingText.setText("Initializing... " + finalI + "%");

                        if (finalI == 100) {
                            // Switch to Login UI
                            setContentView(R.layout.login_page);
                            setupLoginLogic();

                            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login), (v, insets) -> {
                                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                                return insets;
                            });
                        }
                    });
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void setupLoginLogic() {
        // Initialize UI components
        emailLayout = findViewById(R.id.email_input_layout);
        passwordLayout = findViewById(R.id.password_input_layout);
        emailEdit = findViewById(R.id.email_add);
        passwordEdit = findViewById(R.id.pass);
        loginProgress = findViewById(R.id.login_progress);
        loginBtn = findViewById(R.id.login_button);

        TextView forgotPassBtn = findViewById(R.id.forgot_pass);
        TextView signUpLink = findViewById(R.id.sign_up_link);
        ImageView eyeIcon = findViewById(R.id.r76hgukgdal9);

        // Setup real-time error clearing
        setupInputWatchers();

        if (eyeIcon != null) {
            eyeIcon.setOnClickListener(v -> {
                isPassVisible = !isPassVisible;
                if (isPassVisible) {
                    // Show password as plain text
                    passwordEdit.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                    eyeIcon.setAlpha(1.0f); // fully bright = visible
                } else {
                    // Hide password as dots
                    passwordEdit.setTransformationMethod(PasswordTransformationMethod.getInstance());
                    eyeIcon.setAlpha(0.4f); // dimmed = hidden
                }
                passwordEdit.setSelection(passwordEdit.getText().length());
            });
        }

        if (forgotPassBtn != null) {
            forgotPassBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ForgotPassActivity.class)));
        }

        if (signUpLink != null) {
            signUpLink.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, RegisterActivity.class)));
        }

        if (loginBtn != null) {
            loginBtn.setOnClickListener(v -> handleLogin());
        }
    }

    private void setupInputWatchers() {
        emailEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                emailLayout.setError(null);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        passwordEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                passwordLayout.setError(null);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void handleLogin() {
        String email = emailEdit.getText().toString().trim();
        String password = passwordEdit.getText().toString();

        // Premium Detail: Visual validation with focus control
        if (TextUtils.isEmpty(email)) {
            applyFieldError(emailLayout, "Please provide your registered email.");
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            applyFieldError(emailLayout, "Invalid format: Check your email structure.");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            applyFieldError(passwordLayout, "Authentication failed: Password is required.");
            return;
        }

        if (password.length() < 6) {
            applyFieldError(passwordLayout, "Security check: Password must be at least 6 characters.");
            return;
        }

        // Processing State
        setLoadingState(true);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoadingState(false);

                    if (task.isSuccessful()) {
                        Toast.makeText(MainActivity.this, "Welcome Back!", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(MainActivity.this, HomeActivity.class));
                        finish();
                    } else {
                        handleFirebaseError(task.getException());
                    }
                });
    }

    private void handleFirebaseError(Exception exception) {
        String message = "Authentication failed. Please try again.";
        
        // Ensure layouts are ready to show errors
        emailLayout.setErrorEnabled(true);
        passwordLayout.setErrorEnabled(true);

        if (exception instanceof FirebaseAuthException) {
            String errorCode = ((FirebaseAuthException) exception).getErrorCode();

            // Handle "User Not Found" cases
            if (errorCode.equals("ERROR_USER_NOT_FOUND") || errorCode.contains("user-not-found")) {
                message = "Account not found: This email is not registered.";
                applyFieldError(emailLayout, message);
            } 
            // Handle "Wrong Password" cases
            else if (errorCode.equals("ERROR_WRONG_PASSWORD") || errorCode.contains("wrong-password")) {
                message = "Incorrect password. Please try again.";
                applyFieldError(passwordLayout, message);
            }
            // Handle "Invalid Email" cases
            else if (errorCode.equals("ERROR_INVALID_EMAIL") || errorCode.contains("invalid-email")) {
                message = "Invalid email format.";
                applyFieldError(emailLayout, message);
            }
            // Other specific cases
            else if (errorCode.equals("ERROR_USER_DISABLED")) {
                message = "This account has been disabled.";
            } else if (errorCode.equals("ERROR_TOO_MANY_REQUESTS")) {
                message = "Too many attempts. Locked for 5 minutes.";
            } else if (errorCode.equals("ERROR_NETWORK_REQUEST_FAILED")) {
                message = "No internet connection.";
            }
        } 
        
        // Fallback for specific Exception types if errorCode check fails
        if (exception instanceof com.google.firebase.auth.FirebaseAuthInvalidUserException) {
            message = "Account not found: This email is not registered.";
            applyFieldError(emailLayout, message);
        } else if (exception instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
            message = "Incorrect password. Please try again.";
            applyFieldError(passwordLayout, message);
        }

        // Show the message as a Toast for extra visibility
        Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
    }

    /**
     * Premium UI Helper: Applies error text, triggers shake animation, and requests focus.
     */
    private void applyFieldError(TextInputLayout layout, String message) {
        layout.setError(message);
        shakeView(layout);
        if (layout.getEditText() != null) {
            layout.getEditText().requestFocus();
        }
    }

    /**
     * Tactile Shake Animation for tactile feedback on validation failure.
     */
    private void shakeView(View view) {
        ObjectAnimator shake = ObjectAnimator.ofFloat(view, "translationX", 0, 25, -25, 25, -25, 15, -15, 6, -6, 0);
        shake.setDuration(500);
        shake.setInterpolator(new CycleInterpolator(1));
        shake.start();
    }

    private void setLoadingState(boolean isLoading) {
        loginBtn.setEnabled(!isLoading);
        loginBtn.setAlpha(isLoading ? 0.6f : 1.0f);
        loginProgress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
    }
}