package com.chuong.dragonaistudy.network;

import com.chuong.dragonaistudy.model.Card;
import com.chuong.dragonaistudy.model.UserInventory;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

public class GachaEngine {

    private static final int GACHA_COST = 10;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface GachaCallback {
        void onSuccess(Card card);
        void onError(String message);
    }

    /**
     * Thực hiện quay Gacha: Trừ token, tính tỷ lệ, và thêm card vào Inventory trong 1 Transaction.
     */
    public void rollGacha(String userId, GachaCallback callback) {
        db.runTransaction(transaction -> {
            DocumentReference userRef = db.collection("users").document(userId);
            DocumentReference inventoryRef = db.collection("inventories").document(userId);
            
            DocumentSnapshot userSnap = transaction.get(userRef);
            DocumentSnapshot inventorySnap = transaction.get(inventoryRef);
            
            if (!userSnap.exists()) {
                throw new RuntimeException("Tài khoản chưa được đồng bộ. Vui lòng quay lại Sảnh và thử lại!");
            }

            // 1. Kiểm tra Token
            long currentTokens = userSnap.getLong("dragonTokens") != null ? userSnap.getLong("dragonTokens") : 0;
            if (currentTokens < GACHA_COST) {
                throw new RuntimeException("Bạn không đủ Meme XP để quay Meme Gacha!");
            }

            // 2. Thuật toán Random có trọng số
            Card.Rarity rolledRarity = calculateWeightedRarity();
            
            // 3. Lấy ngẫu nhiên 1 Card từ Pool có độ hiếm tương ứng
            Task<QuerySnapshot> cardTask = db.collection("cards")
                    .whereEqualTo("rarity", rolledRarity.name())
                    .get();
            
            QuerySnapshot cardSnaps;
            try {
                cardSnaps = Tasks.await(cardTask);
            } catch (ExecutionException | InterruptedException e) {
                throw new RuntimeException("Lỗi khi truy vấn thẻ bài: " + e.getMessage());
            }

            if (cardSnaps.isEmpty()) {
                throw new RuntimeException("Không tìm thấy thẻ bài thuộc độ hiếm " + rolledRarity.getDisplayName());
            }
            
            List<Card> pool = cardSnaps.toObjects(Card.class);
            Card wonCard = pool.get(new Random().nextInt(pool.size()));

            // 4. Cập nhật Token & Inventory
            transaction.update(userRef, "dragonTokens", currentTokens - GACHA_COST);
            
            UserInventory.CardInstance newInstance = new UserInventory.CardInstance(
                    UUID.randomUUID().toString(),
                    wonCard.getCardId()
            );
            
            if (inventorySnap.exists()) {
                transaction.update(inventoryRef, "ownedCards", com.google.firebase.firestore.FieldValue.arrayUnion(newInstance));
            } else {
                UserInventory newInv = new UserInventory(userId);
                newInv.getOwnedCards().add(newInstance);
                transaction.set(inventoryRef, newInv);
            }

            return wonCard;
        }).addOnSuccessListener(callback::onSuccess)
          .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    private Card.Rarity calculateWeightedRarity() {
        double roll = new Random().nextDouble(); // 0.0 to 1.0
        
        if (roll < 0.60) return Card.Rarity.COMMON;
        if (roll < 0.85) return Card.Rarity.UNCOMMON;
        if (roll < 0.95) return Card.Rarity.RARE;
        if (roll < 0.99) return Card.Rarity.EPIC;
        if (roll < 0.999) return Card.Rarity.LEGENDARY;
        return Card.Rarity.MYTHIC;
    }
}
