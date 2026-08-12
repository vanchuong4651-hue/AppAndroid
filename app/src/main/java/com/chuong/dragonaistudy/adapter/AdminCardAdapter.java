package com.chuong.dragonaistudy.adapter;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.model.Card;
import java.util.List;

public class AdminCardAdapter extends RecyclerView.Adapter<AdminCardAdapter.ViewHolder> {

    private final List<Card> cards;
    private final OnCardActionListener listener;

    public interface OnCardActionListener {
        void onEdit(Card card);
        void onDelete(Card card);
    }

    public AdminCardAdapter(List<Card> cards, OnCardActionListener listener) {
        this.cards = cards;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Card card = cards.get(position);
        holder.tvName.setText(card.getName());
        holder.tvRarity.setText(card.getRarity());

        // Thumbnail Loading (Base64 vs Drawable)
        String imgPath = card.getImageUrl();
        if (imgPath != null && imgPath.startsWith("base64:")) {
            try {
                String pureBase64 = imgPath.substring(7);
                byte[] decodedString = Base64.decode(pureBase64, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                holder.ivThumb.setImageBitmap(decodedByte);
            } catch (Exception e) {
                holder.ivThumb.setImageResource(R.drawable.ml);
            }
        } else {
            int resId = holder.itemView.getContext().getResources().getIdentifier(imgPath, "drawable", holder.itemView.getContext().getPackageName());
            if (resId != 0) {
                holder.ivThumb.setImageResource(resId);
            } else {
                Glide.with(holder.itemView.getContext())
                        .load(imgPath)
                        .placeholder(R.drawable.ml)
                        .into(holder.ivThumb);
            }
        }

        holder.btnEdit.setOnClickListener(v -> listener.onEdit(card));
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(card));
    }

    @Override
    public int getItemCount() {
        return cards.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumb;
        TextView tvName, tvRarity;
        ImageButton btnEdit, btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivAdminCardThumb);
            tvName = itemView.findViewById(R.id.tvAdminCardName);
            tvRarity = itemView.findViewById(R.id.tvAdminCardRarity);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
