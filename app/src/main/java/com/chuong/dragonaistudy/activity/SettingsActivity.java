package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.data.UserPreferences;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

public class SettingsActivity extends BaseActivity {

    private MaterialButton btnClearHistory, btnDeleteAccount;
    private ImageButton btnBack;
    private DatabaseHelper db;
    private UserPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        db = new DatabaseHelper(this);
        prefs = new UserPreferences(this);

        btnBack = findViewById(R.id.btnBack);
        btnClearHistory = findViewById(R.id.btnClearHistory);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);

        btnBack.setOnClickListener(v -> finish());

        btnClearHistory.setOnClickListener(v -> showClearHistoryDialog());
        btnDeleteAccount.setOnClickListener(v -> showDeleteAccountDialog());
    }

    private void showClearHistoryDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa lịch sử?")
                .setMessage("Bạn có chắc chắn muốn xóa toàn bộ tin nhắn trò chuyện? Hành động này không thể hoàn tác.")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
                    if (userId != null) {
                        db.getWritableDatabase().delete("messages", "user_id=?", new String[]{userId});
                        Toast.makeText(this, "Đã xóa lịch sử!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showDeleteAccountDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Xóa vĩnh viễn dữ liệu?")
                .setMessage("Dữ liệu của bạn (Hồ sơ, Lịch sử, Thống kê) sẽ bị xóa vĩnh viễn theo quy định COPPA/GDPR. Bạn sẽ được đăng xuất.")
                .setPositiveButton("Xóa tất cả", (dialog, which) -> {
                    String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
                    if (userId != null) {
                        FirebaseAuth.getInstance().signOut();
                        db.clearUserData(userId);
                        prefs.clear();
                        
                        // Đăng xuất và quay về màn hình Login
                        Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
