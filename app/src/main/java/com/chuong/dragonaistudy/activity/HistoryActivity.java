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
import java.util.Collections;
import java.util.List;

public class HistoryActivity extends BaseActivity {

    private RecyclerView rvHistory;
    private TextView tvEmpty;
    private ImageButton btnBack, btnFilterDate;
    private android.widget.EditText etSearch;
    private com.google.android.material.button.MaterialButton btnViewBookmarks;
    
    private List<ChatMessage> fullList = new ArrayList<>();
    private List<ChatMessage> filteredList = new ArrayList<>();
    private HistoryAdapter adapter;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        initViews();
        
        db = new DatabaseHelper(this);
        loadHistory();

        btnBack.setOnClickListener(v -> finish());
        
        setupSearchAndFilters();
    }

    private void initViews() {
        rvHistory = findViewById(R.id.rvHistory);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnBack = findViewById(R.id.btnBack);
        btnFilterDate = findViewById(R.id.btnFilterDate);
        etSearch = findViewById(R.id.etSearch);
        btnViewBookmarks = findViewById(R.id.btnViewBookmarks);
    }

    private void setupSearchAndFilters() {
        // Tìm kiếm theo text
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        // Lọc theo ngày
        btnFilterDate.setOnClickListener(v -> {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            new android.app.DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                filterByDate(year, month, dayOfMonth);
            }, cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH), cal.get(java.util.Calendar.DAY_OF_MONTH)).show();
        });

        // Nút xem Bookmark
        btnViewBookmarks.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookmarkActivity.class);
            startActivity(intent);
        });
    }

    private void filter(String query) {
        filteredList.clear();
        for (ChatMessage m : fullList) {
            if (m.getText().toLowerCase().contains(query.toLowerCase())) {
                filteredList.add(m);
            }
        }
        updateRecyclerView();
    }

    private void filterByDate(int year, int month, int day) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(year, month, day, 0, 0, 0);
        long startOfDay = cal.getTimeInMillis();
        cal.set(year, month, day, 23, 59, 59);
        long endOfDay = cal.getTimeInMillis();

        filteredList.clear();
        for (ChatMessage m : fullList) {
            if (m.getCreatedAt() >= startOfDay && m.getCreatedAt() <= endOfDay) {
                filteredList.add(m);
            }
        }
        updateRecyclerView();
    }

    private void updateRecyclerView() {
        if (filteredList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvHistory.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvHistory.setVisibility(View.VISIBLE);
            
            adapter = new HistoryAdapter(filteredList);
            adapter.setOnBookmarkListener((message, position) -> {
                boolean newStatus = !message.isBookmarked();
                db.updateBookmark(message, newStatus);
                message.setBookmarked(newStatus);
                adapter.notifyItemChanged(position);
            });
            rvHistory.setLayoutManager(new LinearLayoutManager(this));
            rvHistory.setAdapter(adapter);
        }
    }

    private void loadHistory() {
        fullList.clear();
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        fullList.addAll(db.getAll(userId));
        
        // Đảo ngược danh sách để cái mới nhất ở trên cùng
        Collections.reverse(fullList);
        
        filteredList.clear();
        filteredList.addAll(fullList);

        updateRecyclerView();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) {
            db.close();
        }
    }
}