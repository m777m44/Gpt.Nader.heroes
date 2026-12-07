package com.nadir.agent;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;

/** تحويل بسيط لـMarkdown إلى نص منسّق داخل الفقاعة */
final class Markdown {
    private Markdown() { }

    static Spannable render(Context c, String src) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (src == null) return out;
        String[] lines = src.replace("\r", "").split("\n", -1);
        boolean code = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String t = line.trim();
            if (t.startsWith("```")) {
                code = !code;
                if (code) {
                    int start = out.length();
                    out.append(t.length() > 3 ? "‹" + t.substring(3).trim() + "›\n" : "");
                    mark(out, start, out.length(), true);
                } else {
                    out.append('\n');
                }
                continue;
            }
            int start = out.length();
            if (code) {
                out.append(line).append('\n');
                mark(out, start, out.length(), true);
                continue;
            }
            if (t.startsWith("#")) {
                String h = t.replaceFirst("^#+\\s*", "");
                out.append(h).append('\n');
                out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new RelativeSizeSpan(1.12f), start, out.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                continue;
            }
            if (t.startsWith("- ") || t.startsWith("* ") || t.startsWith("• ")) {
                out.append("•  ").append(inline(t.substring(2))).append('\n');
                continue;
            }
            out.append(inline(line)).append('\n');
        }
        // مفيش سطور فاضية في الآخر — الفقاعة كانت بتطلع طويلة وفاضية
        while (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
            out.delete(out.length() - 1, out.length());
        }
        return out;
    }

    private static void mark(SpannableStringBuilder sb, int a, int b, boolean block) {
        if (b <= a) return;
        sb.setSpan(new TypefaceSpan("monospace"), a, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new BackgroundColorSpan(0xFF141826), a, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(0xFF9FE8D8), a, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new RelativeSizeSpan(0.9f), a, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    /** **عريض** و `كود` */
    private static CharSequence inline(String line) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int i = 0;
        while (i < line.length()) {
            int b = line.indexOf("**", i);
            int k = line.indexOf('`', i);
            int next;
            if (b < 0 && k < 0) { sb.append(line.substring(i)); break; }
            if (b >= 0 && (k < 0 || b < k)) next = b; else next = k;
            sb.append(line.substring(i, next));
            if (next == b) {
                int end = line.indexOf("**", b + 2);
                if (end < 0) { sb.append(line.substring(b)); break; }
                int s0 = sb.length();
                sb.append(line.substring(b + 2, end));
                sb.setSpan(new StyleSpan(Typeface.BOLD), s0, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = end + 2;
            } else {
                int end = line.indexOf('`', k + 1);
                if (end < 0) { sb.append(line.substring(k)); break; }
                int s0 = sb.length();
                sb.append(line.substring(k + 1, end));
                sb.setSpan(new TypefaceSpan("monospace"), s0, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(0xFF9FE8D8), s0, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = end + 1;
            }
        }
        return sb;
    }
}
