package com.nadir.agent;

/** قواعد نص الرد: إمتى يبقى فقاعة رد وإمتى ملاحظة صغيرة */
final class Text {
    private Text() { }

    static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    /** فيه حرف أو رقم؟ لو لأ يبقى الرد مش كلام (حرف واحد أو رموز) */
    static boolean hasWord(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) if (Character.isLetterOrDigit(s.charAt(i))) return true;
        return false;
    }

    /** رد يستاهل فقاعة: أكتر من حرف واحد وفيه كلام */
    static boolean isReply(String s) {
        return !isBlank(s) && s.trim().length() > 1 && hasWord(s);
    }

    static String oneLine(String s, int max) {
        String t = s == null ? "" : s.replace("\n", " ").replace("\r", " ").trim();
        return t.length() > max ? t.substring(0, max) + "…" : t;
    }
}
