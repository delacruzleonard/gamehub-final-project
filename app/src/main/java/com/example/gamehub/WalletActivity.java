package com.example.gamehub;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class WalletActivity extends AppCompatActivity {

    private int selectedRp = 0;
    private String selectedPayment = "";

    // Payment method cards
    private MaterialCardView gcashCard, mayaCard, paypalCard;
    // Payment method price labels
    private TextView priceGcash, priceMaya, pricePaypal;

    // Package cards
    private MaterialCardView[] packageCards;
    private final int[] packageValues = {320, 640, 960, 1600, 3200, 24000};

    // Bottom Bar
    private TextView bottomBarRp, bottomBarPrice;
    private MaterialButton buyNowBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallet);

        // Setup Back Button
        ImageView backBtn = findViewById(R.id.wallet_back_btn);
        backBtn.setOnClickListener(v -> finish());

        // Setup Link New button
        MaterialCardView linkNewBtn = findViewById(R.id.wallet_link_new_btn);
        linkNewBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Link new payment method functionality coming soon!", Toast.LENGTH_SHORT).show();
        });

        initViews();
        setupPackageClickListeners();
        setupPaymentClickListeners();

        buyNowBtn.setOnClickListener(v -> {
            if (selectedRp == 0) {
                Toast.makeText(this, "Please select a top-up amount first", Toast.LENGTH_SHORT).show();
            } else if (selectedPayment.isEmpty()) {
                Toast.makeText(this, "Please select a payment method", Toast.LENGTH_SHORT).show();
            } else {
                processTransaction();
            }
        });
    }

    private void processTransaction() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "You need to be logged in to top-up.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference walletRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid())
                .child("walletBalance");

        // Disable button while processing
        buyNowBtn.setEnabled(false);
        buyNowBtn.setText("Processing...");

        walletRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                int currentBalance = 0;
                if (snapshot.exists()) {
                    currentBalance = snapshot.getValue(Integer.class) != null ? snapshot.getValue(Integer.class) : 0;
                }
                
                int newBalance = currentBalance + selectedRp;
                walletRef.setValue(newBalance).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(WalletActivity.this, "Successfully topped up " + selectedRp + " RP using " + selectedPayment + "!", Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        Toast.makeText(WalletActivity.this, "Transaction failed. Please try again.", Toast.LENGTH_SHORT).show();
                        buyNowBtn.setEnabled(true);
                        buyNowBtn.setText("Buy Now");
                    }
                });
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(WalletActivity.this, "Database error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                buyNowBtn.setEnabled(true);
                buyNowBtn.setText("Buy Now");
            }
        });
    }

    private void initViews() {
        packageCards = new MaterialCardView[]{
                findViewById(R.id.pkg_320),
                findViewById(R.id.pkg_640),
                findViewById(R.id.pkg_960),
                findViewById(R.id.pkg_1600),
                findViewById(R.id.pkg_3200),
                findViewById(R.id.pkg_24000)
        };

        gcashCard = findViewById(R.id.pay_gcash);
        mayaCard = findViewById(R.id.pay_maya);
        paypalCard = findViewById(R.id.pay_paypal);

        priceGcash = findViewById(R.id.price_gcash);
        priceMaya = findViewById(R.id.price_maya);
        pricePaypal = findViewById(R.id.price_paypal);

        bottomBarRp = findViewById(R.id.bottom_bar_rp);
        bottomBarPrice = findViewById(R.id.bottom_bar_price);
        buyNowBtn = findViewById(R.id.buy_now_btn);
    }

    private void setupPackageClickListeners() {
        for (int i = 0; i < packageCards.length; i++) {
            final int index = i;
            packageCards[i].setOnClickListener(v -> selectPackage(index));
        }
    }

    private void setupPaymentClickListeners() {
        gcashCard.setOnClickListener(v -> selectPayment(gcashCard, "GCash"));
        mayaCard.setOnClickListener(v -> selectPayment(mayaCard, "Maya"));
        paypalCard.setOnClickListener(v -> selectPayment(paypalCard, "PayPal"));
    }

    private void selectPackage(int index) {
        selectedRp = packageValues[index];

        // Reset all package cards to dark grey border
        for (MaterialCardView card : packageCards) {
            card.setStrokeColor(Color.parseColor("#2D2D2D"));
            card.setCardBackgroundColor(Color.parseColor("#1D1D1D"));
        }

        // Highlight selected with GameHub red style
        MaterialCardView selectedCard = packageCards[index];
        selectedCard.setStrokeColor(Color.parseColor("#FF4D4D"));
        selectedCard.setCardBackgroundColor(Color.parseColor("#2A1A1A"));

        // Update payment prices explicitly 1:1 PHP
        String priceText = String.format("₱ %,d.00", selectedRp);
        priceGcash.setText(priceText);
        priceMaya.setText(priceText);
        pricePaypal.setText(priceText);

        // Update bottom bar
        bottomBarRp.setText(String.format("%,d RP", selectedRp));
        bottomBarPrice.setText(priceText);
    }

    private void selectPayment(MaterialCardView selectedCard, String method) {
        selectedPayment = method;

        // Reset all payment cards to dark grey border
        gcashCard.setStrokeColor(Color.parseColor("#2D2D2D"));
        mayaCard.setStrokeColor(Color.parseColor("#2D2D2D"));
        paypalCard.setStrokeColor(Color.parseColor("#2D2D2D"));

        // Highlight selected with GameHub red style
        selectedCard.setStrokeColor(Color.parseColor("#FF4D4D"));
    }
}
