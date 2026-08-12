package com.chuong.dragonaistudy.model;

import com.google.firebase.firestore.IgnoreExtraProperties;
import java.util.ArrayList;
import java.util.List;

@IgnoreExtraProperties
public class UserInventory {
    
    public static class CardInstance {
        private String instanceId;
        private String cardId;
        private long acquiredAt;
        private boolean isLocked;

        public CardInstance() {}

        public CardInstance(String instanceId, String cardId) {
            this.instanceId = instanceId;
            this.cardId = cardId;
            this.acquiredAt = System.currentTimeMillis();
            this.isLocked = false;
        }

        public String getInstanceId() { return instanceId; }
        public void setInstanceId(String instanceId) { this.instanceId = instanceId; }

        public String getCardId() { return cardId; }
        public void setCardId(String cardId) { this.cardId = cardId; }

        public long getAcquiredAt() { return acquiredAt; }
        public void setAcquiredAt(long acquiredAt) { this.acquiredAt = acquiredAt; }

        public boolean isLocked() { return isLocked; }
        public void setLocked(boolean locked) { isLocked = locked; }
    }

    private String userId;
    private List<CardInstance> ownedCards;

    public UserInventory() {
        this.ownedCards = new ArrayList<>();
    }

    public UserInventory(String userId) {
        this.userId = userId;
        this.ownedCards = new ArrayList<>();
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public List<CardInstance> getOwnedCards() { return ownedCards; }
    public void setOwnedCards(List<CardInstance> ownedCards) { this.ownedCards = ownedCards; }
}
