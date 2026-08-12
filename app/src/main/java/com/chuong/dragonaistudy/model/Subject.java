package com.chuong.dragonaistudy.model;

public class Subject {
    private String name;
    private int iconResId;
    private String description;

    public Subject(String name, int iconResId) {
        this.name = name;
        this.iconResId = iconResId;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getIconResId() { return iconResId; }
    public void setIconResId(int iconResId) { this.iconResId = iconResId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
