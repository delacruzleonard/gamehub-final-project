package com.example.gamehub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class LibraryFragment extends Fragment {

    private RecyclerView recyclerView;
    private LibraryAdapter adapter;
    private List<GameModel> savedGames = new ArrayList<>();
    private LinearLayout emptyState;
    private TextView gameCount;
    private ProgressBar progressBar;
    private DatabaseReference savedGamesRef;
    private ValueEventListener savedGamesListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.library_recycler_view);
        emptyState = view.findViewById(R.id.library_empty_state);
        gameCount = view.findViewById(R.id.library_count);
        progressBar = view.findViewById(R.id.library_progress);

        // Setup 2-column grid
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        adapter = new LibraryAdapter(getContext(), savedGames);
        recyclerView.setAdapter(adapter);

        loadSavedGames();
    }

    private void loadSavedGames() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showEmptyState();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        savedGamesRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("savedGames");

        // Real-time listener — updates automatically when games are added/removed
        savedGamesListener = savedGamesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                savedGames.clear();
                for (DataSnapshot gameSnapshot : snapshot.getChildren()) {
                    try {
                        int id = Integer.parseInt(gameSnapshot.getKey());
                        String name = gameSnapshot.child("name").getValue(String.class);
                        String bgImage = gameSnapshot.child("backgroundImage").getValue(String.class);
                        Double rating = gameSnapshot.child("rating").getValue(Double.class);
                        String genres = gameSnapshot.child("genres").getValue(String.class);
                        String released = gameSnapshot.child("releasedDate").getValue(String.class);

                        if (name != null) {
                            savedGames.add(new GameModel(
                                    id,
                                    name,
                                    bgImage != null ? bgImage : "",
                                    rating != null ? rating : 0.0,
                                    genres != null ? genres : "",
                                    released != null ? released : "Unknown"
                            ));
                        }
                    } catch (Exception e) {
                        // Skip malformed entries
                    }
                }

                adapter.notifyDataSetChanged();
                gameCount.setText(savedGames.size() + (savedGames.size() == 1 ? " game" : " games"));

                if (savedGames.isEmpty()) {
                    showEmptyState();
                } else {
                    emptyState.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                showEmptyState();
            }
        });
    }

    private void showEmptyState() {
        emptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Clean up listener to prevent memory leaks
        if (savedGamesRef != null && savedGamesListener != null) {
            savedGamesRef.removeEventListener(savedGamesListener);
        }
    }
}