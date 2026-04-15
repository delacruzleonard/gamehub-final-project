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
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class LibraryAdapter extends RecyclerView.Adapter<LibraryAdapter.LibraryViewHolder> {

    private Context context;
    private List<GameModel> savedGames;

    public LibraryAdapter(Context context, List<GameModel> savedGames) {
        this.context = context;
        this.savedGames = savedGames;
    }

    @NonNull
    @Override
    public LibraryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.library_game_item, parent, false);
        return new LibraryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LibraryViewHolder holder, int position) {
        GameModel game = savedGames.get(position);

        holder.titleText.setText(game.getName());
        holder.ratingText.setText(String.valueOf(game.getRating()));
        holder.genreText.setText(game.getGenres());

        Glide.with(context)
                .load(game.getBackgroundImage())
                .transition(DrawableTransitionOptions.withCrossFade())
                .placeholder(R.drawable.game_logo)
                .error(R.drawable.star_icon)
                .centerCrop()
                .into(holder.gameImage);

        // Prices might not be calculated yet if retrieved directly from Firebase without regenerating.
        // We ensure generatePrice is called if originalPrice is 0 (which means it wasn't populated or was default)
        if (game.getOriginalPrice() == 0) {
            game.generatePrice(game.getId());
        }

        // Bind prices
        holder.discountBadge.setText(game.getDiscountPercent() + "%");
        holder.originalPrice.setText(String.format("Rp %.0f", game.getOriginalPrice()));
        holder.originalPrice.setPaintFlags(holder.originalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        holder.discountedPrice.setText(String.format("Rp %.0f", game.getDiscountedPrice()));

        // Open detail on card click
        holder.itemView.setOnClickListener(v -> openDetail(game));

        // Remove button
        holder.removeButton.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(context)
                    .setTitle("Remove from Library")
                    .setMessage("Are you sure you want to remove \"" + game.getName() + "\" from your library?")
                    .setPositiveButton("Remove", (dialog, which) -> removeGame(game))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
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

    private void removeGame(GameModel game) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("savedGames")
                .child(String.valueOf(game.getId()))
                .removeValue()
                .addOnSuccessListener(unused ->
                        Toast.makeText(context, "\"" + game.getName() + "\" removed from library.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Failed to remove. Try again.", Toast.LENGTH_SHORT).show());
    }

    @Override
    public int getItemCount() {
        return savedGames.size();
    }

    public static class LibraryViewHolder extends RecyclerView.ViewHolder {
        ImageView gameImage, removeButton;
        TextView titleText, ratingText, genreText;
        TextView discountBadge, originalPrice, discountedPrice;

        public LibraryViewHolder(@NonNull View itemView) {
            super(itemView);
            gameImage = itemView.findViewById(R.id.library_game_image);
            titleText = itemView.findViewById(R.id.library_game_title);
            ratingText = itemView.findViewById(R.id.library_game_rating);
            genreText = itemView.findViewById(R.id.library_game_genres);
            removeButton = itemView.findViewById(R.id.library_remove_button);
            discountBadge = itemView.findViewById(R.id.library_discount_badge);
            originalPrice = itemView.findViewById(R.id.library_original_price);
            discountedPrice = itemView.findViewById(R.id.library_discounted_price);
        }
    }
}
