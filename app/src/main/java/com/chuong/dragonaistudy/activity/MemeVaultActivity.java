package com.chuong.dragonaistudy.activity;

import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.adapter.MemeVaultAdapter;
import com.chuong.dragonaistudy.model.Card;
import com.chuong.dragonaistudy.model.UserInventory;
import com.chuong.dragonaistudy.model.VaultItem;
import com.chuong.dragonaistudy.network.UserService;
import com.chuong.dragonaistudy.utils.Constants;
import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MemeVaultActivity extends BaseActivity {

    private MemeVaultAdapter adapter;
    private final List<VaultItem> fullList = new ArrayList<>();
    private final List<VaultItem> displayList = new ArrayList<>();
    private final Set<Card.Rarity> selectedFilters = new HashSet<>();
    
    private String currentUserId;
    private boolean isSortHighToLow = true;
    private View btnClaimGift;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meme_vault);

        currentUserId = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
                .getString(Constants.KEY_USER_ID, null);
        if (currentUserId == null || currentUserId.isEmpty()) {
            Toast.makeText(this, "Vui long dang nhap lai.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize filters
        Collections.addAll(selectedFilters, Card.Rarity.values());

        initHeaderButtons();
        setupRecyclerView();

        btnClaimGift = findViewById(R.id.btnClaimGift);
        
        loadGiftState();

        btnClaimGift.setOnClickListener(v -> claimGift());

        loadUserInventory();
    }

    private void initHeaderButtons() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        ImageButton btnSort = findViewById(R.id.btnSort);
        btnSort.setOnClickListener(v -> {
            isSortHighToLow = !isSortHighToLow;
            applyLogic();
        });
        ImageButton btnFilter = findViewById(R.id.btnFilter);
        btnFilter.setOnClickListener(v -> showFilterDialog());
    }

    private void setupRecyclerView() {
        RecyclerView rvMemeVault = findViewById(R.id.rvMemeVault);
        if (rvMemeVault != null) {
            rvMemeVault.setLayoutManager(new GridLayoutManager(this, 2));
            adapter = new MemeVaultAdapter(displayList, this::showCardDetail);
            rvMemeVault.setAdapter(adapter);
        }
    }

    private void showFilterDialog() {
        Card.Rarity[] allRarities = Card.Rarity.values();
        String[] items = new String[allRarities.length];
        boolean[] checkedItems = new boolean[allRarities.length];
        for (int i = 0; i < allRarities.length; i++) {
            items[i] = allRarities[i].getDisplayName();
            checkedItems[i] = selectedFilters.contains(allRarities[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle("Lọc theo độ hiếm")
                .setMultiChoiceItems(items, checkedItems, (dialog, which, isChecked) -> {
                    if (isChecked) selectedFilters.add(allRarities[which]);
                    else selectedFilters.remove(allRarities[which]);
                })
                .setPositiveButton("Áp dụng", (dialog, which) -> applyLogic())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void loadGiftState() {
        FirebaseFirestore.getInstance()
                .collection("users").document(currentUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    Boolean claimed = documentSnapshot.getBoolean("welcomeGiftClaimed");
                    btnClaimGift.setVisibility(java.util.Objects.equals(claimed, true) ? View.GONE : View.VISIBLE);
                    btnClaimGift.setEnabled(true);
                })
                .addOnFailureListener(e -> btnClaimGift.setEnabled(true));
    }

    private void claimGift() {
        btnClaimGift.setEnabled(false);
        UserService userService = new UserService();
        userService.claimWelcomeGift(currentUserId, 2000).addOnSuccessListener(aVoid -> {
            Toast.makeText(this, "Chúc mừng! Bạn nhận được 2000 Điểm Tri Thức 🪙", Toast.LENGTH_LONG).show();
            btnClaimGift.setVisibility(View.GONE);
            loadUserInventory(); // Refresh view
        }).addOnFailureListener(e -> {
            btnClaimGift.setEnabled(true);
            Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void loadUserInventory() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("inventories").document(currentUserId)
                .get().addOnSuccessListener(documentSnapshot -> {
                    UserInventory inventory = documentSnapshot.toObject(UserInventory.class);
                    if (inventory != null && inventory.getOwnedCards() != null && !inventory.getOwnedCards().isEmpty()) {
                        fetchCardDetails(inventory.getOwnedCards());
                    } else {
                        fullList.clear();
                        displayList.clear();
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void fetchCardDetails(List<UserInventory.CardInstance> instances) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Integer> cardCounts = new HashMap<>();
        for (UserInventory.CardInstance instance : instances) {
            String id = instance.getCardId();
            cardCounts.put(id, cardCounts.getOrDefault(id, 0) + 1);
        }

        List<String> uniqueIds = new ArrayList<>(cardCounts.keySet());
        List<Card> loadedCards = new ArrayList<>();
        final int[] responseCount = {0};
        
        if (uniqueIds.isEmpty()) {
            processData(loadedCards, cardCounts);
            return;
        }

        for (String cardId : uniqueIds) {
            db.collection("cards").document(cardId)
                    .get().addOnCompleteListener(task -> {
                        responseCount[0]++;
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            Card card = task.getResult().toObject(Card.class);
                            if (card != null) loadedCards.add(card);
                        }
                        if (responseCount[0] == uniqueIds.size()) {
                            processData(loadedCards, cardCounts);
                        }
                    });
        }
    }

    private void processData(List<Card> loadedCards, Map<String, Integer> cardCounts) {
        fullList.clear();
        for (Card card : loadedCards) {
            fullList.add(new VaultItem(card, cardCounts.getOrDefault(card.getCardId(), 1)));
        }
        applyLogic();
    }

    private void applyLogic() {
        displayList.clear();
        for (VaultItem item : fullList) {
            if (selectedFilters.contains(item.getCard().getRarityEnum())) {
                displayList.add(item);
            }
        }
        displayList.sort((o1, o2) -> {
            int r1 = o1.getCard().getRarityEnum().ordinal();
            int r2 = o2.getCard().getRarityEnum().ordinal();
            return isSortHighToLow ? Integer.compare(r2, r1) : Integer.compare(r1, r2);
        });
        adapter.notifyDataSetChanged();
    }

    private void showCardDetail(Card card) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_card_details, null);
        com.google.android.material.bottomsheet.BottomSheetDialog dialog = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        dialog.setContentView(dialogView);

        android.widget.ImageView ivImage = dialogView.findViewById(R.id.ivDetailImage);
        TextView tvName = dialogView.findViewById(R.id.tvDetailName);
        TextView tvRarity = dialogView.findViewById(R.id.tvDetailRarity);
        TextView tvDesc = dialogView.findViewById(R.id.tvDetailDesc);
        View btnClose = dialogView.findViewById(R.id.btnCloseDetail);

        tvName.setText(card.getName());
        tvRarity.setText(card.getRarity());
        tvDesc.setText(card.getDescription());

        int color = card.getRarityColor();
        tvRarity.setTextColor(color);

        String imgPath = card.getImageUrl();
        if (imgPath != null && imgPath.startsWith("base64:")) {
            try {
                byte[] decoded = Base64.decode(imgPath.substring(7), Base64.DEFAULT);
                ivImage.setImageBitmap(BitmapFactory.decodeByteArray(decoded, 0, decoded.length));
            } catch (Exception e) {
                ivImage.setImageResource(R.drawable.ml);
            }
        } else {
            int resId = getResources().getIdentifier(imgPath, "drawable", getPackageName());
            if (resId != 0) ivImage.setImageResource(resId);
            else Glide.with(this).load(imgPath).placeholder(R.drawable.ml).into(ivImage);
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}
