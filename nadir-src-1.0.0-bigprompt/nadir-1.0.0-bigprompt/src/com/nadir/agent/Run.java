package com.nadir.agent;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/** حالة المهمة الحالية والطابور — محفوظة على القرص عشان لو العملية اتقتلت نعرف نكمل من آخر خطوة */
final class Run {
    static final String RUNNING = "running", DONE = "done", FAILED = "failed";

    private Run() { }

    private static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences("nadir_run", Context.MODE_PRIVATE);
    }

    private static JSONObject state(Context c) {
        try { return new JSONObject(p(c).getString("state", "{}")); } catch (Throwable t) { return new JSONObject(); }
    }

    private static void put(Context c, JSONObject o) { p(c).edit().putString("state", o.toString()).apply(); }

    static void begin(Context c, String prompt) {
        JSONObject o = new JSONObject();
        try {
            o.put("phase", RUNNING);
            o.put("prompt", prompt == null ? "" : prompt);
            o.put("step", "بيبدأ…");
            o.put("started", System.currentTimeMillis());
            o.put("beat", System.currentTimeMillis());
        } catch (Throwable ignored) { }
        put(c, o);
    }

    /** نقطة تفتيش: كل خطوة بتتكتب على القرص قبل ما تبدأ */
    static void checkpoint(Context c, String step) {
        JSONObject o = state(c);
        if (!RUNNING.equals(o.optString("phase"))) return;
        try {
            o.put("step", step == null ? "" : step);
            o.put("beat", System.currentTimeMillis());
        } catch (Throwable ignored) { }
        put(c, o);
    }

    static void finish(Context c, boolean ok, String reason) {
        JSONObject o = state(c);
        try {
            o.put("phase", ok ? DONE : FAILED);
            o.put("reason", reason == null ? "" : reason);
            o.put("ended", System.currentTimeMillis());
        } catch (Throwable ignored) { }
        put(c, o);
    }

    static String phase(Context c) { return state(c).optString("phase", ""); }
    static String step(Context c) { return state(c).optString("step", ""); }
    static String reason(Context c) { return state(c).optString("reason", ""); }
    static String prompt(Context c) { return state(c).optString("prompt", ""); }

    /** كانت شغالة والعملية ماتت قبل ما تنتهي — بنعرض له «كمّل» بدل ما نبدأ من الأول */
    static boolean interrupted(Context c) {
        return RUNNING.equals(phase(c)) && !Agent.LIVE;
    }

    static void clear(Context c) { p(c).edit().remove("state").apply(); }

    // ---------- الطابور ----------

    static JSONArray queue(Context c) {
        try { return new JSONArray(p(c).getString("queue", "[]")); } catch (Throwable t) { return new JSONArray(); }
    }

    static int queueSize(Context c) { return queue(c).length(); }

    static void queueAdd(Context c, String text) {
        if (text == null || text.trim().isEmpty()) return;
        JSONArray q = queue(c);
        q.put(text.trim());
        p(c).edit().putString("queue", q.toString()).apply();
    }

    static String queuePop(Context c) {
        JSONArray q = queue(c);
        if (q.length() == 0) return null;
        String first = q.optString(0, "");
        JSONArray rest = new JSONArray();
        for (int i = 1; i < q.length(); i++) rest.put(q.optString(i, ""));
        p(c).edit().putString("queue", rest.toString()).apply();
        return first;
    }

    static void queueClear(Context c) { p(c).edit().remove("queue").apply(); }
}
