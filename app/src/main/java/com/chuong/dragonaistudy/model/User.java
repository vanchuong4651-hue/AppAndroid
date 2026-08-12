package com.chuong.dragonaistudy.model;

import java.util.List;

public class User {
    private String id;
    private String email;
    private String fullName;
    private String level; // Cấp học
    private String style; // Phong cách giải thích
    private List<String> subjects; // Môn học quan tâm
    private long dragonTokens; // Tiền tệ trong app

    public User() {} // Required for Firestore

    public User(String id, String email, String fullName) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }

    public List<String> getSubjects() { return subjects; }
    public void setSubjects(List<String> subjects) { this.subjects = subjects; }

    public long getDragonTokens() { return dragonTokens; }
    public void setDragonTokens(long dragonTokens) { this.dragonTokens = dragonTokens; }
}
