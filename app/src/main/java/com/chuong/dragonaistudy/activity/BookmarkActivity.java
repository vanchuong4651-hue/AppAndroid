package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.adapter.HistoryAdapter;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

public class BookmarkActivity extends BaseActivity {

    private RecyclerView rvBookmarks;
    private TextView tvEmpty;
    private ImageButton btnBack;
    
    private List<ChatMessage> list = new ArrayList<>();
    private HistoryAdapter adapter;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bookmark);

        rvBookmarks = findViewById(R.id.rvBookmarks);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnBack = findViewById(R.id.btnBack);
        
        db = new DatabaseHelper(this);
        loadBookmarks();

        btnBack.setOnClickListener(v -> finish());
    }

    private void loadBookmarks() {
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        list.clear();
        list.addAll(db.getBookmarks(userId));

        View btnReview = findViewById(R.id.btnReview);
        if (btnReview != null) {
            btnReview.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
            btnReview.setOnClickListener(v -> startActivity(new Intent(this, ReviewActivity.class)));
        }

        if (list.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvBookmarks.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvBookmarks.setVisibility(View.VISIBLE);
            
            adapter = new HistoryAdapter(list);
            adapter.setOnBookmarkListener((message, position) -> {
                // Hủy bookmark ngay tại đây
                db.updateBookmark(message, false);
                list.remove(position);
                adapter.notifyItemRemoved(position);
                if (list.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    rvBookmarks.setVisibility(View.GONE);
                }
            });
            rvBookmarks.setLayoutManager(new LinearLayoutManager(this));
            rvBookmarks.setAdapter(adapter);
        }
    }
}
