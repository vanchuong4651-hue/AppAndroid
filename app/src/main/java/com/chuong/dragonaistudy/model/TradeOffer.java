package com.chuong.dragonaistudy.model;

import com.google.firebase.firestore.IgnoreExtraProperties;

@IgnoreExtraProperties
public class TradeOffer {
    public enum Status {
        PENDING, ACCEPTED, REJECTED, EXPIRED, CANCELLED
    }

    private String tradeId;
    private String senderId;
    private String receiverId;
    private String senderOfferedCardInstanceId;
    private String receiverRequestedCardInstanceId;
    private int tokenPrice;
    private String status;
    private long createdAt;

    public TradeOffer() {}

    public TradeOffer(String tradeId, String senderId, String receiverId) {
        this.tradeId = tradeId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.status = Status.PENDING.name();
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public String getTradeId() { return tradeId; }
    public void setTradeId(String tradeId) { this.tradeId = tradeId; }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }

    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }

    public String getSenderOfferedCardInstanceId() { return senderOfferedCardInstanceId; }
    public void setSenderOfferedCardInstanceId(String senderOfferedCardInstanceId) { this.senderOfferedCardInstanceId = senderOfferedCardInstanceId; }

    public String getReceiverRequestedCardInstanceId() { return receiverRequestedCardInstanceId; }
    public void setReceiverRequestedCardInstanceId(String receiverRequestedCardInstanceId) { this.receiverRequestedCardInstanceId = receiverRequestedCardInstanceId; }

    public int getTokenPrice() { return tokenPrice; }
    public void setTokenPrice(int tokenPrice) { this.tokenPrice = tokenPrice; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
