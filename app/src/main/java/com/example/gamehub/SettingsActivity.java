package com.example.gamehub;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings_page);

        // Back button functionality
        ImageView backButton = findViewById(R.id.back_button);
        if (backButton != null) {
            backButton.setOnClickListener(v -> finish());
        }

        // Wallet functionality
        View walletBtn = findViewById(R.id.settings_wallet_btn);
        if (walletBtn != null) {
            walletBtn.setOnClickListener(v -> {
                Intent intent = new Intent(SettingsActivity.this, WalletActivity.class);
                startActivity(intent);
            });
        }

        // Log out functionality
        View logoutButton = findViewById(R.id.logout_button_container);
        if (logoutButton != null) {
            logoutButton.setOnClickListener(v -> {
                // Redirect to Login Screen (MainActivity)
                Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }
    }
}
