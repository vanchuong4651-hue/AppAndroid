package com.chuong.dragonaistudy.utils;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.model.StudyBlock;
import com.chuong.dragonaistudy.model.StudyBlockType;
import java.util.List;

/**
 * Unified Helper for rendering modular StudyBlocks across the app.
 * Fixed Quiz interaction and LaTeX rendering consistency.
 */
public class BlockRenderHelper {

    public interface OnQuizAnswerListener {
        void onAnswer(int index, boolean isCorrect);
    }

    public static void renderBlocks(@NonNull ViewGroup container, @NonNull List<StudyBlock> blocks, OnQuizAnswerListener quizListener) {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(container.getContext());

        for (StudyBlock block : blocks) {
            View view = null;
            switch (block.getType()) {
                case QUIZ:
                    view = renderQuizBlock(inflater, container, block, quizListener);
                    break;
                case IMAGE:
                    view = renderImageBlock(inflater, container, block);
                    break;
                case MISTAKE:
                case TIP:
                case SOLUTION:
                case CONCEPT:
                    view = renderHighlightBlock(inflater, container, block);
                    break;
                default:
                    view = renderTextBlock(inflater, container, block);
                    break;
            }
            if (view != null) container.addView(view);
        }
    }

    private static View renderTextBlock(LayoutInflater inflater, ViewGroup root, StudyBlock block) {
        View v = inflater.inflate(R.layout.layout_block_text, root, false);
        TextView tv = v.findViewById(R.id.tvBlockContent);
        StudyRenderer.render(tv, block.getContent());
        return v;
    }

    private static View renderImageBlock(LayoutInflater inflater, ViewGroup root, StudyBlock block) {
        View v = inflater.inflate(R.layout.layout_block_text, root, false);
        v.findViewById(R.id.tvBlockContent).setVisibility(View.GONE);
        
        ImageView iv = new ImageView(root.getContext());
        iv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ((ViewGroup)v.findViewById(R.id.tvBlockContent).getParent()).addView(iv);
        
        try {
            byte[] b = android.util.Base64.decode(block.getContent(), android.util.Base64.DEFAULT);
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length);
            iv.setImageBitmap(bmp);
        } catch (Exception ignored) {}
        return v;
    }

    private static View renderHighlightBlock(LayoutInflater inflater, ViewGroup root, StudyBlock block) {
        View v = inflater.inflate(R.layout.layout_block_highlight, root, false);
        TextView tvIcon = v.findViewById(R.id.tvHighlightIcon);
        TextView tvTitle = v.findViewById(R.id.tvHighlightTitle);
        TextView tvContent = v.findViewById(R.id.tvHighlightContent);

        String title = "Chú ý", icon = "💡";
        int color = 0xFF3B82F6;

        if (block.getMetadata() != null) {
            title = (String) block.getMetadata().getOrDefault("title", title);
            icon = (String) block.getMetadata().getOrDefault("icon", icon);
        }

        switch (block.getType()) {
            case MISTAKE: icon = "❌"; color = 0xFFEF4444; break;
            case SOLUTION: icon = "✅"; color = 0xFF22C55E; break;
            case TIP: icon = "💡"; color = 0xFFF59E0B; break;
            case CONCEPT: icon = "📘"; color = 0xFF6366F1; break;
        }

        tvIcon.setText(icon);
        tvTitle.setText(title);
        tvTitle.setTextColor(color);
        ((com.google.android.material.card.MaterialCardView)v).setStrokeColor(color);
        StudyRenderer.render(tvContent, block.getContent());
        return v;
    }

    @SuppressWarnings("unchecked")
    private static View renderQuizBlock(LayoutInflater inflater, ViewGroup root, StudyBlock block, OnQuizAnswerListener listener) {
        View v = inflater.inflate(R.layout.layout_block_quiz, root, false);
        TextView tvQ = v.findViewById(R.id.tvQuizQuestion);
        LinearLayout layoutOpts = v.findViewById(R.id.layoutOptions);
        TextView tvExp = v.findViewById(R.id.tvQuizExplanation);

        StudyRenderer.render(tvQ, block.getContent());

        if (block.getMetadata() != null && block.getMetadata().containsKey("options")) {
            List<String> options = (List<String>) block.getMetadata().get("options");
            int correctIdx = ((Number) block.getMetadata().getOrDefault("correct", 0)).intValue();
            String exp = (String) block.getMetadata().getOrDefault("explanation", "");

            for (int i = 0; i < options.size(); i++) {
                final int idx = i;
                View optView = inflater.inflate(R.layout.item_quiz_option, layoutOpts, false);
                TextView tvOpt = optView.findViewById(R.id.tvOptionText);
                com.google.android.material.card.MaterialCardView card = optView.findViewById(R.id.cardOption);
                
                StudyRenderer.render(tvOpt, options.get(idx));
                
                // Attach click listener to the card (root of optView)
                card.setOnClickListener(view -> {
                    // Disable all options immediately to prevent double clicks
                    for (int j = 0; j < layoutOpts.getChildCount(); j++) {
                        layoutOpts.getChildAt(j).setEnabled(false);
                        layoutOpts.getChildAt(j).setAlpha(0.6f);
                    }
                    
                    boolean isCorrect = (idx == correctIdx);
                    if (isCorrect) {
                        card.setCardBackgroundColor(0xFF22C55E);
                        card.setStrokeColor(0xFF22C55E);
                    } else {
                        card.setCardBackgroundColor(0xFFEF4444);
                        card.setStrokeColor(0xFFEF4444);
                        // Highlight the correct one
                        com.google.android.material.card.MaterialCardView correctCard = 
                            layoutOpts.getChildAt(correctIdx).findViewById(R.id.cardOption);
                        if (correctCard != null) {
                            correctCard.setStrokeColor(0xFF22C55E);
                            correctCard.setStrokeWidth(4);
                        }
                    }
                    
                    card.setAlpha(1.0f); // Make selected one opaque
                    
                    if (exp != null && !exp.isEmpty()) {
                        tvExp.setVisibility(View.VISIBLE);
                        StudyRenderer.render(tvExp, exp);
                    }
                    if (listener != null) listener.onAnswer(idx, isCorrect);
                });
                
                layoutOpts.addView(optView);
            }
        }
        return v;
    }
}
