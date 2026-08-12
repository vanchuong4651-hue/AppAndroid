package com.chuong.dragonaistudy.activity;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            hideSystemUI();
        } catch (Exception e) {
            android.util.Log.e("BaseActivity", "Error hiding system UI", e);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            try {
                hideSystemUI();
            } catch (Exception e) {
                android.util.Log.e("BaseActivity", "Error hiding system UI", e);
            }
        }
    }

    private void hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());

        if (controller != null) {
            // Ẩn cả thanh pin/giờ và thanh điều hướng dưới
            controller.hide(WindowInsetsCompat.Type.systemBars());

            // Vuốt nhẹ từ mép màn hình mới hiện lại thanh hệ thống, sau đó tự ẩn
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            );
        }
    }
}