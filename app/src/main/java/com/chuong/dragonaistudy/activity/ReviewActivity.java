package com.chuong.dragonaistudy.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.model.ChatMessage;
import com.chuong.dragonaistudy.utils.Constants;
import com.google.android.material.button.MaterialButton;
import java.util.List;

public class ReviewActivity extends BaseActivity {

    private TextView tvReviewText, tvCount, tvEmpty;
    private View layoutControls;
    private MaterialButton btnHard, btnGood, btnEasy;
    
    private DatabaseHelper db;
    private List<ChatMessage> dueItems;
    private int currentIdx = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);

        db = new DatabaseHelper(this);
        initViews();
        loadDueItems();
    }

    private void initViews() {
        tvReviewText = findViewById(R.id.tvReviewText);
        tvCount = findViewById(R.id.tvCount);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutControls = findViewById(R.id.layoutControls);
        btnHard = findViewById(R.id.btnHard);
        btnGood = findViewById(R.id.btnGood);
        btnEasy = findViewById(R.id.btnEasy);

        tvReviewText.setOnClickListener(v -> layoutControls.setVisibility(View.VISIBLE));

        btnHard.setOnClickListener(v -> submitReview(2));
        btnGood.setOnClickListener(v -> submitReview(4));
        btnEasy.setOnClickListener(v -> submitReview(5));
    }

    private void loadDueItems() {
        String userId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).getString(Constants.KEY_USER_ID, "");
        dueItems = db.getDueReviews(userId);
        
        if (dueItems == null || dueItems.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            findViewById(R.id.cardReview).setVisibility(View.GONE);
        } else {
            displayItem();
        }
    }

    private void displayItem() {
        ChatMessage item = dueItems.get(currentIdx);
        com.chuong.dragonaistudy.utils.StudyRenderer.render(tvReviewText, item.getText());
        tvCount.setText("Còn lại: " + (dueItems.size() - currentIdx));
        layoutControls.setVisibility(View.INVISIBLE);
    }

    private void submitReview(int quality) {
        ChatMessage item = dueItems.get(currentIdx);
        
        // Simple SRS Logic (SM-2 simplified)
        // In a real app, we'd read EF and I from the database.
        // For this demo, we'll just update based on quality.
        
        int interval = 1;
        if (quality == 4) interval = 3;
        if (quality == 5) interval = 7;
        
        long nextReview = System.currentTimeMillis() + (interval * 86400000L);
        db.updateSRS(item.getId(), interval, 2.5, nextReview);
        
        currentIdx++;
        if (currentIdx < dueItems.size()) {
            displayItem();
        } else {
            Toast.makeText(this, "Hoàn thành ôn tập hôm nay!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
