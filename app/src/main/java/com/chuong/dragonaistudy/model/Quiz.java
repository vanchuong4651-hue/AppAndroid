package com.chuong.dragonaistudy.model;

import java.util.List;

public class Quiz {
    private long id;
    private String title;
    private List<Question> questions;
    private long createdAt;

    public Quiz(String title, List<Question> questions) {
        this.title = title;
        this.questions = questions;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public List<Question> getQuestions() { return questions; }
    public long getCreatedAt() { return createdAt; }
}
