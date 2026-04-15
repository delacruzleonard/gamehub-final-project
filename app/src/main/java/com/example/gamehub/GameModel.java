package com.example.gamehub;

import java.io.Serializable;
import java.util.List;

public class GameModel implements Serializable {
    private int id;
    private String name;
    private String backgroundImage;
    private double rating;
    private String genres;
    private String releasedDate;

    // Detail screen fields
    private String description;
    private String platforms;
    private String developer;
    private String publisher;
    private String ageRating;
    private int metacritic;
    private int ratingsCount;

    // Pricing fields
    private double originalPrice;
    private int discountPercent;
    private double discountedPrice;

    // Basic constructor (existing code still works)
    public GameModel(int id, String name, String backgroundImage, double rating, String genres, String releasedDate) {
        this.id = id;
        this.name = name;
        this.backgroundImage = backgroundImage;
        this.rating = rating;
        this.genres = genres;
        this.releasedDate = releasedDate;
        this.description = "";
        this.platforms = "";
        this.developer = "";
        this.publisher = "";
        this.ageRating = "";
        this.metacritic = 0;
        this.ratingsCount = 0;
        generatePrice(id);
    }

    /**
     * Assigns a consistent price to this game based on its ID.
     * Uses the ID as a seed so the same game always shows the same price.
     */
    public void generatePrice(int seed) {
        java.util.Random rng = new java.util.Random(seed);
        // Base prices: 200, 300, 400, 500, 600, 700, 800, 900, 1000, 1200
        int[] basePrices = {200, 300, 400, 500, 600, 700, 800, 900, 1000, 1200};
        this.originalPrice = basePrices[rng.nextInt(basePrices.length)];

        // Discount: 10, 15, 20, 25, 30
        int[] discounts = {10, 15, 20, 25, 30};
        this.discountPercent = discounts[rng.nextInt(discounts.length)];
        this.discountedPrice = this.originalPrice * (1.0 - this.discountPercent / 100.0);
    }

    // Existing getters
    public int getId() { return id; }
    public String getName() { return name; }
    public String getBackgroundImage() { return backgroundImage; }
    public double getRating() { return rating; }
    public String getGenres() { return genres; }
    public String getReleasedDate() { return releasedDate; }

    // New getters
    public String getDescription() { return description; }
    public String getPlatforms() { return platforms; }
    public String getDeveloper() { return developer; }
    public String getPublisher() { return publisher; }
    public String getAgeRating() { return ageRating; }
    public int getMetacritic() { return metacritic; }
    public int getRatingsCount() { return ratingsCount; }

    // Price getters
    public double getOriginalPrice() { return originalPrice; }
    public int getDiscountPercent() { return discountPercent; }
    public double getDiscountedPrice() { return discountedPrice; }


    // New setters
    public void setDescription(String description) { this.description = description; }
    public void setPlatforms(String platforms) { this.platforms = platforms; }
    public void setDeveloper(String developer) { this.developer = developer; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public void setAgeRating(String ageRating) { this.ageRating = ageRating; }
    public void setMetacritic(int metacritic) { this.metacritic = metacritic; }
    public void setRatingsCount(int ratingsCount) { this.ratingsCount = ratingsCount; }

    @Override
    public String toString() {
        return "GameModel{id=" + id + ", name='" + name + "', rating=" + rating + '}';
    }
}
