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
import java.util.List;

/**
 * Modern Chat Adapter for MemeLord AI.
 * Uses unified Rendering Pipeline for both Chat and History.
 */
public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<ChatMessage> messages;
    private OnSpeakListener speakListener;
    private OnBookmarkListener bookmarkListener;
    private final GeminiResponseParser parser = new GeminiResponseParser();
    private RecyclerView recyclerView;

    public interface OnSpeakListener {
        void onSpeak(String text);
    }

    public interface OnBookmarkListener {
        void onBookmark(ChatMessage message, int position);
    }

    public void setOnSpeakListener(OnSpeakListener listener) {
        this.speakListener = listener;
    }

    public void setOnBookmarkListener(OnBookmarkListener listener) {
        this.bookmarkListener = listener;
    }

    public void setRecyclerView(RecyclerView recyclerView) {
        this.recyclerView = recyclerView;
    }

    /**
     * Cập nhật text trong lúc AI đang trả lời (streaming).
     * Nếu item đang hiển thị thì cập nhật thẳng TextView (không dựng lại blocks -> không giật).
     * Nếu đã cuộn khỏi màn hình thì fallback notifyItemChanged.
     */
    public void updateStreamingText(int position, String text) {
        if (position < 0 || position >= messages.size()) return;
        ChatMessage msg = messages.get(position);
        msg.setText(text);
        msg.setStreaming(true);

        if (recyclerView != null) {
            RecyclerView.ViewHolder vh = recyclerView.findViewHolderForAdapterPosition(position);
            if (vh instanceof AiViewHolder) {
                ((AiViewHolder) vh).renderStreaming(text);
                return;
            }
        }
        notifyItemChanged(position);
    }

    /**
     * Kết thúc streaming: parse blocks một lần duy nhất rồi render.
     */
    public void finishStreaming(int position, String finalText) {
        if (position < 0 || position >= messages.size()) return;
        ChatMessage msg = messages.get(position);
        msg.setText(finalText);
        msg.setStreaming(false);
        notifyItemChanged(position);
    }

    public ChatAdapter(List<ChatMessage> messages) {
        this.messages = messages;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return messages.get(position).getId();
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getSender();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == ChatMessage.USER) {
            return new UserViewHolder(inflater.inflate(R.layout.item_chat_user, parent, false));
        } else {
            return new AiViewHolder(inflater.inflate(R.layout.item_chat_ai, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        final int pos = holder.getAdapterPosition();
        if (pos == RecyclerView.NO_POSITION) return;
        
        ChatMessage message = messages.get(pos);

        if (holder instanceof UserViewHolder) {
            bindUserMessage((UserViewHolder) holder, message);
        } else if (holder instanceof AiViewHolder) {
            bindAiMessage((AiViewHolder) holder, message, pos);
        }
    }

    private void bindUserMessage(UserViewHolder holder, ChatMessage message) {
        StudyRenderer.render(holder.tvMessage, message.getText());
        String img = message.getImageBase64();
        if (img != null && !img.isEmpty()) {
            holder.ivImage.setVisibility(View.VISIBLE);
            renderBase64(img, holder.ivImage);
        } else {
            holder.ivImage.setVisibility(View.GONE);
        }
    }

    private void bindAiMessage(AiViewHolder holder, ChatMessage message, int position) {
        if (message.isStreaming()) {
            holder.renderStreaming(message.getText());
        } else {
            List<StudyBlock> blocks = parser.parseResponse(message.getText());

            // Handle legacy or explicit image attachments
            String img = message.getImageBase64();
            if (img != null && !img.isEmpty()) {
                blocks.add(0, new StudyBlock(StudyBlockType.IMAGE, img));
            }

            // Render all blocks using the unified helper
            BlockRenderHelper.renderBlocks(holder.layoutContainer, blocks, null);
        }

        holder.btnSpeak.setOnClickListener(v -> {
            if (speakListener != null) speakListener.onSpeak(getPlainText(message));
        });

        holder.btnBookmark.setImageResource(message.isBookmarked() ? R.drawable.ic_star : R.drawable.ic_star_border);
        holder.btnBookmark.setOnClickListener(v -> {
            if (bookmarkListener != null) bookmarkListener.onBookmark(message, position);
        });
    }

    private void renderBase64(String base64, ImageView iv) {
        try {
            byte[] b = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length);
            iv.setImageBitmap(bmp);
        } catch (Exception ignored) {}
    }

    private String getPlainText(ChatMessage message) {
        // Fallback for TTS to avoid reading raw JSON/Markdown symbols
        return message.getText().replaceAll("\\{\"blocks\":", "")
                .replaceAll("\"content\":", "")
                .replaceAll("\"type\":", "")
                .replaceAll("[\\{\\}\\[\\]\"]", " ");
    }

    @Override
    public int getItemCount() {
        return messages != null ? messages.size() : 0;
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage;
        ImageView ivImage;
        UserViewHolder(View v) {
            super(v);
            tvMessage = v.findViewById(R.id.tvMessage);
            ivImage = v.findViewById(R.id.ivMessageImage);
        }
    }

    public static class AiViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutContainer;
        android.widget.ImageButton btnSpeak, btnBookmark;
        private TextView streamingText;

        AiViewHolder(View v) {
            super(v);
            layoutContainer = v.findViewById(R.id.layoutBlockContainer);
            btnSpeak = v.findViewById(R.id.btnSpeak);
            btnBookmark = v.findViewById(R.id.btnBookmark);
        }

        /**
         * Hiển thị text đang streaming bằng MỘT TextView tái sử dụng,
         * tránh inflate + parse lại toàn bộ blocks cho từng chunk -> giảm giật lag.
         */
        void renderStreaming(String rawText) {
            if (streamingText == null) {
                streamingText = new TextView(itemView.getContext());
                streamingText.setTextSize(15f);
                streamingText.setLineSpacing(4f, 1f);
                streamingText.setTextColor(itemView.getResources().getColor(R.color.text_white));
                layoutContainer.removeAllViews();
                layoutContainer.addView(streamingText);
            }
            String display = GeminiResponseParser.tryExtractContent(rawText);
            StudyRenderer.render(streamingText, display != null ? display : rawText);
        }
    }
}
