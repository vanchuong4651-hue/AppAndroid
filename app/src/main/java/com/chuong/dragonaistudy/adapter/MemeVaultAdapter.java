package com.chuong.dragonaistudy.adapter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.model.Card;
import com.chuong.dragonaistudy.model.VaultItem;
import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class MemeVaultAdapter extends RecyclerView.Adapter<MemeVaultAdapter.ViewHolder> {

    private final List<VaultItem> items;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Card card);
    }

    public MemeVaultAdapter(List<VaultItem> items, OnItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_meme_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        VaultItem item = items.get(position);
        Card card = item.getCard();
        
        holder.tvName.setText(card.getName());
        holder.tvRarity.setText(card.getRarity());

        // Display multiplier
        if (item.getCount() > 1) {
            holder.tvCount.setVisibility(View.VISIBLE);
            holder.tvCount.setText(String.format("x%d", item.getCount()));
        } else {
            holder.tvCount.setVisibility(View.GONE);
        }

        // Hybrid Image Loading (Local vs Cloud Base64)
        Context context = holder.itemView.getContext();
        String imgPath = card.getImageUrl();

        if (imgPath != null && imgPath.startsWith("base64:")) {
            try {
                String pureBase64 = imgPath.substring(7);
                byte[] decodedString = Base64.decode(pureBase64, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                holder.ivMemeImage.setImageBitmap(decodedByte);
            } catch (Exception e) {
                holder.ivMemeImage.setImageResource(R.drawable.ml);
            }
        } else {
            int resId = context.getResources().getIdentifier(imgPath, "drawable", context.getPackageName());
            if (resId != 0) {
                holder.ivMemeImage.setImageResource(resId);
            } else {
                Glide.with(context)
                        .load(imgPath)
                        .placeholder(R.drawable.ml)
                        .error(android.R.drawable.ic_menu_report_image)
                        .into(holder.ivMemeImage);
            }
        }

        // Rarity Colors
        int color = card.getRarityColor();
        holder.tvRarity.setTextColor(color);
        holder.cardContainer.setStrokeColor(color);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(card);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvRarity, tvCount;
        android.widget.ImageView ivMemeImage;
        MaterialCardView cardContainer;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvMemeName);
            tvRarity = itemView.findViewById(R.id.tvMemeRarity);
            tvCount = itemView.findViewById(R.id.tvMemeCount);
            ivMemeImage = itemView.findViewById(R.id.ivMemeImage);
            cardContainer = itemView.findViewById(R.id.cardContainer);
        }
    }
}
