package com.chuong.dragonaistudy.model;

public class Statistic {
    private String userId;
    private int totalQuestions;
    private int totalTime; // tính bằng giây
    private double averageAccuracy;
    private String topSubject;

    public Statistic() {}

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public int getTotalTime() { return totalTime; }
    public void setTotalTime(int totalTime) { this.totalTime = totalTime; }

    public double getAverageAccuracy() { return averageAccuracy; }
    public void setAverageAccuracy(double averageAccuracy) { this.averageAccuracy = averageAccuracy; }

    public String getTopSubject() { return topSubject; }
    public void setTopSubject(String topSubject) { this.topSubject = topSubject; }
}
