package com.chuong.dragonaistudy.interfaces;

public interface GeminiCallback {
    void onUpdate(String chunk);
    void onSuccess(String fullAnswer);
    void onError(String message);
}
