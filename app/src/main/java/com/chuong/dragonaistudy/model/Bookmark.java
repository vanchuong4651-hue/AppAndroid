package com.chuong.dragonaistudy.model;

public class Bookmark {
    private long id;
    private String userId;
    private long messageId;
    private long createdAt;
    private ChatMessage message; // Tin nhắn được lưu

    public Bookmark() {}

    public Bookmark(String userId, long messageId) {
        this.userId = userId;
        this.messageId = messageId;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public long getMessageId() { return messageId; }
    public void setMessageId(long messageId) { this.messageId = messageId; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public ChatMessage getMessage() { return message; }
    public void setMessage(ChatMessage message) { this.message = message; }
}
