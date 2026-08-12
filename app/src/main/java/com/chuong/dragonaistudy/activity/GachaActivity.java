package com.chuong.dragonaistudy.activity;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.model.Card;
import com.chuong.dragonaistudy.network.GachaEngine;
import com.chuong.dragonaistudy.utils.Constants;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class GachaActivity extends BaseActivity {

    private TextView tvTokenBalance, tvCardName, tvCardRarity;
    private ImageView ivCardImage, ivGachaCat;
    private MaterialCardView cardResultContainer;
    private MaterialButton btnRoll, btnClaimCard;
    
    private GachaEngine gachaEngine;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gacha);

        initViews();
        gachaEngine = new GachaEngine();
        currentUserId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
                .getString(Constants.KEY_USER_ID, null);
        if (currentUserId == null || currentUserId.isEmpty()) {
            Toast.makeText(this, "Vui long dang nhap lai.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnRoll.setOnClickListener(v -> performRoll());
        
        btnClaimCard.setOnClickListener(v -> {
            Toast.makeText(this, "Đã thêm vào kho đồ! 📦", Toast.LENGTH_SHORT).show();
            cardResultContainer.setVisibility(View.INVISIBLE);
            btnRoll.setVisibility(View.VISIBLE);
            resetCatToStatic();
        });
        
        loadTokens();
        
        // Preload GIF to memory for instant start
        Glide.with(this).asGif().load(R.drawable.spin_cat).preload();
        
        // Load initial static cat frame (Zero-lag strategy)
        resetCatToStatic();
    }

    private void resetCatToStatic() {
        Glide.with(this)
                .asBitmap()
                .load(R.drawable.spin_cat)
                .into(ivGachaCat);
    }

    private void initViews() {
        tvTokenBalance = findViewById(R.id.tvTokenBalance);
        tvCardName = findViewById(R.id.tvCardName);
        tvCardRarity = findViewById(R.id.tvCardRarity);
        ivCardImage = findViewById(R.id.ivCardImage);
        ivGachaCat = findViewById(R.id.ivGachaCat);
        cardResultContainer = findViewById(R.id.cardResultContainer);
        btnRoll = findViewById(R.id.btnRoll);
        btnClaimCard = findViewById(R.id.btnClaimCard);
        
        // Ensure claim button is visible in result card but card container is hidden
        btnClaimCard.setVisibility(View.VISIBLE);
        cardResultContainer.setVisibility(View.INVISIBLE);
    }

    private void loadTokens() {
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users").document(currentUserId)
                .get().addOnSuccessListener(documentSnapshot -> {
                    Long tokens = documentSnapshot.getLong("dragonTokens");
                    tvTokenBalance.setText(String.valueOf(tokens != null ? tokens : 0));
                });
    }

    private void performRoll() {
        // 1. Hide the roll button immediately
        btnRoll.setVisibility(View.GONE);
        cardResultContainer.setVisibility(View.INVISIBLE);

        // 2. Start spinning the cat instantly
        Glide.with(this)
                .asGif()
                .load(R.drawable.spin_cat)
                .placeholder(ivGachaCat.getDrawable())
                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.NONE)
                .into(ivGachaCat);

        // 3. Request from Server
        gachaEngine.rollGacha(currentUserId, new GachaEngine.GachaCallback() {
            @Override
            public void onSuccess(Card card) {
                // Wait for animation cycle
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    showResult(card);
                    loadTokens();
                    // Button stays hidden until "NHẬN" is clicked
                }, 2500);
            }

            @Override
            public void onError(String message) {
                btnRoll.setVisibility(View.VISIBLE);
                resetCatToStatic();
                Toast.makeText(GachaActivity.this, "Lỗi: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showResult(Card card) {
        cardResultContainer.setVisibility(View.VISIBLE);
        
        tvCardName.setText(card.getName());
        tvCardRarity.setText(card.getRarity());
        
        // Hybrid Image Loading (Base64 Support)
        String imgPath = card.getImageUrl();
        if (imgPath != null && imgPath.startsWith("base64:")) {
            try {
                String pureBase64 = imgPath.substring(7);
                byte[] decodedString = android.util.Base64.decode(pureBase64, android.util.Base64.DEFAULT);
                android.graphics.Bitmap decodedByte = android.graphics.BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                ivCardImage.setImageBitmap(decodedByte);
            } catch (Exception e) {
                ivCardImage.setImageResource(R.drawable.ml);
            }
        } else {
            int resId = getResources().getIdentifier(imgPath, "drawable", getPackageName());
            if (resId != 0) {
                ivCardImage.setImageResource(resId);
            } else {
                Glide.with(this)
                        .load(imgPath)
                        .placeholder(R.drawable.ml)
                        .error(android.R.drawable.ic_menu_report_image)
                        .into(ivCardImage);
            }
        }
        
        // Rarity Styling
        int color = card.getRarityColor();
        tvCardRarity.setTextColor(color);
        cardResultContainer.setStrokeColor(color);
    }
}
