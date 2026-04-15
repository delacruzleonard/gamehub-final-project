package com.example.gamehub;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Paint;

import androidx.annotation.NonNull;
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

public class HeroPageAdapter extends RecyclerView.Adapter<HeroPageAdapter.HeroViewHolder> {

    private Context context;
    private List<GameModel> games;

    public HeroPageAdapter(Context context, List<GameModel> games) {
        this.context = context;
        this.games = games;
    }

    @NonNull
    @Override
    public HeroViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.home_hero_page, parent, false);
        return new HeroViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HeroViewHolder holder, int position) {
        GameModel game = games.get(position);

        holder.titleText.setText(game.getName());
        holder.descriptionText.setText("Released: " + game.getReleasedDate() + " • " + game.getGenres());

        Glide.with(context)
                .load(game.getBackgroundImage())
                .transition(DrawableTransitionOptions.withCrossFade())
                .centerCrop()
                .placeholder(R.drawable.game_logo)
                .into(holder.heroImage);

        holder.addButton.setOnClickListener(v -> saveGame(game));

        // Bind prices
        holder.discountBadge.setText(game.getDiscountPercent() + "%");
        holder.originalPrice.setText(String.format("Rp %.0f", game.getOriginalPrice()));
        holder.originalPrice.setPaintFlags(holder.originalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        holder.discountedPrice.setText(String.format("Rp %.0f", game.getDiscountedPrice()));

        // Tap anywhere on the card to open detail
        holder.itemView.setOnClickListener(v -> openDetail(game));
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

    private void saveGame(GameModel game) {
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

        savedRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Toast.makeText(context, "\"" + game.getName() + "\" is already in your library!", Toast.LENGTH_SHORT).show();
                } else {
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
        return games.size();
    }

    public static class HeroViewHolder extends RecyclerView.ViewHolder {
        ImageView heroImage;
        TextView titleText, descriptionText;
        TextView discountBadge, originalPrice, discountedPrice;
        Button addButton;

        public HeroViewHolder(@NonNull View itemView) {
            super(itemView);
            heroImage = itemView.findViewById(R.id.hero_page_image);
            titleText = itemView.findViewById(R.id.hero_page_title);
            descriptionText = itemView.findViewById(R.id.hero_page_description);
            addButton = itemView.findViewById(R.id.hero_page_add_button);
            discountBadge = itemView.findViewById(R.id.hero_discount_badge);
            originalPrice = itemView.findViewById(R.id.hero_original_price);
            discountedPrice = itemView.findViewById(R.id.hero_discounted_price);
        }
    }
}
