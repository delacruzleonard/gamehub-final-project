package com.example.gamehub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DiscoveryFragment extends Fragment {

    private RecyclerView trendingRecyclerView;
    private GameAdapter gameAdapter;
    private List<GameModel> trendingGamesList = new ArrayList<>();

    private ImageView heroImage;
    private TextView heroTitle, heroDescription;
    private Button heroAddButton;
    private ProgressBar progressBar;
    private GameModel heroGame;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_discovery, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize Views
        trendingRecyclerView = view.findViewById(R.id.trending_recycler_view);
        heroImage = view.findViewById(R.id.hero_game_image);
        heroTitle = view.findViewById(R.id.hero_game_title);
        heroDescription = view.findViewById(R.id.hero_game_description);
        heroAddButton = view.findViewById(R.id.discovery_hero_add_button);
        progressBar = view.findViewById(R.id.trending_progress_bar);

        // Setup RecyclerView
        trendingRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        gameAdapter = new GameAdapter(getContext(), trendingGamesList);
        trendingRecyclerView.setAdapter(gameAdapter);

        // Wire up Add to Library button
        heroAddButton.setOnClickListener(v -> saveHeroGame());

        // Load Data
        loadDiscoveryData();
    }

    private void loadDiscoveryData() {
        progressBar.setVisibility(View.VISIBLE);

        RawgManager.getInstance(getContext()).fetchTrendingGames(new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(List<GameModel> games) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                if (games != null && !games.isEmpty()) {
                    // Pick "Game of the Day" based on the current day
                    // This rotates through the list so each day shows a different game
                    int dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
                    int heroIndex = dayOfYear % games.size();

                    heroGame = games.get(heroIndex);
                    updateHeroSection(heroGame);

                    // Populate trending list
                    trendingGamesList.clear();
                    trendingGamesList.addAll(games);
                    gameAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateHeroSection(GameModel game) {
        heroTitle.setText(game.getName());
        heroDescription.setText("Released: " + game.getReleasedDate() + " • " + game.getGenres());

        Glide.with(this)
                .load(game.getBackgroundImage())
                .centerCrop()
                .placeholder(R.drawable.game_logo)
                .into(heroImage);
    }

    private void saveHeroGame() {
        if (heroGame == null) return;

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "Please log in to save games.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference savedRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("savedGames")
                .child(String.valueOf(heroGame.getId()));

        savedRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                if (snapshot.exists()) {
                    Toast.makeText(getContext(), "\"" + heroGame.getName() + "\" is already in your library!", Toast.LENGTH_SHORT).show();
                } else {
                    new MaterialAlertDialogBuilder(getContext())
                            .setTitle("Save to Library")
                            .setMessage("Are you sure you want to save \"" + heroGame.getName() + "\"?")
                            .setPositiveButton("Yes", (dialog, which) -> {
                                Map<String, Object> gameData = new HashMap<>();
                                gameData.put("name", heroGame.getName());
                                gameData.put("backgroundImage", heroGame.getBackgroundImage());
                                gameData.put("rating", heroGame.getRating());
                                gameData.put("genres", heroGame.getGenres());
                                gameData.put("releasedDate", heroGame.getReleasedDate());
                                gameData.put("savedAt", System.currentTimeMillis());

                                savedRef.setValue(gameData)
                                        .addOnSuccessListener(unused ->
                                                Toast.makeText(getContext(), "\"" + heroGame.getName() + "\" saved to your library!", Toast.LENGTH_SHORT).show())
                                        .addOnFailureListener(e ->
                                                Toast.makeText(getContext(), "Failed to save. Try again.", Toast.LENGTH_SHORT).show());
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Error checking library.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}