package com.chuong.dragonaistudy.activity;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.adapter.AdminCardAdapter;
import com.chuong.dragonaistudy.model.Card;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AdminActivity extends BaseActivity {

    private ImageView ivMemePreview;
    private TextInputEditText etMemeName, etMemeDesc;
    private Spinner spinnerRarity;
    private ProgressBar progressUpload;
    private Button btnUpload, btnCancelEdit;
    
    private RecyclerView rvCards;
    private AdminCardAdapter adapter;
    private List<Card> allCards = new ArrayList<>();

    private Uri selectedImageUri;
    private Card editingCard = null; // Track which card is being edited

    private final ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            selectedImageUri = uri;
                            ivMemePreview.setImageURI(uri);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        initViews();
        setupSpinner();
        setupRecyclerView();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.cardImageSelector).setOnClickListener(v -> imagePickerLauncher.launch("image/*"));
        btnUpload.setOnClickListener(v -> handleUpload());
        btnCancelEdit.setOnClickListener(v -> resetForm());

        fetchAllCards();
    }

    private void initViews() {
        ivMemePreview = findViewById(R.id.ivMemePreview);
        etMemeName = findViewById(R.id.etMemeName);
        etMemeDesc = findViewById(R.id.etMemeDesc);
        spinnerRarity = findViewById(R.id.spinnerRarity);
        progressUpload = findViewById(R.id.progressUpload);
        btnUpload = (Button) findViewById(R.id.btnUpload);
        btnCancelEdit = (Button) findViewById(R.id.btnCancelEdit);
        rvCards = findViewById(R.id.rvAdminCards);
    }

    private void setupSpinner() {
        Card.Rarity[] rarities = Card.Rarity.values();
        String[] displayNames = new String[rarities.length];
        for (int i = 0; i < rarities.length; i++) {
            displayNames[i] = rarities[i].getDisplayName();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, displayNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRarity.setAdapter(adapter);
    }

    private void setupRecyclerView() {
        rvCards.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminCardAdapter(allCards, new AdminCardAdapter.OnCardActionListener() {
            @Override
            public void onEdit(Card card) {
                startEditing(card);
            }

            @Override
            public void onDelete(Card card) {
                confirmDelete(card);
            }
        });
        rvCards.setAdapter(adapter);
    }

    private void fetchAllCards() {
        FirebaseFirestore.getInstance().collection("cards")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    allCards.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        allCards.add(doc.toObject(Card.class));
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void handleUpload() {
        String name = etMemeName.getText() != null ? etMemeName.getText().toString().trim() : "";
        String desc = etMemeDesc.getText() != null ? etMemeDesc.getText().toString().trim() : "";
        Card.Rarity rarity = Card.Rarity.values()[spinnerRarity.getSelectedItemPosition()];

        if (name.isEmpty() || desc.isEmpty() || (selectedImageUri == null && editingCard == null)) {
            Toast.makeText(this, "Vui lòng điền đủ thông tin!", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        if (selectedImageUri != null) {
            processAndUpload(name, desc, rarity);
        } else if (editingCard != null) {
            // Updating text/rarity only
            saveCardToFirestore(editingCard.getCardId(), name, desc, rarity, editingCard.getImageUrl());
        }
    }

    private void processAndUpload(String name, String desc, Card.Rarity rarity) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
            Bitmap original = BitmapFactory.decodeStream(inputStream);
            
            int maxSize = 512;
            int width = original.getWidth();
            int height = original.getHeight();
            float ratio = (float) width / (float) height;
            if (ratio > 1) {
                width = maxSize; height = (int) (width / ratio);
            } else {
                height = maxSize; width = (int) (height * ratio);
            }
            Bitmap resized = Bitmap.createScaledBitmap(original, width, height, true);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            byte[] bytes = baos.toByteArray();
            String base64Image = Base64.encodeToString(bytes, Base64.DEFAULT);

            String cardId = editingCard != null ? editingCard.getCardId() : "custom_" + UUID.randomUUID().toString().substring(0, 8);
            saveCardToFirestore(cardId, name, desc, rarity, "base64:" + base64Image);
            
        } catch (Exception e) {
            setLoading(false);
            Toast.makeText(this, "Lỗi xử lý ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveCardToFirestore(String cardId, String name, String desc, Card.Rarity rarity, String imageUrl) {
        Card newCard = new Card(cardId, name, imageUrl, rarity, (rarity.ordinal() + 1) * 10, desc);

        FirebaseFirestore.getInstance().collection("cards")
                .document(cardId)
                .set(newCard)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(this, editingCard != null ? "Cập nhật thành công!" : "Tạo thẻ thành công!", Toast.LENGTH_SHORT).show();
                    resetForm();
                    fetchAllCards();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Lỗi database: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void startEditing(Card card) {
        editingCard = card;
        etMemeName.setText(card.getName());
        etMemeDesc.setText(card.getDescription());
        spinnerRarity.setSelection(card.getRarityEnum().ordinal());
        btnUpload.setText("UPDATE CARD");
        btnCancelEdit.setVisibility(View.VISIBLE);
        selectedImageUri = null; // Clear picked image to use existing one
        
        // Show current image in preview
        String imgPath = card.getImageUrl();
        if (imgPath != null && imgPath.startsWith("base64:")) {
            byte[] decoded = Base64.decode(imgPath.substring(7), Base64.DEFAULT);
            ivMemePreview.setImageBitmap(BitmapFactory.decodeByteArray(decoded, 0, decoded.length));
        }
        
        // Scroll to top to see the form
        View scrollView = findViewById(android.R.id.content);
        if (scrollView != null) scrollView.scrollTo(0, 0);
    }

    private void confirmDelete(Card card) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa thẻ bài")
                .setMessage("Bạn có chắc chắn muốn xóa '" + card.getName() + "' vĩnh viễn không?")
                .setPositiveButton("XÓA", (dialog, which) -> deleteCard(card.getCardId()))
                .setNegativeButton("HỦY", null)
                .show();
    }

    private void deleteCard(String cardId) {
        FirebaseFirestore.getInstance().collection("cards")
                .document(cardId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Đã xóa thẻ bài!", Toast.LENGTH_SHORT).show();
                    fetchAllCards();
                });
    }

    private void resetForm() {
        editingCard = null;
        selectedImageUri = null;
        etMemeName.setText("");
        etMemeDesc.setText("");
        spinnerRarity.setSelection(0);
        ivMemePreview.setImageResource(android.R.drawable.ic_menu_gallery);
        btnUpload.setText("UPLOAD MEME CARD");
        btnCancelEdit.setVisibility(View.GONE);
    }

    private void setLoading(boolean isLoading) {
        progressUpload.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnUpload.setEnabled(!isLoading);
    }
}
