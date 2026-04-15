package com.example.gamehub;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ProfileFragment extends Fragment {

    private TextView usernameText, subtitleText, gamesCountText, savedCountText, walletBalanceText;
    private TextView recentGameTitle, recentGameTime, recentEmptyText;
    private TextView recentBoughtEmptyText;
    private ImageView recentGameImage;
    private MaterialCardView recentGameCard;
    private LinearLayout yourGamesContainer;

    private DatabaseReference savedGamesRef;
    private ValueEventListener savedGamesListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        usernameText = view.findViewById(R.id.profile_username);
        subtitleText = view.findViewById(R.id.profile_subtitle);
        gamesCountText = view.findViewById(R.id.profile_games_count);
        savedCountText = view.findViewById(R.id.profile_saved_count);
        walletBalanceText = view.findViewById(R.id.profile_wallet_balance);

        recentGameCard = view.findViewById(R.id.recent_game_card);
        recentGameImage = view.findViewById(R.id.recent_game_image);
        recentGameTitle = view.findViewById(R.id.recent_game_title);
        recentGameTime = view.findViewById(R.id.recent_game_time);
        recentEmptyText = view.findViewById(R.id.recent_empty_text);

        yourGamesContainer = view.findViewById(R.id.your_games_container);
        recentBoughtEmptyText = view.findViewById(R.id.recent_bought_empty_text);

        // Settings icon
        ImageView settingsIcon = view.findViewById(R.id.profile_settings_icon);
        if (settingsIcon != null) {
            settingsIcon.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), SettingsActivity.class);
                startActivity(intent);
            });
        }

        loadUserProfile();
        loadWalletBalance();
        loadSavedGamesData();
        loadBoughtGamesData();
        loadTotalGamesCount();
        loadTop3AllTime(view);

        return view;
    }

    private void loadUserProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            usernameText.setText("Guest");
            subtitleText.setText("Not logged in");
            return;
        }

        String email = user.getEmail();
        subtitleText.setText(email != null ? email : "No email");

        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid());

        userRef.child("firstName").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                String firstName = snapshot.getValue(String.class);
                if (firstName != null && !firstName.isEmpty()) {
                    usernameText.setText(firstName);
                } else {
                    if (email != null && email.contains("@")) {
                        usernameText.setText(email.substring(0, email.indexOf("@")));
                    } else {
                        usernameText.setText("Gamer");
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                if (email != null && email.contains("@")) {
                    usernameText.setText(email.substring(0, email.indexOf("@")));
                } else {
                    usernameText.setText("Gamer");
                }
            }
        });
    }

    private void loadWalletBalance() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            if (walletBalanceText != null) walletBalanceText.setText("0.00");
            return;
        }

        DatabaseReference walletRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid())
                .child("walletBalance");

        walletRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || walletBalanceText == null) return;
                
                Integer currentBalance = snapshot.getValue(Integer.class);
                if (currentBalance != null) {
                    walletBalanceText.setText(String.format("%,d.00", currentBalance));
                } else {
                    walletBalanceText.setText("0.00");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded() || walletBalanceText == null) return;
                walletBalanceText.setText("0.00");
            }
        });
    }

    private void loadSavedGamesData() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            savedCountText.setText("0");
            return;
        }

        savedGamesRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("savedGames");

        // Real-time listener: updates count + recent game instantly
        savedGamesListener = savedGamesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                long count = snapshot.getChildrenCount();
                savedCountText.setText(String.valueOf(count));

                // Find the most recently saved game (highest savedAt timestamp)
                DataSnapshot latestGame = null;
                long latestTime = 0;

                for (DataSnapshot gameSnap : snapshot.getChildren()) {
                    Long savedAt = gameSnap.child("savedAt").getValue(Long.class);
                    if (savedAt != null && savedAt > latestTime) {
                        latestTime = savedAt;
                        latestGame = gameSnap;
                    }
                }

                if (latestGame != null) {
                    // Show the recent game card
                    recentGameCard.setVisibility(View.VISIBLE);
                    recentEmptyText.setVisibility(View.GONE);

                    String name = latestGame.child("name").getValue(String.class);
                    String image = latestGame.child("backgroundImage").getValue(String.class);

                    recentGameTitle.setText(name != null ? name : "Unknown");
                    recentGameTime.setText(getTimeAgo(latestTime));

                    if (image != null && !image.isEmpty()) {
                        Glide.with(ProfileFragment.this)
                                .load(image)
                                .centerCrop()
                                .placeholder(R.drawable.game_logo)
                                .into(recentGameImage);
                    }

                    DataSnapshot finalLatestGame = latestGame;
                    recentGameCard.setOnClickListener(v -> openGameDetail(finalLatestGame));
                } else {
                    // No saved games
                    recentGameCard.setVisibility(View.GONE);
                    recentEmptyText.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                savedCountText.setText("0");
            }
        });
    }

    private String getTimeAgo(long timestamp) {
        long now = System.currentTimeMillis();
        long diff = now - timestamp;

        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (seconds < 60) return "Just now";
        if (minutes < 60) return "Added " + minutes + " min ago";
        if (hours < 24) return "Added " + hours + (hours == 1 ? " hour ago" : " hours ago");
        if (days < 7) return "Added " + days + (days == 1 ? " day ago" : " days ago");
        return "Added " + (days / 7) + " weeks ago";
    }

    private String getBoughtTimeAgo(long timestamp) {
        long now = System.currentTimeMillis();
        long diff = now - timestamp;

        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (seconds < 60) return "Just now";
        if (minutes < 60) return "Bought " + minutes + " min ago";
        if (hours < 24) return "Bought " + hours + (hours == 1 ? " hour ago" : " hours ago");
        if (days < 7) return "Bought " + days + (days == 1 ? " day ago" : " days ago");
        return "Bought " + (days / 7) + " weeks ago";
    }

    private void loadBoughtGamesData() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            yourGamesContainer.setVisibility(View.GONE);
            recentBoughtEmptyText.setVisibility(View.VISIBLE);
            return;
        }

        DatabaseReference boughtRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid())
                .child("boughtGames");

        boughtRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                yourGamesContainer.removeAllViews();

                if (snapshot.exists() && snapshot.hasChildren()) {
                    yourGamesContainer.setVisibility(View.VISIBLE);
                    recentBoughtEmptyText.setVisibility(View.GONE);

                    // Collect and sort games by boughtAt descending
                    java.util.List<DataSnapshot> gamesList = new java.util.ArrayList<>();
                    for (DataSnapshot gameSnap : snapshot.getChildren()) {
                        gamesList.add(gameSnap);
                    }
                    gamesList.sort((a, b) -> {
                        Long timeA = a.child("boughtAt").getValue(Long.class);
                        Long timeB = b.child("boughtAt").getValue(Long.class);
                        if (timeA == null) timeA = 0L;
                        if (timeB == null) timeB = 0L;
                        return Long.compare(timeB, timeA); // descending
                    });

                    LayoutInflater inflater = LayoutInflater.from(getContext());
                    for (DataSnapshot gameSnap : gamesList) {
                        View itemView = inflater.inflate(R.layout.item_your_game, yourGamesContainer, false);

                        ImageView img = itemView.findViewById(R.id.item_your_game_img);
                        TextView title = itemView.findViewById(R.id.item_your_game_title);
                        TextView time = itemView.findViewById(R.id.item_your_game_time);

                        String name = gameSnap.child("name").getValue(String.class);
                        String image = gameSnap.child("backgroundImage").getValue(String.class);
                        Long boughtAt = gameSnap.child("boughtAt").getValue(Long.class);

                        title.setText(name != null ? name : "Unknown Game");
                        time.setText(getBoughtTimeAgo(boughtAt != null ? boughtAt : 0));

                        if (image != null && !image.isEmpty()) {
                            Glide.with(ProfileFragment.this)
                                    .load(image)
                                    .centerCrop()
                                    .placeholder(R.drawable.game_logo)
                                    .into(img);
                        }

                        itemView.setOnClickListener(v -> openGameDetail(gameSnap));

                        yourGamesContainer.addView(itemView);
                    }
                } else {
                    yourGamesContainer.setVisibility(View.GONE);
                    recentBoughtEmptyText.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
            }
        });
    }

    private void openGameDetail(DataSnapshot gameSnap) {
        if (!isAdded() || gameSnap == null) return;
        try {
            int id = Integer.parseInt(gameSnap.getKey());
            String name = gameSnap.child("name").getValue(String.class);
            String image = gameSnap.child("backgroundImage").getValue(String.class);
            
            Double r = gameSnap.child("rating").getValue(Double.class);
            double rating = r != null ? r : 0.0;
            
            String releasedDate = gameSnap.child("releasedDate").getValue(String.class);
            String genres = gameSnap.child("genres").getValue(String.class);
            if (genres == null) genres = "Various";

            GameModel game = new GameModel(id, name, image, rating, genres, releasedDate);

            Intent intent = new Intent(getContext(), GameDetailActivity.class);
            intent.putExtra(GameDetailActivity.EXTRA_GAME, game);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTotalGamesCount() {
        String url = "https://api.rawg.io/api/games?key=" +
                getContext().getString(R.string.rawg_api_key) + "&page_size=1";

        com.android.volley.toolbox.JsonObjectRequest request =
                new com.android.volley.toolbox.JsonObjectRequest(
                        com.android.volley.Request.Method.GET, url, null,
                        response -> {
                            if (!isAdded()) return;
                            try {
                                int totalCount = response.getInt("count");
                                if (totalCount > 1000) {
                                    gamesCountText.setText(String.format("%,dK", totalCount / 1000));
                                } else {
                                    gamesCountText.setText(String.valueOf(totalCount));
                                }
                            } catch (org.json.JSONException e) {
                                gamesCountText.setText("N/A");
                            }
                        },
                        error -> {
                            if (!isAdded()) return;
                            gamesCountText.setText("N/A");
                        });

        com.android.volley.toolbox.Volley.newRequestQueue(getContext()).add(request);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (savedGamesRef != null && savedGamesListener != null) {
            savedGamesRef.removeEventListener(savedGamesListener);
        }
    }

    private void loadTop3AllTime(View view) {
        ImageView img1 = view.findViewById(R.id.top1_image);
        ImageView img2 = view.findViewById(R.id.top2_image);
        ImageView img3 = view.findViewById(R.id.top3_image);
        android.widget.TextView name1 = view.findViewById(R.id.top1_name);
        android.widget.TextView name2 = view.findViewById(R.id.top2_name);
        android.widget.TextView name3 = view.findViewById(R.id.top3_name);

        RawgManager.getInstance(getContext()).fetchAllTimeMostPopular(new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(java.util.List<GameModel> games) {
                if (!isAdded() || games.isEmpty()) return;
                ImageView[] images = {img1, img2, img3};
                android.widget.TextView[] names = {name1, name2, name3};
                for (int i = 0; i < Math.min(3, games.size()); i++) {
                    GameModel game = games.get(i);
                    names[i].setText(game.getName());
                    Glide.with(ProfileFragment.this)
                            .load(game.getBackgroundImage())
                            .centerCrop()
                            .placeholder(R.drawable.game_logo)
                            .into(images[i]);
                }
            }

            @Override
            public void onError(String message) { /* silent fail */ }
        });
    }
}