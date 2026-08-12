package com.chuong.dragonaistudy.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.data.UserPreferences;
import com.chuong.dragonaistudy.interfaces.GeminiCallback;
import com.chuong.dragonaistudy.model.StudyBlock;
import com.chuong.dragonaistudy.network.GeminiResponseParser;
import com.chuong.dragonaistudy.network.GeminiService;
import com.chuong.dragonaistudy.utils.BlockRenderHelper;

import java.util.List;

public class StatisticsActivity extends BaseActivity {

    private TextView tvTotalQuestions, tvTopSubject, tvAccuracy, tvTotalTime;
    private LinearLayout layoutAiReviewContainer;
    private ProgressBar pbAiReview;
    private ImageButton btnBack;

    private DatabaseHelper db;
    private GeminiService gemini;
    private UserPreferences prefs;
    private final GeminiResponseParser parser = new GeminiResponseParser();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        initViews();
        db = new DatabaseHelper(this);
        gemini = new GeminiService();
        prefs = new UserPreferences(this);

        loadStatistics();

        btnBack.setOnClickListener(v -> finish());
    }

    private void initViews() {
        tvTotalQuestions = findViewById(R.id.tvTotalQuestions);
        tvTopSubject = findViewById(R.id.tvTopSubject);
        tvAccuracy = findViewById(R.id.tvAccuracy);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        layoutAiReviewContainer = findViewById(R.id.layoutAiReviewContainer);
        pbAiReview = findViewById(R.id.pbAiReview);
        btnBack = findViewById(R.id.btnBack);
    }

    private void loadStatistics() {
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        if (userId == null) return;

        com.chuong.dragonaistudy.model.Statistic stat = db.getDashboardStats(userId);

        int questions = stat.getTotalQuestions();
        int timeInSeconds = stat.getTotalTime();
        double accuracy = stat.getAverageAccuracy();
        String topSubject = stat.getTopSubject();

        tvTotalQuestions.setText(String.valueOf(questions));
        tvTopSubject.setText(topSubject);
        tvAccuracy.setText(String.format("%.1f%%", accuracy));
        tvTotalTime.setText(formatTime(timeInSeconds));

        // Gọi AI nhận xét
        requestAiReview(questions, topSubject, accuracy, timeInSeconds);
    }

    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        if (minutes < 60) return minutes + "p";
        int hours = minutes / 60;
        int remainingMinutes = minutes % 60;
        return hours + "h " + remainingMinutes + "p";
    }

    private void requestAiReview(int questions, String subject, double accuracy, int timeSeconds) {
        pbAiReview.setVisibility(View.VISIBLE);
        
        String prompt = "Dựa trên dữ liệu học tập sau đây, hãy đưa ra một nhận xét ngắn gọn (khoảng 3-4 câu) " +
                "về tiến độ học tập và lời khuyên cho học sinh:\n" +
                "- Tổng số câu hỏi đã hỏi: " + questions + "\n" +
                "- Môn học học nhiều nhất: " + subject + "\n" +
                "- Tỷ lệ làm bài tập chính xác: " + String.format("%.1f%%", accuracy) + "\n" +
                "- Tổng thời gian học: " + formatTime(timeSeconds) + "\n" +
                "Hãy xưng hô là MemeLord AI và trả lời thật thân thiện, hóm hỉnh.";

        gemini.ask(prompt, prefs.level(), prefs.style(), prefs.subjects(), prefs.getAiModelName(), null, null, new GeminiCallback() {
            @Override
            public void onUpdate(String chunk) {
                // For reports, we wait for full JSON or handle streaming if structured
            }

            @Override
            public void onSuccess(String fullAnswer) {
                pbAiReview.setVisibility(View.GONE);
                List<StudyBlock> blocks = parser.parseResponse(fullAnswer);
                BlockRenderHelper.renderBlocks(layoutAiReviewContainer, blocks, null);
            }

            @Override
            public void onError(String message) {
                pbAiReview.setVisibility(View.GONE);
                // Simple error message as a single block
                StudyBlock errorBlock = new StudyBlock(com.chuong.dragonaistudy.model.StudyBlockType.TEXT, 
                        "Rất tiếc, MemeLord AI đang bận nên chưa thể nhận xét tiến độ lúc này. Bạn hãy tiếp tục cố gắng nhé!");
                BlockRenderHelper.renderBlocks(layoutAiReviewContainer, java.util.Collections.singletonList(errorBlock), null);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gemini != null) gemini.shutdown();
    }
}
