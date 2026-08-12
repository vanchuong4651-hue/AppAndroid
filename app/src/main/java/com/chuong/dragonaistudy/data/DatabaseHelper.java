package com.chuong.dragonaistudy.data;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;
import com.chuong.dragonaistudy.model.ChatMessage;
import com.chuong.dragonaistudy.model.User;
import com.chuong.dragonaistudy.model.Statistic;
import com.chuong.dragonaistudy.utils.EncryptionUtils;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB = "ai_mentor.db";
    private static final int VERSION = 6;

    public DatabaseHelper(Context c) { super(c, DB, null, VERSION); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "text TEXT NOT NULL, sender INTEGER NOT NULL," +
                "created_at INTEGER NOT NULL, user_id TEXT, image_data TEXT, is_bookmarked INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE users (" +
                "id TEXT PRIMARY KEY," +
                "email TEXT, full_name TEXT," +
                "level TEXT, style TEXT)");

        db.execSQL("CREATE TABLE user_subjects (" +
                "user_id TEXT, subject_name TEXT," +
                "PRIMARY KEY (user_id, subject_name))");

        db.execSQL("CREATE TABLE bookmarks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id TEXT, text TEXT NOT NULL," +
                "sender INTEGER, created_at INTEGER," +
                "next_review INTEGER DEFAULT 0," +
                "review_interval INTEGER DEFAULT 0," +
                "ease_factor REAL DEFAULT 2.5)");

        db.execSQL("CREATE TABLE statistics (" +
                "user_id TEXT PRIMARY KEY," +
                "total_questions INTEGER DEFAULT 0," +
                "total_time INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE quiz_results (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id TEXT, correct_count INTEGER, total_count INTEGER, created_at INTEGER)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        if (oldV < 2) {
            db.execSQL("ALTER TABLE messages ADD COLUMN user_id TEXT");
            db.execSQL("CREATE TABLE IF NOT EXISTS users (id TEXT PRIMARY KEY, email TEXT, full_name TEXT, level TEXT, style TEXT)");
            db.execSQL("CREATE TABLE IF NOT EXISTS user_subjects (user_id TEXT, subject_name TEXT, PRIMARY KEY (user_id, subject_name))");
            db.execSQL("CREATE TABLE IF NOT EXISTS bookmarks (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id TEXT, text TEXT NOT NULL, sender INTEGER, created_at INTEGER)");
            db.execSQL("CREATE TABLE IF NOT EXISTS statistics (user_id TEXT PRIMARY KEY, total_questions INTEGER DEFAULT 0, total_time INTEGER DEFAULT 0)");
        }
        if (oldV < 3) db.execSQL("ALTER TABLE messages ADD COLUMN image_data TEXT");
        if (oldV < 4) db.execSQL("ALTER TABLE messages ADD COLUMN is_bookmarked INTEGER DEFAULT 0");
        if (oldV < 5) db.execSQL("CREATE TABLE IF NOT EXISTS quiz_results (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id TEXT, correct_count INTEGER, total_count INTEGER, created_at INTEGER)");
        if (oldV < 6) {
            db.execSQL("ALTER TABLE bookmarks ADD COLUMN next_review INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE bookmarks ADD COLUMN review_interval INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE bookmarks ADD COLUMN ease_factor REAL DEFAULT 2.5");
        }
    }

    public void saveUser(User user) {
        ContentValues v = new ContentValues();
        v.put("id", user.getId());
        v.put("email", EncryptionUtils.encrypt(user.getEmail()));
        v.put("full_name", EncryptionUtils.encrypt(user.getFullName()));
        v.put("level", user.getLevel());
        v.put("style", user.getStyle());
        
        getWritableDatabase().insertWithOnConflict("users", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        
        if (user.getSubjects() != null) {
            getWritableDatabase().delete("user_subjects", "user_id=?", new String[]{user.getId()});
            for (String sub : user.getSubjects()) {
                ContentValues sv = new ContentValues();
                sv.put("user_id", user.getId());
                sv.put("subject_name", sub);
                getWritableDatabase().insert("user_subjects", null, sv);
            }
        }
    }

    public User getUser(String id) {
        try (Cursor c = getReadableDatabase().query("users", null, "id=?", new String[]{id}, null, null, null)) {
            if (c.moveToFirst()) {
                User u = new User(id, 
                    EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("email"))), 
                    EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("full_name"))));
                u.setLevel(c.getString(c.getColumnIndexOrThrow("level")));
                u.setStyle(c.getString(c.getColumnIndexOrThrow("style")));
                
                List<String> subs = new ArrayList<>();
                try (Cursor sc = getReadableDatabase().query("user_subjects", new String[]{"subject_name"}, "user_id=?", new String[]{id}, null, null, null)) {
                    while (sc.moveToNext()) subs.add(sc.getString(0));
                }
                u.setSubjects(subs);
                return u;
            }
        }
        return null;
    }

    public long insert(ChatMessage m) {
        ContentValues v = new ContentValues();
        v.put("text", EncryptionUtils.encrypt(m.getText()));
        v.put("sender", m.getSender());
        v.put("created_at", m.getCreatedAt());
        v.put("user_id", m.getUserId());
        v.put("image_data", EncryptionUtils.encrypt(m.getImageBase64()));
        v.put("is_bookmarked", m.isBookmarked() ? 1 : 0);
        
        if (m.getSender() == ChatMessage.USER && m.getUserId() != null) {
            updateStatsCount(m.getUserId());
        }
        
        long id = getWritableDatabase().insert("messages", null, v);
        m.setId(id);
        return id;
    }

    public void updateBookmark(ChatMessage m, boolean isBookmarked) {
        ContentValues v = new ContentValues();
        v.put("is_bookmarked", isBookmarked ? 1 : 0);
        getWritableDatabase().update("messages", v, "id=?", new String[]{String.valueOf(m.getId())});

        if (isBookmarked) {
            ContentValues bv = new ContentValues();
            bv.put("user_id", m.getUserId());
            bv.put("text", EncryptionUtils.encrypt(m.getText()));
            bv.put("sender", m.getSender());
            bv.put("created_at", m.getCreatedAt());
            bv.put("next_review", System.currentTimeMillis() + 86400000L); // Review in 1 day by default
            bv.put("review_interval", 1);
            bv.put("ease_factor", 2.5);
            getWritableDatabase().insert("bookmarks", null, bv);
        } else {
            // Remove from the bookmarks table to avoid duplicates on re-bookmark
            getWritableDatabase().delete("bookmarks",
                    "user_id=? AND text=? AND sender=?",
                    new String[]{m.getUserId(), EncryptionUtils.encrypt(m.getText()), String.valueOf(m.getSender())});
        }
    }

    public List<ChatMessage> getDueReviews(String userId) {
        List<ChatMessage> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        try (Cursor c = getReadableDatabase().query("bookmarks", null, "user_id=? AND next_review <= ?", 
                new String[]{userId, String.valueOf(now)}, null, null, "next_review ASC")) {
            while (c.moveToNext()) {
                ChatMessage m = new ChatMessage(
                    EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("text"))),
                    c.getInt(c.getColumnIndexOrThrow("sender")),
                    c.getString(c.getColumnIndexOrThrow("user_id")));
                m.setId(c.getLong(c.getColumnIndexOrThrow("id"))); // This is the bookmark ID
                m.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                out.add(m);
            }
        }
        return out;
    }

    public void updateSRS(long bookmarkId, int interval, double easeFactor, long nextReview) {
        ContentValues v = new ContentValues();
        v.put("review_interval", interval);
        v.put("ease_factor", easeFactor);
        v.put("next_review", nextReview);
        getWritableDatabase().update("bookmarks", v, "id=?", new String[]{String.valueOf(bookmarkId)});
    }

    public List<ChatMessage> getAll(String userId) {
        List<ChatMessage> out = new ArrayList<>();
        String selection = (userId == null) ? null : "user_id=?";
        String[] selectionArgs = (userId == null) ? null : new String[]{userId};
        
        try (Cursor c = getReadableDatabase().query("messages",
                null, selection, selectionArgs, null, null, "created_at ASC")) {
            while (c.moveToNext()) {
                ChatMessage m = new ChatMessage(
                    EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("text"))),
                    c.getInt(c.getColumnIndexOrThrow("sender")),
                    c.getString(c.getColumnIndexOrThrow("user_id")));
                m.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                m.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                m.setImageBase64(EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("image_data"))));
                m.setBookmarked(c.getInt(c.getColumnIndexOrThrow("is_bookmarked")) == 1);
                out.add(m);
            }
        }
        return out;
    }

    public List<ChatMessage> getBookmarks(String userId) {
        List<ChatMessage> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("messages", null, "user_id=? AND is_bookmarked=1", new String[]{userId}, null, null, "created_at DESC")) {
            while (c.moveToNext()) {
                ChatMessage m = new ChatMessage(
                    EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("text"))),
                    c.getInt(c.getColumnIndexOrThrow("sender")),
                    c.getString(c.getColumnIndexOrThrow("user_id")));
                m.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                m.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                m.setImageBase64(EncryptionUtils.decrypt(c.getString(c.getColumnIndexOrThrow("image_data"))));
                m.setBookmarked(true);
                out.add(m);
            }
        }
        return out;
    }



    public void clearUserData(String userId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("messages", "user_id=?", new String[]{userId});
        db.delete("bookmarks", "user_id=?", new String[]{userId});
        db.delete("statistics", "user_id=?", new String[]{userId});
        db.delete("quiz_results", "user_id=?", new String[]{userId});
        db.delete("user_subjects", "user_id=?", new String[]{userId});
        db.delete("users", "id=?", new String[]{userId});
    }

    public void migrateUserId(String oldUserId, String newUserId) {
        if (oldUserId == null || newUserId == null || Objects.equals(oldUserId, newUserId)) return;

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues userValues = new ContentValues();
            userValues.put("id", newUserId);
            db.update("users", userValues, "id=?", new String[]{oldUserId});

            ContentValues ownerValues = new ContentValues();
            ownerValues.put("user_id", newUserId);
            db.update("messages", ownerValues, "user_id=?", new String[]{oldUserId});
            db.update("bookmarks", ownerValues, "user_id=?", new String[]{oldUserId});
            db.update("statistics", ownerValues, "user_id=?", new String[]{oldUserId});
            db.update("quiz_results", ownerValues, "user_id=?", new String[]{oldUserId});
            db.update("user_subjects", ownerValues, "user_id=?", new String[]{oldUserId});

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void updateStatsCount(String userId) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT OR IGNORE INTO statistics (user_id, total_questions, total_time) VALUES (?, 0, 0)", new Object[]{userId});
        db.execSQL("UPDATE statistics SET total_questions = total_questions + 1 WHERE user_id = ?", new Object[]{userId});
    }

    public void updateTime(String userId, int seconds) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT OR IGNORE INTO statistics (user_id, total_questions, total_time) VALUES (?, 0, 0)", new Object[]{userId});
        db.execSQL("UPDATE statistics SET total_time = total_time + ? WHERE user_id = ?", new Object[]{seconds, userId});
    }

    public Statistic getDashboardStats(String userId) {
        Statistic stat = new Statistic();
        stat.setUserId(userId);
        SQLiteDatabase db = getReadableDatabase();
        
        try (Cursor c = db.query("statistics", null, "user_id=?", new String[]{userId}, null, null, null)) {
            if (c.moveToFirst()) {
                stat.setTotalQuestions(c.getInt(c.getColumnIndexOrThrow("total_questions")));
                stat.setTotalTime(c.getInt(c.getColumnIndexOrThrow("total_time")));
            }
        }

        try (Cursor c = db.rawQuery("SELECT SUM(correct_count), SUM(total_count) FROM quiz_results WHERE user_id=?", new String[]{userId})) {
            if (c.moveToFirst()) {
                int correct = c.getInt(0);
                int total = c.getInt(1);
                stat.setAverageAccuracy(total > 0 ? (double) correct / total * 100 : 0);
            }
        }
        stat.setTopSubject(getMostActiveSubject(userId));
        return stat;
    }

    public void saveQuizResult(String userId, int correct, int total) {
        ContentValues v = new ContentValues();
        v.put("user_id", userId);
        v.put("correct_count", correct);
        v.put("total_count", total);
        v.put("created_at", System.currentTimeMillis());
        getWritableDatabase().insert("quiz_results", null, v);
    }

    private String getMostActiveSubject(String userId) {
        User u = getUser(userId);
        if (u != null && u.getSubjects() != null && !u.getSubjects().isEmpty()) {
            return u.getSubjects().get(0);
        }
        return "Tổng quát";
    }
}
