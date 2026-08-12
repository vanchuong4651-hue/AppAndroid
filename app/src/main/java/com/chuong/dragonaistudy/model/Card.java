package com.chuong.dragonaistudy.model;

import com.google.firebase.firestore.IgnoreExtraProperties;

@IgnoreExtraProperties
public class Card {
    public enum Rarity {
        COMMON("Common", 0.60),
        UNCOMMON("Uncommon", 0.25),
        RARE("Rare", 0.10),
        EPIC("Epic", 0.04),
        LEGENDARY("Legendary", 0.009),
        MYTHIC("Mythic", 0.001);

        private final String displayName;
        private final double dropRate;

        Rarity(String displayName, double dropRate) {
            this.displayName = displayName;
            this.dropRate = dropRate;
        }

        public String getDisplayName() { return displayName; }
        public double getDropRate() { return dropRate; }
    }

    private String cardId;
    private String name;
    private String imageUrl;
    private String rarity; // String representation of Rarity enum
    private int buffPercent;
    private String description;

    public Card() {
        // Required for Firestore
    }

    public Card(String cardId, String name, String imageUrl, Rarity rarity, int buffPercent, String description) {
        this.cardId = cardId;
        this.name = name;
        this.imageUrl = imageUrl;
        this.rarity = rarity.name();
        this.buffPercent = buffPercent;
        this.description = description;
    }

    // Getters and Setters
    public String getCardId() { return cardId; }
    public void setCardId(String cardId) { this.cardId = cardId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getRarity() { return rarity; }
    public void setRarity(String rarity) { this.rarity = rarity; }

    public int getBuffPercent() { return buffPercent; }
    public void setBuffPercent(int buffPercent) { this.buffPercent = buffPercent; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Rarity getRarityEnum() {
        try {
            return Rarity.valueOf(rarity);
        } catch (Exception e) {
            return Rarity.COMMON;
        }
    }

    public int getRarityColor() {
        switch (getRarityEnum()) {
            case MYTHIC: return 0xFFEF4444;
            case LEGENDARY: return 0xFFFDE047;
            case EPIC: return 0xFFA855F7;
            case RARE: return 0xFF60A5FA;
            case UNCOMMON: return 0xFF4ADE80;
            default: return 0xFF94A3B8;
        }
    }
}
