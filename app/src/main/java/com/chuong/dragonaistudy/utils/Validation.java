package com.chuong.dragonaistudy.utils;

public class Validation {
    public static boolean isValidEmail(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isValidQuestion(String question) {
        return question != null && question.trim().length() >= 3;
    }
}
