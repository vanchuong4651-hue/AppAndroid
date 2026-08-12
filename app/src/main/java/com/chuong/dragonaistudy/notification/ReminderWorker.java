package com.chuong.dragonaistudy.notification;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.model.Statistic;
import java.util.Random;

public class ReminderWorker extends Worker {

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        DatabaseHelper db = new DatabaseHelper(context);
        
        String userId = context.getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, Context.MODE_PRIVATE)
                .getString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, null);
        
        if (userId == null) return Result.success();

        Statistic stats = db.getDashboardStats(userId);
        
        // 1. Cảnh báo nếu tỷ lệ chính xác thấp
        if (stats.getTotalQuestions() > 5 && stats.getAverageAccuracy() < 60) {
            NotificationHelper.showNotification(context, 1, 
                    "Cố gắng lên nào!", 
                    "Tỷ lệ chính xác của bạn đang ở mức " + String.format("%.1f%%", stats.getAverageAccuracy()) + ". Hãy ôn lại bài cùng MemeLord AI nhé!");
            return Result.success();
        }

        // 2. Nhắc ôn lại bài nếu có bookmark
        if (!db.getBookmarks(userId).isEmpty()) {
            NotificationHelper.showNotification(context, 2, 
                    "Ôn tập kiến thức", 
                    "Bạn có những câu hỏi đã lưu lại. Đừng quên dành 5 phút ôn lại chúng nhé!");
            return Result.success();
        }

        // 3. Tin nhắn tạo động lực ngẫu nhiên
        String[] motivations = {
                "Học tập là một hành trình dài, hãy kiên trì nhé!",
                "MemeLord AI luôn ở đây để hỗ trợ bạn mỗi ngày.",
                "Mỗi ngày một chút kiến thức sẽ tạo nên sự khác biệt lớn.",
                "Bạn đang làm rất tốt, tiếp tục phát huy nhé!"
        };
        String randomMsg = motivations[new Random().nextInt(motivations.length)];
        NotificationHelper.showNotification(context, 3, "Lời chúc từ MemeLord AI", randomMsg);

        return Result.success();
    }
}
