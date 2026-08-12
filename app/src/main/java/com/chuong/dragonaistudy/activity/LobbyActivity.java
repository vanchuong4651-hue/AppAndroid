package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.model.User;
import com.chuong.dragonaistudy.network.UserService;
import com.chuong.dragonaistudy.utils.Constants;

public class LobbyActivity extends BaseActivity {

    private static final String TAG = "LobbyActivity";
    private TextView tvUserName, tvTokenBalance;
    private UserService userService;
    private DatabaseHelper db;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lobby);

        initViews();
        db = new DatabaseHelper(this);
        userService = new UserService();

        currentUserId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
                .getString(Constants.KEY_USER_ID, null);

        if (currentUserId == null || currentUserId.isEmpty()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        loadUserProfile();
        setupNavigation();
    }

    private void initViews() {
        tvUserName = findViewById(R.id.tvUserName);
        tvTokenBalance = findViewById(R.id.tvTokenBalance);
    }

    private void loadUserProfile() {
        User localUser = db.getUser(currentUserId);
        if (localUser != null) {
            tvUserName.setText(localUser.getFullName());
            userService.syncUserToFirestore(localUser, new UserService.UserCallback() {
                @Override
                public void onSuccess(User remoteUser) {
                    if (remoteUser != null) {
                        tvTokenBalance.setText(String.valueOf(remoteUser.getDragonTokens()));
                    }
                }
                @Override
                public void onError(String message) {
                    Toast.makeText(LobbyActivity.this, "Lỗi cập nhật: " + message, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void setupNavigation() {
        View btnStudy = findViewById(R.id.btnStudyLab);
        if (btnStudy != null) btnStudy.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));

        View btnPracticeHeader = findViewById(R.id.btnPracticeHeader);
        if (btnPracticeHeader != null) btnPracticeHeader.setOnClickListener(v -> startActivity(new Intent(this, QuizActivity.class)));

        View btnGacha = findViewById(R.id.btnMemeGacha);
        if (btnGacha != null) btnGacha.setOnClickListener(v -> startActivity(new Intent(this, GachaActivity.class)));

        View btnVault = findViewById(R.id.btnMemeVault);
        if (btnVault != null) btnVault.setOnClickListener(v -> startActivity(new Intent(this, MemeVaultActivity.class)));
        
        View avatar = findViewById(R.id.ivUserAvatar);
        if (avatar != null) avatar.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserProfile();
    }
}
