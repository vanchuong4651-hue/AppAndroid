package com.chuong.dragonaistudy.network;

import android.util.Log;
import com.chuong.dragonaistudy.BuildConfig;
import com.chuong.dragonaistudy.model.StudyBlock;
import com.chuong.dragonaistudy.model.StudyBlockType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GeminiResponseParser implements AIResponseMapper {
    private static final String TAG = "GeminiResponseParser";

    @Override
    public List<StudyBlock> parseResponse(String rawResponse) {
        List<StudyBlock> blocks = new ArrayList<>();
        if (rawResponse == null || rawResponse.isEmpty()) return blocks;

        if (BuildConfig.DEBUG) Log.d(TAG, "Parsing AI Response: " + rawResponse);

        try {
            String json = extractJson(rawResponse);
            
            if (json == null) {
                blocks.add(createSafeTextBlock(rawResponse));
                return blocks;
            }

            JSONArray array;
            if (json.startsWith("{")) {
                JSONObject root = new JSONObject(json);
                array = root.optJSONArray("blocks");
                if (array == null) {
                    blocks.add(createSafeTextBlock(rawResponse));
                    return blocks;
                }
            } else {
                array = new JSONArray(json);
            }

            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                StudyBlockType type = parseType(obj.optString("type", "TEXT"));
                String content = obj.optString("content", "");
                
                StudyBlock block = new StudyBlock(type, content);
                JSONObject metaObj = obj.optJSONObject("metadata");
                if (metaObj != null) {
                    block.setMetadata((Map<String, Object>) convertJsonToMap(metaObj));
                }
                blocks.add(block);
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) Log.e(TAG, "JSON Parsing failed, falling back to clean text", e);
            blocks.clear();
            blocks.add(createSafeTextBlock(rawResponse));
        }
        return blocks;
    }

    /**
     * Serializes a list of blocks into a clean JSON string for database persistence.
     * This avoids storing AI leader text or malformed JSON artifacts.
     */
    public String serializeBlocks(List<StudyBlock> blocks) {
        try {
            JSONArray array = new JSONArray();
            for (StudyBlock b : blocks) {
                JSONObject obj = new JSONObject();
                obj.put("type", b.getType().name());
                obj.put("content", b.getContent());
                if (b.getMetadata() != null) {
                    obj.put("metadata", new JSONObject(b.getMetadata()));
                }
                array.put(obj);
            }
            JSONObject root = new JSONObject();
            root.put("blocks", array);
            return root.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private String extractJson(String input) {
        int firstBrace = input.indexOf('{');
        int firstBracket = input.indexOf('[');
        
        int start = -1;
        if (firstBrace != -1 && (firstBracket == -1 || firstBrace < firstBracket)) start = firstBrace;
        else if (firstBracket != -1) start = firstBracket;
        
        if (start == -1) return null;
        
        int lastBrace = input.lastIndexOf('}');
        int lastBracket = input.lastIndexOf(']');
        int end = Math.max(lastBrace, lastBracket);
        
        if (end <= start) return null;
        
        return input.substring(start, end + 1);
    }

    private StudyBlockType parseType(String typeStr) {
        try {
            return StudyBlockType.valueOf(typeStr.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return StudyBlockType.TEXT;
        }
    }

    private StudyBlock createSafeTextBlock(String raw) {
        String extracted = tryExtractContent(raw);
        if (extracted != null) return new StudyBlock(StudyBlockType.TEXT, extracted);
        if (raw.startsWith("{") || raw.startsWith("[")) {
            // Looks like (partial) JSON but we could not extract readable content.
            // Never strip braces/backslashes here — that would destroy LaTeX.
            return new StudyBlock(StudyBlockType.TEXT, "MemeLord AI: Đang soạn câu trả lời...");
        }
        return new StudyBlock(StudyBlockType.TEXT, raw);
    }

    /**
     * Extracts readable text from a (possibly partial/streaming) JSON response.
     * Concatenates every "content" value so LaTeX stays intact and JSON noise is removed.
     */
    public static String tryExtractContent(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        
        StringBuilder result = new StringBuilder();
        String marker = "\"content\":\"";
        int searchIdx = 0;

        while (true) {
            int start = raw.indexOf(marker, searchIdx);
            if (start == -1) break;
            
            start += marker.length();
            boolean escaped = false;
            
            for (int i = start; i < raw.length(); i++) {
                char c = raw.charAt(i);
                if (escaped) {
                    switch (c) {
                        case 'n': result.append('\n'); break;
                        case 't': result.append('\t'); break;
                        case '\"': result.append('\"'); break;
                        case '\\': result.append('\\'); break;
                        case 'u':
                            if (i + 4 < raw.length()) {
                                try {
                                    String hex = raw.substring(i + 1, i + 5);
                                    result.append((char) Integer.parseInt(hex, 16));
                                    i += 4;
                                } catch (Exception e) {
                                    result.append("\\u");
                                }
                            } else {
                                result.append("\\u");
                            }
                            break;
                        default: result.append('\\').append(c); break;
                    }
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '\"') {
                    searchIdx = i + 1;
                    break;
                } else {
                    result.append(c);
                }
                
                if (i == raw.length() - 1) searchIdx = raw.length();
            }
        }
        
        String output = result.toString().trim();
        return output.isEmpty() ? null : output;
    }

    private Object convertJsonToMap(Object json) throws Exception {
        if (json instanceof JSONObject) {
            Map<String, Object> map = new HashMap<>();
            JSONObject obj = (JSONObject) json;
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                map.put(key, convertJsonToMap(obj.get(key)));
            }
            return map;
        } else if (json instanceof JSONArray) {
            List<Object> list = new ArrayList<>();
            JSONArray array = (JSONArray) json;
            for (int i = 0; i < array.length(); i++) {
                list.add(convertJsonToMap(array.get(i)));
            }
            return list;
        }
        return json;
    }
}
