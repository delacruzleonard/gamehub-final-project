package com.example.gamehub;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Paint;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder> {

    private Context context;
    private List<GameModel> gameList;

    public GameAdapter(Context context, List<GameModel> gameList) {
        this.context = context;
        this.gameList = gameList;
    }

    @NonNull
    @Override
    public GameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.game_card_item, parent, false);
        return new GameViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GameViewHolder holder, int position) {
        GameModel game = gameList.get(position);

        holder.titleText.setText(game.getName());
        holder.ratingText.setText(String.valueOf(game.getRating()));
        holder.genreText.setText(game.getGenres());

        // Load images with Glide
        Glide.with(context)
                .load(game.getBackgroundImage())
                .transition(DrawableTransitionOptions.withCrossFade())
                .placeholder(R.drawable.game_logo)
                .error(R.drawable.star_icon)
                .centerCrop()
                .into(holder.gameImage);

        // Open detail on card click
        holder.itemView.setOnClickListener(v -> openDetail(game));

        // Open detail on card click
        holder.itemView.setOnClickListener(v -> openDetail(game));

        // Bind prices
        holder.discountBadge.setText(game.getDiscountPercent() + "%");
        holder.originalPrice.setText(String.format("Rp %.0f", game.getOriginalPrice()));
        holder.originalPrice.setPaintFlags(holder.originalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        holder.discountedPrice.setText(String.format("Rp %.0f", game.getDiscountedPrice()));

        // Save button click
        holder.saveButton.setOnClickListener(v -> showSaveDialog(game));
    }

    private void openDetail(GameModel game) {
        android.content.Intent intent = new android.content.Intent(context, GameDetailActivity.class);
        intent.putExtra(GameDetailActivity.EXTRA_GAME, game);
        if (context instanceof android.app.Activity) {
            android.app.Activity activity = (android.app.Activity) context;
            activity.startActivity(intent);
            activity.overridePendingTransition(R.anim.slide_up_in, 0);
        } else {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        }
    }

    private void showSaveDialog(GameModel game) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(context, "Please log in to save games.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference savedRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("savedGames")
                .child(String.valueOf(game.getId()));

        // Check for duplicates first
        savedRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Toast.makeText(context, "\"" + game.getName() + "\" is already in your library!", Toast.LENGTH_SHORT).show();
                } else {
                    // Show confirmation dialog
                    new MaterialAlertDialogBuilder(context)
                            .setTitle("Save to Library")
                            .setMessage("Are you sure you want to save \"" + game.getName() + "\"?")
                            .setPositiveButton("Yes", (dialog, which) -> {
                                Map<String, Object> gameData = new HashMap<>();
                                gameData.put("name", game.getName());
                                gameData.put("backgroundImage", game.getBackgroundImage());
                                gameData.put("rating", game.getRating());
                                gameData.put("genres", game.getGenres());
                                gameData.put("releasedDate", game.getReleasedDate());
                                gameData.put("savedAt", System.currentTimeMillis());

                                savedRef.setValue(gameData)
                                        .addOnSuccessListener(unused ->
                                                Toast.makeText(context, "\"" + game.getName() + "\" saved to your library!", Toast.LENGTH_SHORT).show())
                                        .addOnFailureListener(e ->
                                                Toast.makeText(context, "Failed to save. Try again.", Toast.LENGTH_SHORT).show());
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(context, "Error checking library.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return gameList.size();
    }

    public static class GameViewHolder extends RecyclerView.ViewHolder {
        ImageView gameImage;
        ImageView saveButton;
        TextView titleText, ratingText, genreText;
        TextView discountBadge, originalPrice, discountedPrice;

        public GameViewHolder(@NonNull View itemView) {
            super(itemView);
            gameImage = itemView.findViewById(R.id.game_image);
            titleText = itemView.findViewById(R.id.game_title);
            ratingText = itemView.findViewById(R.id.game_rating);
            genreText = itemView.findViewById(R.id.game_genres);
            saveButton = itemView.findViewById(R.id.save_button);
            discountBadge = itemView.findViewById(R.id.card_discount_badge);
            originalPrice = itemView.findViewById(R.id.card_original_price);
            discountedPrice = itemView.findViewById(R.id.card_discounted_price);
        }
    }
}
