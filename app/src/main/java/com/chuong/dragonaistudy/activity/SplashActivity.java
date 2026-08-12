package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.utils.Constants;

public class SplashActivity extends BaseActivity { // 👈 Kế thừa từ BaseActivity để tràn viền 100%

    private static final String TAG = "SplashActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Mèo và Loading sẽ hiện ngay lập tức vì đã xóa AlphaAnimation

        // Đợi 2.5 giây rồi chuyển màn hình
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            String userId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).getString(Constants.KEY_USER_ID, null);
            Log.d(TAG, "Checking session for userId: " + userId);
            
            Intent intent;
            if (userId != null && !userId.isEmpty()) {
                Log.d(TAG, "Navigating to LobbyActivity");
                intent = new Intent(SplashActivity.this, LobbyActivity.class);
            } else {
                Log.d(TAG, "Navigating to LoginActivity");
                intent = new Intent(SplashActivity.this, LoginActivity.class);
            }
            
            startActivity(intent);
            finish();
        }, 2500);
    }
}