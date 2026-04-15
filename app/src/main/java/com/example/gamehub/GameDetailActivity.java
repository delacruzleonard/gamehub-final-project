package com.example.gamehub;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.view.LayoutInflater;
import android.widget.RelativeLayout;
import java.util.Random;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageButton;
import androidx.core.view.WindowCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import android.widget.ImageView;

import java.util.HashMap;
import java.util.Map;

public class GameDetailActivity extends AppCompatActivity {

    public static final String EXTRA_GAME = "extra_game";

    private GameModel game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Edge-to-edge — hero image fills under status bar
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_game_detail);

        // Get game from intent
        game = (GameModel) getIntent().getSerializableExtra(EXTRA_GAME);
        if (game == null) {
            finish();
            return;
        }

        setupViews();
        enterAnimation();
    }

    private void setupViews() {
        // ─── Hero Image ───
        ImageView heroImage = findViewById(R.id.detail_hero_image);
        Glide.with(this)
                .load(game.getBackgroundImage())
                .transition(DrawableTransitionOptions.withCrossFade())
                .placeholder(R.drawable.game_logo)
                .centerCrop()
                .into(heroImage);

        // ─── Rating on hero ───
        TextView heroRating = findViewById(R.id.detail_hero_rating);
        if (game.getRating() > 0) {
            heroRating.setText(String.valueOf(game.getRating()));
        } else {
            heroRating.setText("N/A");
        }

        // ─── Back button ───
        AppCompatImageButton backBtn = findViewById(R.id.detail_back_btn);
        backBtn.setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, R.anim.slide_down_out);
        });

        // ─── Platform Chips ───
        LinearLayout chipContainer = findViewById(R.id.detail_platform_chips);
        String platforms = game.getPlatforms();
        if (platforms != null && !platforms.isEmpty()) {
            String[] platformArray = platforms.split(",");
            for (String platform : platformArray) {
                addPlatformChip(chipContainer, platform.trim());
            }
        } else {
            addPlatformChip(chipContainer, "PC");
            addPlatformChip(chipContainer, "Console");
        }

        // ─── Title ───
        TextView title = findViewById(R.id.detail_title);
        title.setText(game.getName());

        // ─── Genre + Release ───
        TextView genreRelease = findViewById(R.id.detail_genre_release);
        String genreText = game.getGenres() != null ? game.getGenres() : "—";
        String releaseText = game.getReleasedDate() != null && !game.getReleasedDate().isEmpty()
                ? game.getReleasedDate() : "TBA";
        genreRelease.setText(genreText + "  •  Released: " + releaseText);

        // ─── Add to Library Button ───
        MaterialButton addBtn = findViewById(R.id.detail_add_library_btn);
        addBtn.setOnClickListener(v -> handleAddToLibrary());

        // ─── Price & Buy Button ───
        TextView discountBadge = findViewById(R.id.detail_discount_badge);
        TextView originalPrice = findViewById(R.id.detail_original_price);
        TextView discountedPrice = findViewById(R.id.detail_discounted_price);
        MaterialButton buyBtn = findViewById(R.id.detail_buy_btn);

        discountBadge.setText(game.getDiscountPercent() + "% OFF");
        originalPrice.setText(String.format("Rp %.0f", game.getOriginalPrice()));
        originalPrice.setPaintFlags(originalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        discountedPrice.setText(String.format("Rp %.0f", game.getDiscountedPrice()));

        buyBtn.setOnClickListener(v -> handleBuyGame());

        checkIfGameIsBought(buyBtn);

        // ─── Recommended ───
        TextView recommended = findViewById(R.id.detail_recommended);
        double rating = game.getRating();
        if (rating >= 4.5) recommended.setText("Exceptional");
        else if (rating >= 4.0) recommended.setText("Recommended");
        else if (rating >= 3.0) recommended.setText("Meh");
        else if (rating > 0) recommended.setText("Skip");
        else recommended.setText("Not Rated");

        // ─── Global Ranking ───
        TextView ranking = findViewById(R.id.detail_ranking);
        int metacritic = game.getMetacritic();
        if (metacritic > 0) {
            ranking.setText("Metacritic: " + metacritic);
        } else {
            ranking.setText("Ranking: Top Rated");
        }

        // ─── Description ───
        TextView description = findViewById(R.id.detail_description);
        String desc = game.getDescription();
        if (desc != null && !desc.isEmpty()) {
            description.setText(desc);
        } else {
            description.setText("Discover this amazing game! Ratings and reviews from players worldwide mark it as one of the standout titles of its genre. Full description will be available soon.");
        }

        // ─── Info Grid ───
        TextView infoPlatforms = findViewById(R.id.detail_info_platforms);
        infoPlatforms.setText(platforms != null && !platforms.isEmpty() ? platforms : "PC, Console");

        TextView infoGenre = findViewById(R.id.detail_info_genre);
        infoGenre.setText(genreText);

        TextView infoRelease = findViewById(R.id.detail_info_release);
        infoRelease.setText(releaseText);

        TextView infoDeveloper = findViewById(R.id.detail_info_developer);
        String dev = game.getDeveloper();
        infoDeveloper.setText(dev != null && !dev.isEmpty() ? dev : "—");

        TextView infoPublisher = findViewById(R.id.detail_info_publisher);
        String pub = game.getPublisher();
        infoPublisher.setText(pub != null && !pub.isEmpty() ? pub : "—");

        TextView infoAge = findViewById(R.id.detail_info_age);
        String age = game.getAgeRating();
        infoAge.setText(age != null && !age.isEmpty() ? age : "Everyone");

        setupGameReviews();
    }

    private void setupGameReviews() {
        TextView ratingBig = findViewById(R.id.detail_review_rating_big);
        TextView ratingCount = findViewById(R.id.detail_review_rating_count);
        TextView viewAllBtn = findViewById(R.id.detail_review_view_all_btn);
        LinearLayout reviewsContainer = findViewById(R.id.detail_reviews_list_container);

        double rating = game.getRating();
        ratingBig.setText(rating > 0 ? String.format("%.1f", rating) : "N/A");

        // Set up post button listener
        MaterialButton postBtn = findViewById(R.id.detail_review_post_btn);
        EditText reviewInput = findViewById(R.id.detail_review_input);
        RatingBar ratingInput = findViewById(R.id.detail_review_rating_bar);
        if (postBtn != null && reviewInput != null && ratingInput != null) {
            postBtn.setOnClickListener(v -> postReview(reviewInput.getText().toString().trim(), ratingInput.getRating()));
        }

        // Reviews always visible for everyone — only the input is locked for non-owners
        reviewsContainer.setVisibility(View.VISIBLE);
        viewAllBtn.setText("Hide");

        viewAllBtn.setOnClickListener(v -> {
            if (reviewsContainer.getVisibility() == View.GONE) {
                reviewsContainer.setVisibility(View.VISIBLE);
                viewAllBtn.setText("Hide");
            } else {
                reviewsContainer.setVisibility(View.GONE);
                viewAllBtn.setText("View All");
            }
        });

        // Listen for live global reviews
        DatabaseReference reviewsRef = FirebaseDatabase.getInstance()
                .getReference("Reviews")
                .child(String.valueOf(game.getId()));

        reviewsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                reviewsContainer.removeAllViews();
                
                int count = (int) snapshot.getChildrenCount();
                double totalRating = 0;
                
                // Collect and reverse reviews to show newest first
                java.util.List<DataSnapshot> reviewSnaps = new java.util.ArrayList<>();
                for (DataSnapshot reviewSnap : snapshot.getChildren()) {
                    reviewSnaps.add(reviewSnap);
                    Double rVal = reviewSnap.child("rating").getValue(Double.class);
                    totalRating += (rVal != null ? rVal : 5.0);
                }
                java.util.Collections.reverse(reviewSnaps);

                // Update Average Rating UI
                if (count > 0) {
                    double average = totalRating / count;
                    ratingBig.setText(String.format("%.1f", average));
                    ratingCount.setText("Based on " + count + " player reviews");
                    
                    // Update Summary stars
                    LinearLayout summaryStars = findViewById(R.id.detail_summary_stars_container);
                    if (summaryStars != null) {
                        for (int i = 0; i < 5; i++) {
                            ImageView star = (ImageView) summaryStars.getChildAt(i);
                            if (i < (int) Math.round(average)) {
                                star.setColorFilter(Color.parseColor("#7C4DFF"));
                            } else {
                                star.setColorFilter(Color.parseColor("#333333"));
                            }
                        }
                    }
                } else {
                    ratingBig.setText(String.format("%.1f", game.getRating()));
                    ratingCount.setText("No player reviews yet");
                }

                LayoutInflater inflater = LayoutInflater.from(GameDetailActivity.this);
                for (DataSnapshot reviewSnap : reviewSnaps) {
                    View reviewView = inflater.inflate(R.layout.item_game_review, reviewsContainer, false);
                    
                    TextView usernameTxt = reviewView.findViewById(R.id.review_username);
                    TextView metaTxt = reviewView.findViewById(R.id.review_meta_info);
                    TextView textTxt = reviewView.findViewById(R.id.review_text);
                    TextView dateTxt = reviewView.findViewById(R.id.review_date);
                    com.google.android.material.card.MaterialCardView devCard = reviewView.findViewById(R.id.review_dev_response_card);
                    
                    devCard.setVisibility(View.GONE);

                    String username = reviewSnap.child("username").getValue(String.class);
                    String text = reviewSnap.child("text").getValue(String.class);
                    Long ts = reviewSnap.child("timestamp").getValue(Long.class);
                    Double val = reviewSnap.child("rating").getValue(Double.class);
                    int userRating = val != null ? val.intValue() : 5;

                    usernameTxt.setText(username != null ? username : "Unknown Gamer");
                    metaTxt.setText("Platform: Verified Owner");
                    textTxt.setText(text != null ? text : "");
                    
                    LinearLayout starsContainer = reviewView.findViewById(R.id.review_stars_container);
                    if (starsContainer != null) {
                        for (int i = 0; i < 5; i++) {
                            ImageView star = (ImageView) starsContainer.getChildAt(i);
                            if (i < userRating) {
                                star.setColorFilter(Color.parseColor("#7C4DFF"));
                            } else {
                                star.setColorFilter(Color.parseColor("#333333"));
                            }
                        }
                    }
                    
                    if (ts != null) {
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault());
                        dateTxt.setText(sdf.format(new java.util.Date(ts)));
                    } else {
                        dateTxt.setText("");
                    }

                    reviewsContainer.addView(reviewView);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(GameDetailActivity.this, "Reviews Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String generateNickname(String uid) {
        String[] adjectives = {
            "Neon", "Shadow", "Cyber", "Blaze", "Steel", "Dark", "Hyper", "Silent",
            "Rogue", "Pixel", "Turbo", "Lost", "Frozen", "Wild", "Crimson", "Iron"
        };
        String[] nouns = {
            "Wolf", "Fox", "Blade", "Phoenix", "Hawk", "Ghost", "Titan", "Viper",
            "Storm", "Knight", "Ranger", "Sniper", "Dragon", "Panda", "Bear", "Eagle"
        };
        int adjIdx = Math.abs(uid.charAt(0)) % adjectives.length;
        int nounIdx = Math.abs(uid.charAt(uid.length() - 1)) % nouns.length;
        int numSuffix = Math.abs(uid.hashCode()) % 100;
        return adjectives[adjIdx] + nouns[nounIdx] + numSuffix;
    }

    private void postReview(String text, float rating) {
        if (text.isEmpty()) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        String uid = user.getUid();
        String nickname = generateNickname(uid);

        DatabaseReference reviewsRef = FirebaseDatabase.getInstance()
                .getReference("Reviews")
                .child(String.valueOf(game.getId()))
                .push();

        java.util.Map<String, Object> reviewMap = new java.util.HashMap<>();
        reviewMap.put("uid", uid);
        reviewMap.put("username", nickname);
        reviewMap.put("text", text);
        reviewMap.put("rating", (double) rating);
        reviewMap.put("timestamp", System.currentTimeMillis());

        reviewsRef.setValue(reviewMap).addOnSuccessListener(aVoid -> {
            EditText input = findViewById(R.id.detail_review_input);
            if (input != null) {
                input.setText("");
                RatingBar rBar = findViewById(R.id.detail_review_rating_bar);
                if (rBar != null) rBar.setRating(5.0f);
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
            }
            Toast.makeText(this, "Review Posted Successfully", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to post: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private void addPlatformChip(LinearLayout container, String label) {
        Chip chip = new Chip(this);
        chip.setText(label.toUpperCase());
        chip.setTextColor(Color.WHITE);
        chip.setTextSize(9);
        chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#1E1A2E")));
        chip.setChipStrokeColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#7C4DFF")));
        chip.setChipStrokeWidth(1.5f);
        chip.setClickable(false);
        chip.setCheckable(false);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMarginEnd(8);
        chip.setLayoutParams(params);
        container.addView(chip);
    }

    private void handleAddToLibrary() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in to save games.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference savedRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("savedGames")
                .child(String.valueOf(game.getId()));

        savedRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Toast.makeText(GameDetailActivity.this,
                            "\"" + game.getName() + "\" is already in your library!",
                            Toast.LENGTH_SHORT).show();
                } else {
                    new MaterialAlertDialogBuilder(GameDetailActivity.this)
                            .setTitle("Add to Library")
                            .setMessage("Save \"" + game.getName() + "\" to your library?")
                            .setPositiveButton("Add", (dialog, which) -> saveGame(savedRef))
                            .setNegativeButton("Cancel", null)
                            .show();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(GameDetailActivity.this, "Error. Try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveGame(DatabaseReference ref) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", game.getName());
        data.put("backgroundImage", game.getBackgroundImage());
        data.put("rating", game.getRating());
        data.put("genres", game.getGenres());
        data.put("releasedDate", game.getReleasedDate());
        data.put("savedAt", System.currentTimeMillis());

        ref.setValue(data)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "\"" + game.getName() + "\" added to library! 🎮", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to save. Try again.", Toast.LENGTH_SHORT).show());
    }

    private void handleBuyGame() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in to purchase.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid());

        userRef.child("walletBalance").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                int currentBalance = 0;
                if (snapshot.exists() && snapshot.getValue() != null) {
                    currentBalance = snapshot.getValue(Integer.class);
                }

                int gamePrice = (int) game.getDiscountedPrice();

                if (currentBalance < gamePrice) {
                    new MaterialAlertDialogBuilder(GameDetailActivity.this)
                            .setTitle("Insufficient Balance")
                            .setMessage("Your balance is " + currentBalance + " RP. \nThis game costs " + gamePrice + " RP.\n\nWould you like to recharge now?")
                            .setPositiveButton("Go to Wallet", (dialog, which) -> {
                                Intent intent = new Intent(GameDetailActivity.this, WalletActivity.class);
                                startActivity(intent);
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                } else {
                    int finalBalance = currentBalance;
                    new MaterialAlertDialogBuilder(GameDetailActivity.this)
                            .setTitle("Confirm Purchase")
                            .setMessage("Buy \"" + game.getName() + "\" for " + gamePrice + " RP?\n\nRemaining Balance: " + (finalBalance - gamePrice) + " RP")
                            .setPositiveButton("Buy", (dialog, which) -> executePurchase(userRef, finalBalance - gamePrice))
                            .setNegativeButton("Cancel", null)
                            .show();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(GameDetailActivity.this, "Error accessing wallet. Please try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void executePurchase(DatabaseReference userRef, int newBalance) {
        userRef.child("walletBalance").setValue(newBalance);

        DatabaseReference boughtRef = userRef.child("boughtGames").child(String.valueOf(game.getId()));
        Map<String, Object> data = new HashMap<>();
        data.put("name", game.getName());
        data.put("backgroundImage", game.getBackgroundImage());
        data.put("rating", game.getRating());
        data.put("genres", game.getGenres());
        data.put("releasedDate", game.getReleasedDate());
        data.put("boughtAt", System.currentTimeMillis());

        boughtRef.setValue(data)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Game bought successfully! 🎉", Toast.LENGTH_LONG).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Purchase logged failed. Contact support.", Toast.LENGTH_SHORT).show());
    }

    private void checkIfGameIsBought(MaterialButton buyBtn) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        DatabaseReference boughtRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid())
                .child("boughtGames")
                .child(String.valueOf(game.getId()));

        boughtRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Game is bought, hide price and change button
                    View priceContainer = findViewById(R.id.detail_price_container);
                    if (priceContainer != null) {
                        priceContainer.setVisibility(View.GONE);
                    }
                    
                    buyBtn.setText("OWNED ✓");
                    buyBtn.setEnabled(false);
                    buyBtn.setTextColor(0xFF4CAF50);
                    buyBtn.setStrokeColorResource(android.R.color.transparent);
                    buyBtn.setBackgroundColor(0x334CAF50);

                    // Unlock review input
                    View lockedState = findViewById(R.id.detail_review_locked_state);
                    View activeInput = findViewById(R.id.detail_review_input_layout);
                    if (lockedState != null && activeInput != null) {
                        lockedState.setVisibility(View.GONE);
                        activeInput.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void enterAnimation() {
        // Slide up from bottom
        getWindow().getDecorView().animate()
                .translationY(0)
                .setDuration(0)
                .start();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, R.anim.slide_down_out);
    }
}
