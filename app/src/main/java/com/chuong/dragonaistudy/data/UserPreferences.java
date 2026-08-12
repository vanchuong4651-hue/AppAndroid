package com.chuong.dragonaistudy.data;
import android.content.Context;
import android.content.SharedPreferences;
import com.chuong.dragonaistudy.utils.Constants;
import com.chuong.dragonaistudy.utils.EncryptionUtils;

public class UserPreferences {
    private final SharedPreferences prefs;
    public UserPreferences(Context c) {
        prefs = c.getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, Context.MODE_PRIVATE);
    }
    public String level() { return EncryptionUtils.decrypt(prefs.getString("level", "THPT")); }
    public String style() { return EncryptionUtils.decrypt(prefs.getString("style", "Từng bước")); }
    public String subjects() { return EncryptionUtils.decrypt(prefs.getString("subjects", "")); }
    
    public String aiMode() { return prefs.getString("ai_mode", "Balanced"); }
    
    public String getAiModelName() {
        String mode = aiMode();
        switch (mode) {
            case "Fast": 
                return Constants.MODEL_3_5_LITE;
            case "Smart": 
                return Constants.MODEL_3_6;
            default: 
                return Constants.MODEL_3_5;
        }
    }

    public void save(String level, String style) {
        prefs.edit()
                .putString("level", EncryptionUtils.encrypt(level))
                .putString("style", EncryptionUtils.encrypt(style))
                .apply();
    }

    public void saveWithSubjects(String level, String style, String subjects) {
        prefs.edit()
                .putString("level", EncryptionUtils.encrypt(level))
                .putString("style", EncryptionUtils.encrypt(style))
                .putString("subjects", EncryptionUtils.encrypt(subjects))
                .apply();
    }

    public void saveAiMode(String mode) {
        prefs.edit().putString("ai_mode", mode).apply();
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
