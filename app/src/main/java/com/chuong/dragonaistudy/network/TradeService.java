package com.chuong.dragonaistudy.network;

import com.chuong.dragonaistudy.model.TradeOffer;
import com.chuong.dragonaistudy.model.UserInventory;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.List;

public class TradeService {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface TradeCallback {
        void onSuccess();
        void onError(String message);
    }

    /**
     * Thực hiện giao dịch P2P an toàn.
     * Hoán đổi Thẻ A (User 1) và Thẻ B (User 2) trong 1 Transaction duy nhất.
     */
    public void executeDirectTrade(TradeOffer offer, TradeCallback callback) {
        db.runTransaction(transaction -> {
            DocumentReference senderInvRef = db.collection("inventories").document(offer.getSenderId());
            DocumentReference receiverInvRef = db.collection("inventories").document(offer.getReceiverId());
            DocumentReference tradeRef = db.collection("direct_trades").document(offer.getTradeId());

            DocumentSnapshot senderInvSnap = transaction.get(senderInvRef);
            DocumentSnapshot receiverInvSnap = transaction.get(receiverInvRef);
            DocumentSnapshot tradeSnap = transaction.get(tradeRef);

            // 1. Kiểm tra trạng thái Trade
            if (!TradeOffer.Status.PENDING.name().equals(tradeSnap.getString("status"))) {
                throw new RuntimeException("Giao dịch này không còn khả dụng.");
            }

            UserInventory senderInv = senderInvSnap.toObject(UserInventory.class);
            UserInventory receiverInv = receiverInvSnap.toObject(UserInventory.class);

            if (senderInv == null || receiverInv == null) {
                throw new RuntimeException("Không tìm thấy kho đồ của người dùng.");
            }

            // 2. Kiểm tra quyền sở hữu Card A (Sender)
            UserInventory.CardInstance senderCard = findCardInstance(senderInv, offer.getSenderOfferedCardInstanceId());
            if (senderCard == null || senderCard.isLocked()) {
                throw new RuntimeException("Người gửi không sở hữu thẻ bài này hoặc thẻ đang bị khóa.");
            }

            // 3. Kiểm tra quyền sở hữu Card B (Receiver)
            UserInventory.CardInstance receiverCard = findCardInstance(receiverInv, offer.getReceiverRequestedCardInstanceId());
            if (receiverCard == null || receiverCard.isLocked()) {
                throw new RuntimeException("Người nhận không sở hữu thẻ bài này hoặc thẻ đang bị khóa.");
            }

            // 4. Thực hiện hoán đổi (Atomic Swap)
            // Xóa khỏi kho đồ cũ
            transaction.update(senderInvRef, "ownedCards", FieldValue.arrayRemove(senderCard));
            transaction.update(receiverInvRef, "ownedCards", FieldValue.arrayRemove(receiverCard));

            // Thêm vào kho đồ mới
            transaction.update(senderInvRef, "ownedCards", FieldValue.arrayUnion(receiverCard));
            transaction.update(receiverInvRef, "ownedCards", FieldValue.arrayUnion(senderCard));

            // 5. Cập nhật trạng thái Trade
            transaction.update(tradeRef, "status", TradeOffer.Status.ACCEPTED.name());

            return null;
        }).addOnSuccessListener(aVoid -> callback.onSuccess())
          .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    private UserInventory.CardInstance findCardInstance(UserInventory inventory, String instanceId) {
        if (inventory.getOwnedCards() == null) return null;
        for (UserInventory.CardInstance instance : inventory.getOwnedCards()) {
            if (instance.getInstanceId().equals(instanceId)) {
                return instance;
            }
        }
        return null;
    }
}
