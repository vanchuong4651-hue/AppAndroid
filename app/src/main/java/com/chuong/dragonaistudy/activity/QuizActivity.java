package com.chuong.dragonaistudy.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.data.UserPreferences;
import com.chuong.dragonaistudy.interfaces.GeminiCallback;
import com.chuong.dragonaistudy.model.Card;
import com.chuong.dragonaistudy.model.ChatMessage;
import com.chuong.dragonaistudy.network.GachaEngine;
import com.chuong.dragonaistudy.network.GeminiService;
import com.chuong.dragonaistudy.network.UserService;
import com.chuong.dragonaistudy.utils.Constants;
import com.chuong.dragonaistudy.utils.StudyRenderer;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class QuizActivity extends BaseActivity {

    private TextView tvQuestion, tvProgress, tvExplanation;
    private ProgressBar quizProgress, loadingIndicator;
    private MaterialButton btnNext, btnStartQuiz;
    private EditText etTopic;
    private ChipGroup chipGroupTopics;
    private View topicSelectionCard, questionCard;
    private GridLayout answerButtonGrid;
    private MaterialButton[] optButtons = new MaterialButton[4];

    private GeminiService gemini;
    private DatabaseHelper db;
    private UserPreferences prefs;
    private UserService userService;
    private GachaEngine gacha;

    private List<QuizQuestion> questions = new ArrayList<>();
    private int currentIdx = 0;
    private int score = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        initViews();
        db = new DatabaseHelper(this);
        gemini = new GeminiService();
        prefs = new UserPreferences(this);
        userService = new UserService();
        gacha = new GachaEngine();
    }

    private void initViews() {
        tvQuestion = findViewById(R.id.tvQuestion);
        tvProgress = findViewById(R.id.tvProgress);
        tvExplanation = findViewById(R.id.tvExplanation);
        quizProgress = findViewById(R.id.quizProgress);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        btnNext = findViewById(R.id.btnNext);
        btnStartQuiz = findViewById(R.id.btnStartQuiz);
        etTopic = findViewById(R.id.etTopic);
        chipGroupTopics = findViewById(R.id.chipGroupTopics);
        topicSelectionCard = findViewById(R.id.topicSelectionCard);
        questionCard = findViewById(R.id.questionCard);
        answerButtonGrid = findViewById(R.id.answerButtonGrid);

        chipGroupTopics.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = findViewById(checkedIds.get(0));
                if (chip != null) {
                    etTopic.setText(chip.getText().toString());
                }
            }
        });

        optButtons[0] = findViewById(R.id.btnOpt0);
        optButtons[1] = findViewById(R.id.btnOpt1);
        optButtons[2] = findViewById(R.id.btnOpt2);
        optButtons[3] = findViewById(R.id.btnOpt3);

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            optButtons[i].setOnClickListener(v -> handleAnswer(idx));
        }

        btnStartQuiz.setOnClickListener(v -> {
            String topic = etTopic.getText().toString().trim();
            if (topic.isEmpty()) {
                etTopic.setError("Vui lòng nhập chủ đề!");
                return;
            }
            startQuiz(topic);
        });

        btnNext.setOnClickListener(v -> handleNext());
    }

    private void startQuiz(String topic) {
        topicSelectionCard.setVisibility(View.GONE);
        loadingIndicator.setVisibility(View.VISIBLE);
        
        String userId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).getString(Constants.KEY_USER_ID, "");
        List<ChatMessage> history = db.getAll(userId);
        
        gemini.generateQuiz(prefs.level(), prefs.subjects(), topic, prefs.getAiModelName(), history, new GeminiCallback() {
            @Override
            public void onUpdate(String chunk) {}

            @Override
            public void onSuccess(String result) {
                loadingIndicator.setVisibility(View.GONE);
                questionCard.setVisibility(View.VISIBLE);
                answerButtonGrid.setVisibility(View.VISIBLE);
                // Ensure formatting is applied to the raw result before parsing
                parseQuizJson(result);
            }

            @Override
            public void onError(String error) {
                loadingIndicator.setVisibility(View.GONE);
                topicSelectionCard.setVisibility(View.VISIBLE);
                Toast.makeText(QuizActivity.this, "Lỗi tạo Quiz: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void parseQuizJson(String json) {
        try {
            String cleanJson = json.replaceAll("```json|```", "").trim();
            JSONObject root = new JSONObject(cleanJson);
            JSONArray array = root.getJSONArray("questions");
            questions.clear();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                QuizQuestion q = new QuizQuestion();
                q.text = obj.getString("text");
                q.explanation = obj.optString("explanation", "");
                JSONArray optArray = obj.getJSONArray("options");
                q.options = new ArrayList<>();
                for (int j = 0; j < optArray.length(); j++) {
                    q.options.add(optArray.getString(j));
                }
                // Clamp correct index to a valid range to avoid ArrayIndexOutOfBounds crash
                int correct = obj.optInt("correct", 0);
                q.correct = Math.max(0, Math.min(correct, q.options.size() - 1));
                questions.add(q);
            }
            if (!questions.isEmpty()) displayQuestion();
            else throw new Exception("Không có câu hỏi");
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi phân tích dữ liệu Quiz: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            topicSelectionCard.setVisibility(View.VISIBLE);
            questionCard.setVisibility(View.GONE);
            answerButtonGrid.setVisibility(View.GONE);
        }
    }

    private void displayQuestion() {
        QuizQuestion q = questions.get(currentIdx);
        StudyRenderer.render(tvQuestion, q.text);
        tvProgress.setText((currentIdx + 1) + "/" + questions.size());
        quizProgress.setMax(questions.size());
        quizProgress.setProgress(currentIdx + 1);

        tvExplanation.setVisibility(View.GONE);
        btnNext.setVisibility(View.INVISIBLE);

        for (int i = 0; i < 4; i++) {
            optButtons[i].setEnabled(true);
            optButtons[i].setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.bg_dark_slate)));
            if (i < q.options.size()) {
                optButtons[i].setVisibility(View.VISIBLE);
                StudyRenderer.render(optButtons[i], q.options.get(i));
            } else {
                optButtons[i].setVisibility(View.GONE);
            }
        }
    }

    private void handleAnswer(int selectedIdx) {
        QuizQuestion q = questions.get(currentIdx);
        boolean isCorrect = (selectedIdx == q.correct);
        
        String userId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).getString(Constants.KEY_USER_ID, "");

        if (isCorrect) {
            score++;
            userService.addTokens(userId, 5); // Thưởng 5 tokens
            optButtons[selectedIdx].setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(android.R.color.holo_green_light)));
        } else {
            optButtons[selectedIdx].setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(android.R.color.holo_red_light)));
            optButtons[q.correct].setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(android.R.color.holo_green_light)));
        }

        for (MaterialButton btn : optButtons) btn.setEnabled(false);

        if (!q.explanation.isEmpty()) {
            StudyRenderer.render(tvExplanation, q.explanation);
            tvExplanation.setVisibility(View.VISIBLE);
        }
        btnNext.setVisibility(View.VISIBLE);
        if (currentIdx == questions.size() - 1) {
            btnNext.setText("Hoàn tất");
        }
    }

    private void handleNext() {
        if (currentIdx < questions.size() - 1) {
            currentIdx++;
            displayQuestion();
        } else {
            finishQuiz();
        }
    }

    private void finishQuiz() {
        String userId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).getString(Constants.KEY_USER_ID, "");
        db.saveQuizResult(userId, score, questions.size());
        
        String message = "Bạn đúng " + score + "/" + questions.size() + " câu!";
        
        if (score == 10 && questions.size() == 10) {
            message += "\nXuất sắc! Bạn nhận được 1 thẻ Meme ngẫu nhiên! 🎁";
            gacha.rollGacha(userId, new GachaEngine.GachaCallback() {
                @Override
                public void onSuccess(Card card) {
                    Toast.makeText(QuizActivity.this, "Bạn nhận được thẻ: " + card.getName(), Toast.LENGTH_LONG).show();
                    finish();
                }
                @Override
                public void onError(String error) {
                    Toast.makeText(QuizActivity.this, "Lỗi nhận thẻ: " + error, Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        } else {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private static class QuizQuestion {
        String text;
        List<String> options;
        int correct;
        String explanation;
    }
}
