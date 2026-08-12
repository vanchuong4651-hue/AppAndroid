package com.chuong.dragonaistudy.network;

import com.chuong.dragonaistudy.model.User;
import com.chuong.dragonaistudy.model.UserInventory;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class UserService {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface UserCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    public void syncUserToFirestore(User user, UserCallback callback) {
        if (user == null || user.getId() == null || user.getId().isEmpty()) {
            callback.onError("Thong tin nguoi dung khong hop le.");
            return;
        }

        DocumentReference userRef = db.collection("users").document(user.getId());

        userRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                if (document != null && document.exists()) {
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("email", user.getEmail());
                    updates.put("fullName", user.getFullName());
                    updates.put("level", user.getLevel());
                    updates.put("style", user.getStyle());
                    updates.put("subjects", user.getSubjects());

                    userRef.update(updates).addOnSuccessListener(aVoid -> {
                        User remoteUser = document.toObject(User.class);
                        if (remoteUser == null) {
                            remoteUser = user;
                        } else {
                            remoteUser.setEmail(user.getEmail());
                            remoteUser.setFullName(user.getFullName());
                            remoteUser.setLevel(user.getLevel());
                            remoteUser.setStyle(user.getStyle());
                            remoteUser.setSubjects(user.getSubjects());
                        }
                        callback.onSuccess(remoteUser);
                    }).addOnFailureListener(e -> callback.onError(e.getMessage()));
                } else {
                    user.setDragonTokens(50);
                    userRef.set(user).addOnSuccessListener(aVoid -> {
                        db.collection("inventories").document(user.getId())
                                .set(new UserInventory(user.getId()))
                                .addOnSuccessListener(aVoid2 -> callback.onSuccess(user))
                                .addOnFailureListener(e -> callback.onError("Loi tao kho do: " + e.getMessage()));
                    }).addOnFailureListener(e -> callback.onError(e.getMessage()));
                }
            } else {
                Exception e = task.getException();
                callback.onError(e != null ? e.getMessage() : "Khong the dong bo nguoi dung.");
            }
        });
    }

    public com.google.android.gms.tasks.Task<Void> addTokens(String userId, long amount) {
        return db.collection("users").document(userId)
                .update("dragonTokens", FieldValue.increment(amount));
    }

    public com.google.android.gms.tasks.Task<Void> claimWelcomeGift(String userId, long amount) {
        DocumentReference userRef = db.collection("users").document(userId);
        return db.runTransaction(transaction -> {
            DocumentSnapshot userSnap = transaction.get(userRef);
            if (!userSnap.exists()) {
                throw new RuntimeException("Tai khoan chua duoc dong bo.");
            }
            Boolean claimed = userSnap.getBoolean("welcomeGiftClaimed");
            if (Boolean.TRUE.equals(claimed)) {
                throw new RuntimeException("Ban da nhan qua tan thu roi.");
            }
            transaction.update(userRef,
                    "dragonTokens", FieldValue.increment(amount),
                    "welcomeGiftClaimed", true);
            return null;
        });
    }
}
