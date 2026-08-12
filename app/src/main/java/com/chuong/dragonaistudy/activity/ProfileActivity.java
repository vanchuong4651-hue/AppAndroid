package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.data.UserPreferences;
import com.chuong.dragonaistudy.model.User;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class ProfileActivity extends BaseActivity {

    private TextView tvName, tvEmail, tvLevel, tvStyle, btnEditLevel, btnEditStyle;
    private ChipGroup chipGroupSubjects;
    private ImageButton btnBack;
    private MaterialButton btnSignOut, btnRunCode;
    private TextInputEditText etAdminCode;

    private DatabaseHelper db;
    private UserPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        initViews();
        db = new DatabaseHelper(this);
        prefs = new UserPreferences(this);

        loadUserData();

        btnBack.setOnClickListener(v -> finish());
        btnSignOut.setOnClickListener(v -> handleSignOut());
        btnRunCode.setOnClickListener(v -> handleAdminCode());
        btnEditLevel.setOnClickListener(v -> showLevelEditDialog());
        btnEditStyle.setOnClickListener(v -> showStyleEditDialog());
    }

    private void initViews() {
        tvName = findViewById(R.id.tvName);
        tvEmail = findViewById(R.id.tvEmail);
        tvLevel = findViewById(R.id.tvLevel);
        tvStyle = findViewById(R.id.tvStyle);
        btnEditLevel = findViewById(R.id.btnEditLevel);
        btnEditStyle = findViewById(R.id.btnEditStyle);
        chipGroupSubjects = findViewById(R.id.chipGroupSubjects);
        btnBack = findViewById(R.id.btnBack);
        btnSignOut = findViewById(R.id.btnSignOut);
        btnRunCode = findViewById(R.id.btnRunCode);
        etAdminCode = findViewById(R.id.etAdminCode);
    }

    private void handleAdminCode() {
        String code = etAdminCode.getText() != null ? etAdminCode.getText().toString().trim() : "";
        if ("/script.992001".equals(code)) {
            Toast.makeText(this, "Welcome, Meme Lord!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, AdminActivity.class));
            etAdminCode.setText("");
        } else {
            Toast.makeText(this, "Mã không hợp lệ!", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadUserData() {
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        if (userId == null) return;

        User user = db.getUser(userId);
        if (user != null) {
            tvName.setText(user.getFullName());
            tvEmail.setText(user.getEmail());
            
            String level = user.getLevel();
            tvLevel.setText(level != null && !level.isEmpty() ? level : "Chưa thiết lập");
            
            // Đồng bộ hiển thị Phong cách và Chế độ AI
            String style = user.getStyle();
            String aiMode = prefs.aiMode();
            String displayStyle = (style != null && !style.isEmpty() ? style : "Chi tiết") + " (Mode: " + aiMode + ")";
            tvStyle.setText(displayStyle);

            chipGroupSubjects.removeAllViews();
            if (user.getSubjects() != null && !user.getSubjects().isEmpty()) {
                for (String sub : user.getSubjects()) {
                    Chip chip = new Chip(this);
                    chip.setText(sub);
                    chip.setCheckable(false);
                    chip.setClickable(false);
                    chip.setChipBackgroundColorResource(android.R.color.transparent);
                    chip.setChipStrokeColor(android.content.res.ColorStateList.valueOf(0xFF60A5FA));
                    chip.setChipStrokeWidth(2f);
                    chip.setTextColor(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
                    chipGroupSubjects.addView(chip);
                }
            } else {
                TextView tvEmpty = new TextView(this);
                tvEmpty.setText("Chưa chọn môn học nào");
                tvEmpty.setTextColor(0xFF94A3B8);
                chipGroupSubjects.addView(tvEmpty);
            }
        }
    }

    private void handleSignOut() {
        FirebaseAuth.getInstance().signOut();
        new UserPreferences(this).clear();
        Toast.makeText(this, "Đã đăng xuất tài khoản", Toast.LENGTH_SHORT).show();
        
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLevelEditDialog() {
        String[] levels = {"Lop 6", "Lop 7", "Lop 8", "Lop 9", "Lop 10", "Lop 11", "Lop 12", "Dai hoc"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Chọn cấp học mới")
                .setItems(levels, (dialog, which) -> {
                    String newLevel = levels[which];
                    updateUserLevel(newLevel);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void updateUserLevel(String newLevel) {
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE)
                .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        if (userId == null) return;

        User user = db.getUser(userId);
        if (user != null) {
            user.setLevel(newLevel);
            db.saveUser(user);

            // Cập nhật SharedPreferences
            getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).edit()
                    .putString(com.chuong.dragonaistudy.utils.Constants.KEY_LEVEL, newLevel)
                    .apply();

            // Cập nhật UserPreferences (helper class)
            String subjects = (user.getSubjects() != null) ? String.join(", ", user.getSubjects()) : "";
            prefs.saveWithSubjects(newLevel, user.getStyle(), subjects);

            tvLevel.setText(newLevel);
            Toast.makeText(this, "Đã cập nhật cấp học: " + newLevel, Toast.LENGTH_SHORT).show();

            // Đồng bộ Firestore
            new com.chuong.dragonaistudy.network.UserService().syncUserToFirestore(user, new com.chuong.dragonaistudy.network.UserService.UserCallback() {
                @Override public void onSuccess(User u) {}
                @Override public void onError(String msg) {
                    android.util.Log.e("ProfileActivity", "Lỗi đồng bộ Firestore: " + msg);
                }
            });
        }
    }

    private void showStyleEditDialog() {
        String[] styles = {"Chi tiết", "Ngắn gọn", "Từng bước"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Chọn phong cách AI")
                .setItems(styles, (dialog, which) -> {
                    String newStyle = styles[which];
                    updateUserStyle(newStyle);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void updateUserStyle(String newStyle) {
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE)
                .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        if (userId == null) return;

        User user = db.getUser(userId);
        if (user != null) {
            user.setStyle(newStyle);
            db.saveUser(user);

            // Cập nhật SharedPreferences
            getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).edit()
                    .putString(com.chuong.dragonaistudy.utils.Constants.KEY_STYLE, newStyle)
                    .apply();

            // Cập nhật AI Mode tương ứng
            String aiMode;
            if ("Ngắn gọn".equals(newStyle)) aiMode = com.chuong.dragonaistudy.utils.Constants.MODE_FAST;
            else if ("Từng bước".equals(newStyle)) aiMode = com.chuong.dragonaistudy.utils.Constants.MODE_SMART;
            else aiMode = com.chuong.dragonaistudy.utils.Constants.MODE_BALANCED;
            prefs.saveAiMode(aiMode);

            // Cập nhật UserPreferences
            String subjects = (user.getSubjects() != null) ? String.join(", ", user.getSubjects()) : "";
            prefs.saveWithSubjects(user.getLevel(), newStyle, subjects);

            String displayStyle = newStyle + " (Mode: " + aiMode + ")";
            tvStyle.setText(displayStyle);
            Toast.makeText(this, "Đã cập nhật phong cách: " + newStyle, Toast.LENGTH_SHORT).show();

            // Đồng bộ Firestore
            new com.chuong.dragonaistudy.network.UserService().syncUserToFirestore(user, new com.chuong.dragonaistudy.network.UserService.UserCallback() {
                @Override public void onSuccess(User u) {}
                @Override public void onError(String msg) {
                    android.util.Log.e("ProfileActivity", "Lỗi đồng bộ Firestore: " + msg);
                }
            });
        }
    }
}
