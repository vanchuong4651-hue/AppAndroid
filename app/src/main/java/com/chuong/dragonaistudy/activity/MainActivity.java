package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.adapter.ChatAdapter;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.data.UserPreferences;
import com.chuong.dragonaistudy.model.ChatMessage;
import com.chuong.dragonaistudy.model.StudyBlock;
import com.chuong.dragonaistudy.network.GeminiResponseParser;
import com.chuong.dragonaistudy.network.GeminiService;
import com.chuong.dragonaistudy.network.UserService;
import com.chuong.dragonaistudy.notification.NotificationHelper;
import com.chuong.dragonaistudy.notification.ReminderWorker;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import android.Manifest;
import android.os.Build;

public class MainActivity extends BaseActivity {

    private RecyclerView rvMessages;
    private EditText edtQuestion;
    private android.widget.ImageButton btnHistory, btnStats, btnSettings, btnPickImage, btnMic;
    private android.widget.ImageButton btnRemoveImage;
    private MaterialButton btnModeFast, btnModeBalanced, btnModeSmart;
    private MaterialButton btnActionSummarize, btnActionExplain, btnActionMore, btnActionQuiz;
    private com.google.android.material.floatingactionbutton.FloatingActionButton btnSend;
    private com.google.android.material.card.MaterialCardView layoutImagePreview;
    private android.widget.ImageView ivPreview;
    private ProgressBar progressBar;

    private final List<ChatMessage> messages = new ArrayList<>();
    private ChatAdapter adapter;
    private DatabaseHelper db;
    private GeminiService gemini;
    private UserPreferences prefs;
    private UserService userService;

    private android.speech.tts.TextToSpeech tts;
    private android.speech.SpeechRecognizer speechRecognizer;
    private long sessionStartTime;
    
    private String selectedImageBase64 = null;
    private final androidx.activity.result.ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            processSelectedImage(uri);
                        }
                    });

    private final androidx.activity.result.ActivityResultLauncher<String> recordAudioPermissionLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            startListening();
                        } else {
                            Toast.makeText(this, "Cần quyền Microphone để sử dụng tính năng này!", Toast.LENGTH_SHORT).show();
                        }
                    });

    private final androidx.activity.result.ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            scheduleReminders();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();

        db = new DatabaseHelper(this);
        gemini = new GeminiService();
        prefs = new UserPreferences(this);
        userService = new UserService();
        
        NotificationHelper.createNotificationChannel(this);
        checkNotificationPermission();

        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE)
                .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);

        messages.addAll(db.getAll(userId));
        adapter = new ChatAdapter(messages);
        adapter.setOnSpeakListener(this::speakText);
        adapter.setOnBookmarkListener((message, position) -> {
            boolean newStatus = !message.isBookmarked();
            db.updateBookmark(message, newStatus);
            message.setBookmarked(newStatus);
            adapter.notifyItemChanged(position);
        });
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);
        adapter.setRecyclerView(rvMessages);

        if (!messages.isEmpty()) {
            rvMessages.scrollToPosition(messages.size() - 1);
        }

        btnSend.setOnClickListener(v -> handleSendMessage());

        setupModeSelection();

        btnHistory.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.btnProfile).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        initVoiceEngines();

        btnStats.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, StatisticsActivity.class)));

        btnSettings.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, SettingsActivity.class)));
    }

    private void initVoiceEngines() {
        tts = new android.speech.tts.TextToSpeech(this, status -> {
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                tts.setLanguage(java.util.Locale.forLanguageTag("vi-VN"));
            }
        });

        if (android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new android.speech.RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    btnMic.setColorFilter(0xFFEF4444);
                    Toast.makeText(MainActivity.this, "Đang lắng nghe...", Toast.LENGTH_SHORT).show();
                }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {
                    btnMic.setColorFilter(0xFF60A5FA);
                }
                @Override public void onError(int error) {
                    btnMic.setColorFilter(0xFF60A5FA);
                }
                @Override public void onResults(Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        edtQuestion.setText(matches.get(0));
                    }
                }
                @Override public void onPartialResults(Bundle partialResults) {}
                @Override public void onEvent(int eventType, Bundle params) {}
            });
        }
    }

    private void speakText(String text) {
        if (tts != null) {
            tts.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "MemeLordTTS");
        }
    }

    private void startListening() {
        android.content.Intent intent = new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        speechRecognizer.startListening(intent);
    }

    private void initViews() {
        rvMessages = findViewById(R.id.rvMessages);
        edtQuestion = findViewById(R.id.edtQuestion);
        btnSend = findViewById(R.id.btnSend);
        btnHistory = findViewById(R.id.btnHistory);
        btnStats = findViewById(R.id.btnStats);
        progressBar = findViewById(R.id.progressBar);

        btnModeFast = findViewById(R.id.btnModeFast);
        btnModeBalanced = findViewById(R.id.btnModeBalanced);
        btnModeSmart = findViewById(R.id.btnModeSmart);

        btnActionSummarize = findViewById(R.id.btnActionSummarize);
        btnActionExplain = findViewById(R.id.btnActionExplain);
        btnActionMore = findViewById(R.id.btnActionMore);
        btnActionQuiz = findViewById(R.id.btnActionQuiz);

        btnPickImage = findViewById(R.id.btnPickImage);
        btnRemoveImage = findViewById(R.id.btnRemoveImage);
        btnMic = findViewById(R.id.btnMic);
        btnSettings = findViewById(R.id.btnSettings);
        layoutImagePreview = findViewById(R.id.layoutImagePreview);
        ivPreview = findViewById(R.id.ivPreview);

        btnPickImage.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
        btnRemoveImage.setOnClickListener(v -> {
            selectedImageBase64 = null;
            layoutImagePreview.setVisibility(View.GONE);
        });

        btnMic.setOnClickListener(v -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) 
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                recordAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO);
            }
        });

        btnActionQuiz.setOnClickListener(v -> startPractice());
        btnActionSummarize.setOnClickListener(v -> {
            edtQuestion.setText(R.string.action_summarize_prompt);
            handleSendMessage();
        });
        btnActionExplain.setOnClickListener(v -> {
            edtQuestion.setText(R.string.action_explain_prompt);
            handleSendMessage();
        });
        btnActionMore.setOnClickListener(v -> {
            edtQuestion.setText(R.string.action_more_examples_prompt);
            handleSendMessage();
        });
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                scheduleReminders();
            }
        } else {
            scheduleReminders();
        }
    }

    private void scheduleReminders() {
        PeriodicWorkRequest reminderRequest = new PeriodicWorkRequest.Builder(
                ReminderWorker.class,
                24, TimeUnit.HOURS
        ).build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "StudyReminders",
                ExistingPeriodicWorkPolicy.KEEP,
                reminderRequest
        );
    }

    private void startPractice() {
        startActivity(new Intent(this, QuizActivity.class));
    }

    private void processSelectedImage(android.net.Uri uri) {
        try {
            android.graphics.Bitmap bitmap;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                bitmap = android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(this.getContentResolver(), uri));
            } else {
                bitmap = android.provider.MediaStore.Images.Media.getBitmap(this.getContentResolver(), uri);
            }
            android.graphics.Bitmap resized = getResizedBitmap(bitmap, 1024);
            ivPreview.setImageBitmap(resized);
            layoutImagePreview.setVisibility(View.VISIBLE);

            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, baos);
            byte[] b = baos.toByteArray();
            selectedImageBase64 = android.util.Base64.encodeToString(b, android.util.Base64.DEFAULT);
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi xử lý ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private android.graphics.Bitmap getResizedBitmap(android.graphics.Bitmap image, int maxSize) {
        int width = image.getWidth();
        int height = image.getHeight();
        float bitmapRatio = (float) width / (float) height;
        if (bitmapRatio > 1) {
            width = maxSize;
            height = (int) (width / bitmapRatio);
        } else {
            height = maxSize;
            width = (int) (height * bitmapRatio);
        }
        return android.graphics.Bitmap.createScaledBitmap(image, width, height, true);
    }

    private void setupModeSelection() {
        updateModeUI();

        btnModeFast.setOnClickListener(v -> {
            prefs.saveAiMode("Fast");
            updateModeUI();
        });
        btnModeBalanced.setOnClickListener(v -> {
            prefs.saveAiMode("Balanced");
            updateModeUI();
        });
        btnModeSmart.setOnClickListener(v -> {
            prefs.saveAiMode("Smart");
            updateModeUI();
        });
    }

    private void updateModeUI() {
        String currentMode = prefs.aiMode();
        int inactiveColor = 0xFF475569;
        int activeColor = 0xFF2563EB;

        btnModeFast.setBackgroundTintList(android.content.res.ColorStateList.valueOf(java.util.Objects.equals(currentMode, "Fast") ? activeColor : inactiveColor));
        btnModeBalanced.setBackgroundTintList(android.content.res.ColorStateList.valueOf(java.util.Objects.equals(currentMode, "Balanced") ? activeColor : inactiveColor));
        btnModeSmart.setBackgroundTintList(android.content.res.ColorStateList.valueOf(java.util.Objects.equals(currentMode, "Smart") ? activeColor : inactiveColor));
    }

    private void handleSendMessage() {
        String question = edtQuestion.getText().toString().trim();
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE)
                .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);

        if (!com.chuong.dragonaistudy.utils.Validation.isValidQuestion(question) && selectedImageBase64 == null) {
            edtQuestion.setError("Vui lòng nhập câu hỏi hoặc gửi ảnh!");
            return;
        }

        addMessage(new ChatMessage(question.isEmpty() ? "[Hình ảnh]" : question, ChatMessage.USER, userId));

        ChatMessage aiResponse = new ChatMessage("MemeLord AI đang phân tích... ✨", ChatMessage.AI, userId);
        messages.add(aiResponse);
        int aiMsgPosition = messages.size() - 1;
        adapter.notifyItemInserted(aiMsgPosition);
        rvMessages.scrollToPosition(aiMsgPosition);

        String currentImageBase64 = selectedImageBase64;
        edtQuestion.setText("");
        selectedImageBase64 = null;
        layoutImagePreview.setVisibility(View.GONE);
        setLoadingState(true);

        String modelName = prefs.getAiModelName();
        List<ChatMessage> history = new ArrayList<>();
        int start = Math.max(0, messages.size() - 11);
        for (int i = start; i < messages.size() - 2; i++) {
            history.add(messages.get(i));
        }

        gemini.ask(question, prefs.level(), prefs.style(), prefs.subjects(), modelName, currentImageBase64, history, new com.chuong.dragonaistudy.interfaces.GeminiCallback() {
            private boolean isFirstChunk = true;
            private final StringBuilder accumulatedAnswer = new StringBuilder();
            private long lastUpdateTimestamp = 0;

            @Override
            public void onUpdate(String chunk) {
                if (isFirstChunk) {
                    aiResponse.setText("");
                    isFirstChunk = false;
                }
                accumulatedAnswer.append(chunk);

                long now = System.currentTimeMillis();
                if (now - lastUpdateTimestamp > 150) { // Throttle UI updates to 150ms
                    adapter.updateStreamingText(aiMsgPosition, accumulatedAnswer.toString());
                    rvMessages.scrollToPosition(aiMsgPosition);
                    lastUpdateTimestamp = now;
                }
            }

            @Override
            public void onSuccess(String answer) {
                setLoadingState(false);

                // Parse once and serialize for persistence to avoid storing raw JSON/markdown leader
                GeminiResponseParser parser = new GeminiResponseParser();
                List<StudyBlock> blocks = parser.parseResponse(answer);
                String cleanJson = parser.serializeBlocks(blocks);

                aiResponse.setText(cleanJson);
                adapter.finishStreaming(aiMsgPosition, cleanJson);
                db.insert(aiResponse);
                checkIfQuizCompleted(answer);
            }

            @Override
            public void onError(String error) {
                setLoadingState(false);
                aiResponse.setText("⚠️ " + error);
                adapter.finishStreaming(aiMsgPosition, "⚠️ " + error);
            }
        });
    }

    private void checkIfQuizCompleted(String answer) {
        if (answer.contains("chính xác") || answer.contains("Đúng rồi")) {
            String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE)
                    .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
            if (userId == null || userId.isEmpty()) {
                return;
            }
            db.saveQuizResult(userId, 1, 1);
            userService.addTokens(userId, 5);
            Toast.makeText(this, getString(R.string.quiz_complete_reward), Toast.LENGTH_SHORT).show();
        }
    }

    private void addMessage(ChatMessage message) {
        messages.add(message);
        db.insert(message);
        adapter.notifyItemInserted(messages.size() - 1);
        rvMessages.scrollToPosition(messages.size() - 1);
    }

    private void setLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnSend.setEnabled(!isLoading);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sessionStartTime = System.currentTimeMillis();
    }

    @Override
    protected void onPause() {
        super.onPause();
        long sessionDuration = (System.currentTimeMillis() - sessionStartTime) / 1000;
        String userId = getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE)
                .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        if (userId != null) {
            db.updateTime(userId, (int) sessionDuration);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gemini != null) gemini.shutdown();
        if (db != null) db.close();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (speechRecognizer != null) speechRecognizer.destroy();
    }
}
