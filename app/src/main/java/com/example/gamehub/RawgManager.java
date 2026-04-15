package com.example.gamehub;

import android.content.Context;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class RawgManager {
    private static final String TAG = "RawgManager";
    private static final String BASE_URL = "https://api.rawg.io/api/games";
    
    private static RawgManager instance;
    private RequestQueue requestQueue;
    private Context context;
    private String apiKey;

    private RawgManager(Context context) {
        this.context = context;
        this.requestQueue = Volley.newRequestQueue(context.getApplicationContext());
        this.apiKey = context.getString(R.string.rawg_api_key);
    }

    public static synchronized RawgManager getInstance(Context context) {
        if (instance == null) {
            instance = new RawgManager(context);
        }
        return instance;
    }

    public interface RawgCallback {
        void onSuccess(List<GameModel> games);
        void onError(String message);
    }
    // Only show modern games (2020 and newer)
    private static final String DATE_FILTER = "&dates=2020-01-01,2026-12-31";

    /**
     * Fetches trending games based on rating and popularity.
     */
    public void fetchTrendingGames(final RawgCallback callback) {
        String url = BASE_URL + "?key=" + apiKey + "&ordering=-metacritic&page_size=10" + DATE_FILTER;
        fetchGames(url, callback);
    }

    /**
     * Searches for games based on a query string.
     */
    public void searchGames(String query, final RawgCallback callback) {
        String url = BASE_URL + "?key=" + apiKey + "&search=" + query + "&page_size=15";
        fetchGames(url, callback);
    }

    /**
     * Fetches top-rated games for the Home page.
     */
    public void fetchTopRated(final RawgCallback callback) {
        String url = BASE_URL + "?key=" + apiKey + "&ordering=-rating&page_size=20" + DATE_FILTER;
        fetchGames(url, callback);
    }

    /**
     * Fetches games filtered by genre slug.
     */
    public void fetchByGenre(String genreSlug, final RawgCallback callback) {
        String url = BASE_URL + "?key=" + apiKey + "&genres=" + genreSlug + "&ordering=-rating&page_size=20" + DATE_FILTER;
        fetchGames(url, callback);
    }

    /**
     * Fetches newly added/popular games for the Daily Discovery.
     */
    public void fetchDailyDiscovery(final RawgCallback callback) {
        String url = BASE_URL + "?key=" + apiKey + "&ordering=-added&page_size=1" + DATE_FILTER;
        fetchGames(url, callback);
    }

    /**
     * Fetches the top 3 most popular games from 2020 onwards.
     */
    public void fetchAllTimeMostPopular(final RawgCallback callback) {
        String url = BASE_URL + "?key=" + apiKey + "&ordering=-metacritic&page_size=3" + DATE_FILTER;
        fetchGames(url, callback);
    }

    private void fetchGames(String url, final RawgCallback callback) {
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        try {
                            JSONArray results = response.getJSONArray("results");
                            List<GameModel> games = new ArrayList<>();
                            
                            for (int i = 0; i < results.length(); i++) {
                                JSONObject gameObj = results.getJSONObject(i);
                                
                                int id = gameObj.getInt("id");
                                String name = gameObj.getString("name");
                                String bgImage = gameObj.optString("background_image", "");
                                double rating = gameObj.optDouble("rating", 0.0);
                                String released = gameObj.optString("released", "Unknown");

                                // Parse Genres
                                JSONArray genresArray = gameObj.optJSONArray("genres");
                                StringBuilder genresStr = new StringBuilder();
                                if (genresArray != null) {
                                    for (int j = 0; j < Math.min(genresArray.length(), 2); j++) {
                                        if (j > 0) genresStr.append(" • ");
                                        genresStr.append(genresArray.getJSONObject(j).getString("name"));
                                    }
                                }

                                games.add(new GameModel(id, name, bgImage, rating, genresStr.toString(), released));
                            }
                            callback.onSuccess(games);
                        } catch (JSONException e) {
                            Log.e(TAG, "Parsing error: " + e.getMessage());
                            callback.onError("Failed to parse game data.");
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e(TAG, "Volley error: " + error.getMessage());
                        callback.onError("Network error: Please check your connection.");
                    }
                });

        requestQueue.add(request);
    }
}
