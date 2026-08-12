package com.chuong.dragonaistudy.model;

public class ChatMessage {
    public static final int USER = 0, AI = 1;
    private long id;
    private long createdAt;
    private String text;
    private final int sender;
    private String userId;
    private String imageBase64;
    private boolean isBookmarked; // Trạng thái ngôi sao
    private boolean streaming; // Đang nhận dữ liệu từ AI (hiển thị text trực tiếp, chưa render blocks)

    public ChatMessage(String text, int sender) {
        this.text = text;
        this.sender = sender;
        this.createdAt = System.currentTimeMillis();
    }

    public ChatMessage(String text, int sender, String userId) {
        this.text = text;
        this.sender = sender;
        this.userId = userId;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public int getSender() { return sender; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getImageBase64() { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }
    public boolean isBookmarked() { return isBookmarked; }
    public void setBookmarked(boolean bookmarked) { isBookmarked = bookmarked; }
    public boolean isStreaming() { return streaming; }
    public void setStreaming(boolean streaming) { this.streaming = streaming; }
}
