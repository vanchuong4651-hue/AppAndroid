package com.chuong.dragonaistudy.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.chuong.dragonaistudy.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GeminiService {
    private static final String TAG = "GeminiService";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public void ask(String question, String level, String style, String subjects, String modelId, String imageBase64, List<com.chuong.dragonaistudy.model.ChatMessage> history, com.chuong.dragonaistudy.interfaces.GeminiCallback cb) {
        askInternal(question, level, style, subjects, modelId, imageBase64, history, false, cb);
    }

    public void generateQuiz(String level, String subjects, String topic, String modelId, List<com.chuong.dragonaistudy.model.ChatMessage> history, com.chuong.dragonaistudy.interfaces.GeminiCallback cb) {
        String topicPrompt = (topic != null && !topic.isEmpty()) ? " về chủ đề '" + topic + "'" : "";
        String prompt = "Dựa trên nội dung học tập vừa qua và yêu cầu" + topicPrompt + ", hãy tạo một bài kiểm tra trắc nghiệm gồm 10 câu hỏi.\n" +
                "QUY TẮC TOÁN HỌC: LUÔN LUÔN bọc mọi công thức hoặc ký hiệu toán học trong dấu $$ ... $$. KHÔNG dùng $ đơn lẻ.\n" +
                "Trả lời DUY NHẤT bằng định dạng JSON sau đây, không kèm văn bản thừa: " +
                "{ \"title\": \"Tiêu đề bài học\", \"questions\": [ { \"text\": \"Câu hỏi?\", \"options\": [\"A\", \"B\", \"C\", \"D\"], \"correct\": 0, \"explanation\": \"Giải thích...\" } ] }";
        
        // Sử dụng model được truyền vào (đồng bộ với Chat)
        askInternal(prompt, level, "Chuyên gia", subjects, modelId, null, history, true, cb);
    }

    private void askInternal(String question, String level, String style, String subjects, String modelId, String imageBase64, List<com.chuong.dragonaistudy.model.ChatMessage> history, boolean isJsonMode, com.chuong.dragonaistudy.interfaces.GeminiCallback cb) {
        executor.execute(() -> {
            try {
                String apiKey = BuildConfig.GEMINI_API_KEY;
                if (apiKey.isEmpty()) {
                    throw new IllegalStateException("Chưa cấu hình GEMINI_API_KEY!");
                }

                // 1. Tạo JSON Body
                JSONObject body = new JSONObject();

                // Cấu hình output JSON
                JSONObject generationConfig = new JSONObject();
                generationConfig.put("response_mime_type", "application/json");
                body.put("generationConfig", generationConfig);

                // System Instruction
                JSONObject systemInstruction = new JSONObject();
                String promptText = isJsonMode ? 
                        "Bạn là máy chủ tạo bài tập chuyên nghiệp. Chỉ trả về JSON. LUÔN LUÔN dùng $$ ... $$ cho toán học." : 
                        systemPrompt(level, style, subjects);
                systemInstruction.put("parts", new JSONArray().put(new JSONObject().put("text", promptText)));
                body.put("system_instruction", systemInstruction);

                JSONArray contents = new JSONArray();

                // Thêm lịch sử trò chuyện (Nếu có)
                if (history != null) {
                    for (com.chuong.dragonaistudy.model.ChatMessage msg : history) {
                        JSONObject historyObj = new JSONObject();
                        historyObj.put("role", msg.getSender() == com.chuong.dragonaistudy.model.ChatMessage.USER ? "user" : "model");
                        
                        JSONArray historyParts = new JSONArray();
                        JSONObject historyTextPart = new JSONObject();
                        historyTextPart.put("text", msg.getText());
                        historyParts.put(historyTextPart);
                        
                        // Lưu ý: Gemini API yêu cầu lịch sử phải xen kẽ User-Model
                        historyObj.put("parts", historyParts);
                        contents.put(historyObj);
                    }
                }

                // Thêm câu hỏi hiện tại
                JSONObject currentObj = new JSONObject();
                currentObj.put("role", "user");
                JSONArray currentParts = new JSONArray();

                // Text part
                JSONObject textPart = new JSONObject();
                textPart.put("text", question);
                currentParts.put(textPart);

                // Image part (Nếu có)
                if (imageBase64 != null && !imageBase64.isEmpty()) {
                    JSONObject imagePart = new JSONObject();
                    JSONObject inlineData = new JSONObject();
                    inlineData.put("mime_type", "image/jpeg");
                    inlineData.put("data", imageBase64);
                    imagePart.put("inline_data", inlineData);
                    currentParts.put(imagePart);
                }

                currentObj.put("parts", currentParts);
                contents.put(currentObj);
                body.put("contents", contents);

                // 2. Kết nối tới endpoint
                // Nếu là JSON mode, không dùng streaming để đảm bảo JSON nguyên vẹn
                String separator = isJsonMode ? "?" : "&";
                String endpoint = isJsonMode ? "generateContent" : "streamGenerateContent?alt=sse";
                String urlWithKey = "https://generativelanguage.googleapis.com/v1beta/models/" + modelId + ":" + endpoint + separator + "key=" + apiKey;
                HttpURLConnection con = (HttpURLConnection) new URL(urlWithKey).openConnection();
                con.setRequestMethod("POST");
                con.setConnectTimeout(30000);
                con.setReadTimeout(120000);
                con.setRequestProperty("Content-Type", "application/json");
                con.setDoOutput(true);

                try (OutputStream os = con.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = con.getResponseCode();
                if (code < 200 || code >= 300) {
                    InputStream stream = con.getErrorStream();
                    throw new IOException(friendlyError(code, readAll(stream)));
                }

                if (isJsonMode) {
                    String response = readAll(con.getInputStream());
                    String jsonResult = parseGeminiResponse(response);
                    main.post(() -> cb.onSuccess(jsonResult));
                } else {
                    // 3. Đọc dữ liệu theo dạng STREAM (SSE)
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        StringBuilder fullAnswer = new StringBuilder();
                        
                        while ((line = reader.readLine()) != null) {
                            if (line.startsWith("data: ")) {
                                String jsonChunk = line.substring(6);
                                String textChunk = parseChunk(jsonChunk);
                                if (textChunk != null && !textChunk.isEmpty()) {
                                    fullAnswer.append(textChunk);
                                    main.post(() -> cb.onUpdate(textChunk));
                                }
                            }
                        }
                        String finalResult = fullAnswer.toString().trim();
                        main.post(() -> cb.onSuccess(finalResult));
                    }
                }

            } catch (Exception e) {
                Log.e(TAG, "Error: ", e);
                main.post(() -> cb.onError(e.getMessage() == null ? "Lỗi không xác định" : e.getMessage()));
            }
        });
    }

    private String parseChunk(String json) {
        try {
            JSONObject root = new JSONObject(json);
            JSONArray candidates = root.optJSONArray("candidates");
            if (candidates != null && candidates.length() > 0) {
                JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                if (content != null) {
                    JSONArray parts = content.optJSONArray("parts");
                    if (parts != null && parts.length() > 0) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < parts.length(); i++) {
                            JSONObject part = parts.getJSONObject(i);
                            if (part.has("text")) sb.append(part.getString("text"));
                            // Lưu ý: Trong streaming thường không trả về thought từng mảnh dễ dàng như text
                        }
                        return sb.toString();
                    }
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private String systemPrompt(String level, String style, String subjects) {
        return "Bạn là MemeLord AI - Gia sư cao cấp. Người học cấp: " + level + ". Chuyên môn: " + subjects + ". Phong cách: " + style + ".\n\n" +
                "QUY TẮC PHẢN HỒI (BẮT BUỘC):\n" +
                "1. Luôn trả về 1 JSON object: { \"blocks\": [ { \"type\": \"...\", \"content\": \"...\", \"metadata\": {} } ] }\n" +
                "2. Các loại block:\n" +
                "   - TEXT: Giải thích cô đọng. Dùng Markdown & LaTeX ($...$).\n" +
                "   - CONCEPT: Định nghĩa { \"title\": \"...\" }\n" +
                "   - MISTAKE: Cảnh báo lỗi { \"title\": \"Lưu ý\" }\n" +
                "   - SOLUTION: Đáp án đúng { \"title\": \"Giải pháp\" }\n" +
                "   - TIP: Mẹo { \"icon\": \"💡\" }\n" +
                "   - QUIZ: Bài tập. Metadata: { \"options\": [], \"correct\": 0, \"explanation\": \"\" }\n" +
                "3. TOÁN HỌC & CÔNG THỨC (QUY TẮC TỐI THƯỢNG):\n" +
                "   - LUÔN LUÔN dùng dấu $$ ... $$ cho MỌI công thức, ký hiệu toán học hoặc biểu thức hóa học.\n" +
                "   - Tuyệt đối KHÔNG dùng dấu $ đơn lẻ.\n" +
                "   - Tuyệt đối KHÔNG đặt công thức dính liền với văn bản in đậm (**) hay in nghiêng (*).\n" +
                "   - Dùng văn bản thường cho năm (1945), ngày tháng (2/9).\n" +
                "   - Không dùng các ký hiệu Unicode (², √).\n" +
                "4. KHÔNG LẶP LẠI: Trình bày súc tích, không lặp lại câu hỏi.";
    }

    private String parseGeminiResponse(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates != null && candidates.length() > 0) {
            JSONObject candidate = candidates.getJSONObject(0);
            JSONObject content = candidate.optJSONObject("content");
            if (content != null) {
                JSONArray parts = content.optJSONArray("parts");
                if (parts != null && parts.length() > 0) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < parts.length(); i++) {
                        JSONObject part = parts.getJSONObject(i);
                        // Đọc cả text thường và thought (nếu là model Thinking)
                        if (part.has("text")) {
                            sb.append(part.getString("text"));
                        } else if (part.has("thought")) {
                            sb.append("\n[💡 Suy nghĩ]:\n").append(part.getString("thought")).append("\n\n");
                        }
                    }
                    String result = sb.toString().trim();
                    if (!result.isEmpty()) return result;
                }
            }
        }
        throw new IOException("Gemini không phản hồi nội dung văn bản phù hợp.");
    }

    private String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return sb.toString();
    }

    private String friendlyError(int code, String raw) {
        switch (code) {
            case 401:
            case 403:
                return "API key không hợp lệ hoặc bị chặn.";
            case 404:
                return "Endpoint hoặc Model không tồn tại (HTTP 404).";
            case 429:
                return "Đã vượt giới hạn Yêu cầu/Phút. Vui lòng thử lại sau.";
            default:
                return "Gemini API lỗi HTTP " + code + ": " + raw;
        }
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}