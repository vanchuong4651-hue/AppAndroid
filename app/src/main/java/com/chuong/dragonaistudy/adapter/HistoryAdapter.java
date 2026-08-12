package com.chuong.dragonaistudy.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.model.ChatMessage;
import com.chuong.dragonaistudy.model.StudyBlock;
import com.chuong.dragonaistudy.model.StudyBlockType;
import com.chuong.dragonaistudy.network.GeminiResponseParser;
import com.chuong.dragonaistudy.utils.BlockRenderHelper;
import com.chuong.dragonaistudy.utils.StudyRenderer;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private final List<ChatMessage> list;
    private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM", Locale.getDefault());
    private OnBookmarkListener bookmarkListener;
    private final GeminiResponseParser parser = new GeminiResponseParser();

    public interface OnBookmarkListener {
        void onBookmark(ChatMessage message, int position);
    }

    public void setOnBookmarkListener(OnBookmarkListener listener) {
        this.bookmarkListener = listener;
    }

    public HistoryAdapter(List<ChatMessage> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final int pos = holder.getAdapterPosition();
        if (pos == RecyclerView.NO_POSITION) return;
        
        ChatMessage m = list.get(pos);
        
        holder.tvTime.setText(sdf.format(new Date(m.getCreatedAt())));
        
        if (m.getSender() == ChatMessage.USER) {
            holder.tvSenderName.setText("Bạn");
            holder.ivSenderIcon.setImageResource(android.R.drawable.ic_menu_myplaces);
            holder.ivSenderIcon.setColorFilter(0xFF60A5FA);
            
            // Render user text using unified renderer
            holder.layoutContainer.removeAllViews();
            TextView tv = new TextView(holder.itemView.getContext());
            tv.setTextColor(0xFFFFFFFF);
            tv.setTextSize(14);
            holder.layoutContainer.addView(tv);
            StudyRenderer.render(tv, m.getText());
        } else {
            holder.tvSenderName.setText("MemeLord AI");
            holder.ivSenderIcon.setImageResource(R.drawable.ml);
            holder.ivSenderIcon.setColorFilter(null); // Keep original color if it's a drawable
            
            // Render AI content using modular blocks
            List<StudyBlock> blocks = parser.parseResponse(m.getText());
            // In history list, maybe just show first 2 blocks to save space?
            // Actually user wants "identical to Chat", so show all or limit.
            // Let's show all for now as requested "History must be fully readable".
            BlockRenderHelper.renderBlocks(holder.layoutContainer, blocks, null);
        }

        // Xử lý nút Bookmark
        holder.btnBookmark.setImageResource(m.isBookmarked() ? R.drawable.ic_star : R.drawable.ic_star_border);
        holder.btnBookmark.setOnClickListener(v -> {
            if (bookmarkListener != null) {
                bookmarkListener.onBookmark(m, pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvSenderName, tvTime;
        LinearLayout layoutContainer;
        ImageView ivSenderIcon;
        android.widget.ImageButton btnBookmark;

        public ViewHolder(@NonNull View v) {
            super(v);
            tvSenderName = v.findViewById(R.id.tvSenderName);
            tvTime = v.findViewById(R.id.tvTime);
            layoutContainer = v.findViewById(R.id.layoutBlockContainer);
            ivSenderIcon = v.findViewById(R.id.ivSenderIcon);
            btnBookmark = v.findViewById(R.id.btnBookmark);
        }
    }
}
