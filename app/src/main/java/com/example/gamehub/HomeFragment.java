package com.example.gamehub;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class HomeFragment extends Fragment {

    private RecyclerView picksRecycler;
    private HomePickAdapter pickAdapter;
    private List<GameModel> pickList = new ArrayList<>();
    private ProgressBar picksProgress;

    private ViewPager2 heroPager;
    private HeroPageAdapter heroPageAdapter;
    private List<GameModel> heroGames = new ArrayList<>();

    // Auto-swipe
    private Handler autoSwipeHandler = new Handler(Looper.getMainLooper());
    private static final long AUTO_SWIPE_DELAY = 3000; // 3 seconds
    private Runnable autoSwipeRunnable;

    private Chip chipRecommended, chipTrending, chipRpg, chipAction, chipShooter;
    private Chip activeChip;

    private EditText searchInput;

    private Set<Long> ownedGameIds = new HashSet<>();
    private DatabaseReference boughtGamesRef;
    private ValueEventListener boughtGamesListener;

    private LinearLayout myLibrarySection;
    private LinearLayout myLibraryContainer;
    private TextView myLibraryCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Hero Carousel
        heroPager = view.findViewById(R.id.home_hero_pager);
        heroPageAdapter = new HeroPageAdapter(getContext(), heroGames);
        heroPager.setAdapter(heroPageAdapter);

        // Top Picks
        picksRecycler = view.findViewById(R.id.home_picks_recycler);
        picksProgress = view.findViewById(R.id.home_picks_progress);
        picksRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        pickAdapter = new HomePickAdapter(getContext(), pickList);
        picksRecycler.setAdapter(pickAdapter);

        // Chips
        chipRecommended = view.findViewById(R.id.chip_recommended);
        chipTrending = view.findViewById(R.id.chip_trending);
        chipRpg = view.findViewById(R.id.chip_rpg);
        chipAction = view.findViewById(R.id.chip_action);
        chipShooter = view.findViewById(R.id.chip_shooter);
        activeChip = chipRecommended;

        // Search
        searchInput = view.findViewById(R.id.home_search_input);

        // Search bar card for focus styling
        com.google.android.material.card.MaterialCardView searchBar = view.findViewById(R.id.home_search_bar);

        searchInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                // Focused: white background, dark text
                searchBar.setCardBackgroundColor(0xFFFFFFFF);
                searchBar.setStrokeColor(0xFFFFFFFF);
                searchInput.setTextColor(0xFF121212);
                searchInput.setHintTextColor(0xFF94A3B8);
            } else {
                // Unfocused: dark background, light text
                searchBar.setCardBackgroundColor(0xFF1A1A1A);
                searchBar.setStrokeColor(0xFF2D2D2D);
                searchInput.setTextColor(0xFFFFFFFF);
                searchInput.setHintTextColor(0xFF64748B);
            }
        });

        // Clear focus when tapping outside the search bar
        view.findViewById(R.id.home_root_layout).setOnClickListener(v -> {
            searchInput.clearFocus();
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        });

        setupChipListeners();
        setupSearch();
        setupAutoSwipe();

        myLibrarySection = view.findViewById(R.id.home_my_library_section);
        myLibraryContainer = view.findViewById(R.id.home_my_library_container);
        myLibraryCount = view.findViewById(R.id.home_library_count);

        listenForBoughtGames();
    }

    private void listenForBoughtGames() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            loadHeroCarousel();
            loadTopPicks();
            return;
        }

        boughtGamesRef = FirebaseDatabase.getInstance()
                .getReference("Users")
                .child(user.getUid())
                .child("boughtGames");

        boughtGamesListener = boughtGamesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ownedGameIds.clear();
                myLibraryContainer.removeAllViews();

                if (snapshot.exists()) {
                    for (DataSnapshot game : snapshot.getChildren()) {
                        try {
                            ownedGameIds.add(Long.parseLong(game.getKey()));
                        } catch (NumberFormatException ignored) {}
                    }

                    // Populate My Library strip
                    int count = (int) snapshot.getChildrenCount();
                    myLibraryCount.setText(count + " game" + (count != 1 ? "s" : ""));
                    myLibrarySection.setVisibility(View.VISIBLE);

                    LayoutInflater inf = LayoutInflater.from(getContext());
                    for (DataSnapshot gameSnap : snapshot.getChildren()) {
                        String name = gameSnap.child("name").getValue(String.class);
                        String image = gameSnap.child("backgroundImage").getValue(String.class);
                        String genres = gameSnap.child("genres").getValue(String.class);
                        Double rating = gameSnap.child("rating").getValue(Double.class);
                        String released = gameSnap.child("releasedDate").getValue(String.class);
                        int gameId;
                        try { gameId = Integer.parseInt(gameSnap.getKey()); } catch (Exception e) { continue; }

                        View card = inf.inflate(R.layout.item_library_card, myLibraryContainer, false);
                        ImageView img = card.findViewById(R.id.lib_card_img);
                        TextView title = card.findViewById(R.id.lib_card_title);
                        title.setText(name != null ? name : "Unknown");
                        if (image != null && !image.isEmpty()) {
                            com.bumptech.glide.Glide.with(HomeFragment.this)
                                    .load(image).centerCrop()
                                    .placeholder(R.drawable.game_logo)
                                    .into(img);
                        }

                        final int fId = gameId;
                        final String fName = name;
                        final String fImg = image;
                        final double fRating = rating != null ? rating : 0.0;
                        final String fGenres = genres != null ? genres : "Various";
                        final String fReleased = released;

                        card.setOnClickListener(v -> {
                            GameModel g = new GameModel(fId, fName, fImg, fRating, fGenres, fReleased);
                            Intent intent = new Intent(getContext(), GameDetailActivity.class);
                            intent.putExtra(GameDetailActivity.EXTRA_GAME, g);
                            startActivity(intent);
                        });

                        myLibraryContainer.addView(card);
                    }
                } else {
                    myLibrarySection.setVisibility(View.GONE);
                }
                // Reload lists when inventory changes
                loadHeroCarousel();
                if (activeChip == chipRecommended) loadTopPicks();
                else if (activeChip == chipTrending) loadTrending();
                else if (activeChip == chipRpg) loadByGenre("role-playing-games-rpg");
                else if (activeChip == chipAction) loadByGenre("action");
                else if (activeChip == chipShooter) loadByGenre("shooter");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void setupAutoSwipe() {
        autoSwipeRunnable = new Runnable() {
            @Override
            public void run() {
                if (heroPager == null || heroGames.isEmpty()) return;

                int currentItem = heroPager.getCurrentItem();
                int nextItem = (currentItem + 1) % heroGames.size(); // Loop back to 0
                heroPager.setCurrentItem(nextItem, true); // true = smooth scroll

                autoSwipeHandler.postDelayed(this, AUTO_SWIPE_DELAY);
            }
        };

        // Pause auto-swipe when user manually swipes, resume after they stop
        heroPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrollStateChanged(int state) {
                if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                    // User is touching — pause auto-swipe
                    autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
                } else if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    // User released — resume auto-swipe after delay
                    autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
                    autoSwipeHandler.postDelayed(autoSwipeRunnable, AUTO_SWIPE_DELAY);
                }
            }
        });
    }

    private void startAutoSwipe() {
        autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
        autoSwipeHandler.postDelayed(autoSwipeRunnable, AUTO_SWIPE_DELAY);
    }

    private void setupChipListeners() {
        View.OnClickListener chipClick = v -> {
            Chip clicked = (Chip) v;
            if (clicked == activeChip) return;

            activeChip.setChipBackgroundColorResource(R.color.chip_inactive);
            activeChip.setTextColor(getResources().getColor(R.color.chip_text_inactive));
            activeChip.setChipStrokeWidthResource(R.dimen.chip_stroke_width);

            clicked.setChipBackgroundColorResource(R.color.purple_primary);
            clicked.setTextColor(0xFFFFFFFF);
            clicked.setChipStrokeWidth(0);
            activeChip = clicked;

            if (clicked == chipRecommended) {
                loadTopPicks();
            } else if (clicked == chipTrending) {
                loadTrending();
            } else if (clicked == chipRpg) {
                loadByGenre("role-playing-games-rpg");
            } else if (clicked == chipAction) {
                loadByGenre("action");
            } else if (clicked == chipShooter) {
                loadByGenre("shooter");
            }
        };

        chipRecommended.setOnClickListener(chipClick);
        chipTrending.setOnClickListener(chipClick);
        chipRpg.setOnClickListener(chipClick);
        chipAction.setOnClickListener(chipClick);
        chipShooter.setOnClickListener(chipClick);
    }

    private void setupSearch() {
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = searchInput.getText().toString().trim();
                if (!query.isEmpty()) {
                    searchGames(query);
                }
                return true;
            }
            return false;
        });
    }

    private void loadHeroCarousel() {
        RawgManager.getInstance(getContext()).fetchTrendingGames(new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(List<GameModel> games) {
                if (!isAdded()) return;

                games.removeIf(game -> ownedGameIds.contains((long) game.getId()));

                if (games.isEmpty()) return;

                heroGames.clear();
                heroGames.addAll(games.subList(0, Math.min(5, games.size())));
                heroPageAdapter.notifyDataSetChanged();

                // Start auto-swipe after data loads
                startAutoSwipe();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadTopPicks() {
        picksProgress.setVisibility(View.VISIBLE);
        RawgManager.getInstance(getContext()).fetchTopRated(new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(List<GameModel> games) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
                games.removeIf(game -> ownedGameIds.contains((long) game.getId()));
                pickList.clear();
                pickList.addAll(games);
                pickAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadTrending() {
        picksProgress.setVisibility(View.VISIBLE);
        RawgManager.getInstance(getContext()).fetchTrendingGames(new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(List<GameModel> games) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
                games.removeIf(game -> ownedGameIds.contains((long) game.getId()));
                pickList.clear();
                pickList.addAll(games);
                pickAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
            }
        });
    }

    private void loadByGenre(String genreSlug) {
        picksProgress.setVisibility(View.VISIBLE);
        RawgManager.getInstance(getContext()).fetchByGenre(genreSlug, new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(List<GameModel> games) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
                games.removeIf(game -> ownedGameIds.contains((long) game.getId()));
                pickList.clear();
                pickList.addAll(games);
                pickAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
            }
        });
    }

    private void searchGames(String query) {
        picksProgress.setVisibility(View.VISIBLE);
        RawgManager.getInstance(getContext()).searchGames(query, new RawgManager.RawgCallback() {
            @Override
            public void onSuccess(List<GameModel> games) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
                games.removeIf(game -> ownedGameIds.contains((long) game.getId()));
                pickList.clear();
                pickList.addAll(games);
                pickAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                picksProgress.setVisibility(View.GONE);
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Resume auto-swipe when user comes back to this tab
        if (!heroGames.isEmpty()) {
            startAutoSwipe();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // Stop auto-swipe when user leaves this tab
        autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        autoSwipeHandler.removeCallbacks(autoSwipeRunnable);
    }
}