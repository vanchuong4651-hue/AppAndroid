package com.chuong.dragonaistudy.utils;

import android.widget.TextView;
import androidx.annotation.NonNull;
import io.noties.markwon.Markwon;
import io.noties.markwon.ext.latex.JLatexMathPlugin;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

/**
 * Robust Rendering Engine for DragonAIStudy.
 * Fixed LaTeX rendering issues by ensuring correct delimiter handling and text size.
 */
public class StudyRenderer {

    public static void render(@NonNull TextView textView, @NonNull String markdown) {
        if (markdown == null || markdown.isEmpty()) {
            textView.setText("");
            return;
        }

        String content = normalizeAndProtect(markdown);

        // Build Markwon on-demand or use a smarter cache to ensure text size is correct for the specific TextView
        Markwon markwon = Markwon.builder(textView.getContext())
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(JLatexMathPlugin.create(textView.getTextSize(), builder -> {
                    builder.inlinesEnabled(true);
                    builder.blocksEnabled(true);
                }))
                .usePlugin(TablePlugin.create(textView.getContext()))
                .build();

        markwon.setMarkdown(textView, content);
    }

    private static String normalizeAndProtect(String input) {
        if (input == null || input.isEmpty()) return "";

        // 1. Unify all delimiters to $ and $$ for JLatexMathPlugin
        // Clean up common AI spacing errors like \vec {u}
        String text = input
                .replaceAll("\\\\([a-zA-Z]+)\\s+\\{", "\\\\$1{")
                .replace("\\(", "$")
                .replace("\\)", "$")
                .replace("\\[", "$$")
                .replace("\\]", "$$");

        // 2. Ensure math blocks are properly separated for the parser
        StringBuilder result = new StringBuilder();
        int i = 0;
        int length = text.length();

        while (i < length) {
            if (text.startsWith("$$", i)) {
                int end = text.indexOf("$$", i + 2);
                if (end != -1) {
                    String content = text.substring(i + 2, end).trim();
                    // Block math needs clear boundaries
                    result.append("\n\n$$\n").append(cleanMath(content)).append("\n$$\n\n");
                    i = end + 2;
                    continue;
                }
            } else if (text.charAt(i) == '$') {
                int end = text.indexOf('$', i + 1);
                if (end != -1 && (i + 1 >= length || text.charAt(i + 1) != '$')) {
                    String content = text.substring(i + 1, end).trim();
                    
                    // JLatexMath inline ($...$) is VERY picky.
                    // If it has a newline OR a backslash, let's use display math ($$...$$) for stability.
                    if (content.contains("\n") || content.contains("\\")) {
                        result.append("\n\n$$\n").append(cleanMath(content)).append("\n$$\n\n");
                    } else {
                        // Heuristic: skip pure numbers or dates which look like $2/9$
                        if (content.matches("^[0-9/.-]+$")) {
                            result.append(content);
                        } else {
                            result.append("$").append(cleanMath(content)).append("$");
                        }
                    }
                    i = end + 1;
                    continue;
                }
            }
            result.append(text.charAt(i));
            i++;
        }

        return result.toString();
    }

    private static String cleanMath(String math) {
        return math
                .replace("\\begin{align*}", "\\begin{aligned}")
                .replace("\\end{align*}", "\\end{aligned}")
                .replace("\\begin{align}", "\\begin{aligned}")
                .replace("\\end{align}", "\\end{aligned}");
    }
}
