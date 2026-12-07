package com.nadir.agent;

import android.os.Build;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.GZIPInputStream;

/**
 * طلب HTTPS بـstreaming حقيقي (SSE) — أول بايت بيوصل الشاشة وهو لسه طالع
 * من السيرفر، مش بعد ما الرد كله يخلص. ده اللي بيخلي الإحساس "صاروخ".
 */
final class NetStream {

    interface Handler {
        /** سطر SSE خام (data: …) */
        void onLine(String line);
        /** اتصال اتقفل بنجاح */
        void onDone();
    }

    /** آخر جسم خطأ (لو status >= 400) — بيقراه الـcaller */
    static volatile String lastErrorBody = null;

    private NetStream() { }

    /**
     * POST بستريم SSE. بيرجّع كود HTTP.
     * الـhandler.onLine بيتنادى لكل سطر وهو لسه خارج من الشبكة.
     */
    static int post(String url, String headersJson, String body, Handler h) {
        return post(url, headersJson, body, h, 0);
    }

    /**
     * نفس الطلب بمهلة قراءة مخصّصة.
     * @param readTimeoutMs مهلة القراءة — 0 = الافتراضي (180ث).
     *        المسار السريع بيستخدم مهلة قصيرة عشان يكتشف التعليق بسرعة.
     */
    static int post(String url, String headersJson, String body, Handler h, int readTimeoutMs) {
        lastErrorBody = null;
        HttpURLConnection c = null;
        try {
            if (!url.startsWith("https://")) throw new Exception("https only");
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(12000);
            c.setReadTimeout(readTimeoutMs > 0 ? readTimeoutMs : 180000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "NadirAgent/2.4 (Android)");
            c.setRequestProperty("Accept", "text/event-stream");
            c.setRequestProperty("Content-Type", "application/json");
            if (Build.VERSION.SDK_INT >= 19) c.setRequestProperty("Accept-Encoding", "gzip");
            if (headersJson != null && headersJson.length() > 1) {
                org.json.JSONObject hj = new org.json.JSONObject(headersJson);
                java.util.Iterator<String> it = hj.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    if ("Content-Type".equalsIgnoreCase(k) || "Accept".equalsIgnoreCase(k)) continue;
                    c.setRequestProperty(k, hj.optString(k));
                }
            }
            byte[] bytes = body.getBytes("UTF-8");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(bytes.length);
            OutputStream os = c.getOutputStream();
            os.write(bytes);
            os.flush();
            os.close();

            int code = c.getResponseCode();
            if (code >= 400) {
                InputStream es = c.getErrorStream();
                StringBuilder sb = new StringBuilder();
                if (es != null) {
                    BufferedReader er = new BufferedReader(new InputStreamReader(es, "UTF-8"));
                    String ln; int n = 0;
                    while ((ln = er.readLine()) != null && n < 20) { sb.append(ln); n++; }
                    er.close();
                }
                lastErrorBody = sb.toString();
                return code;
            }

            InputStream is = c.getInputStream();
            String enc = c.getContentEncoding();
            if (enc != null && enc.toLowerCase().contains("gzip")) {
                try { is = new GZIPInputStream(is); } catch (Throwable ignored) { }
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            boolean got = false;
            while ((line = br.readLine()) != null) {
                got = true;
                h.onLine(line);
            }
            br.close();
            if (got) h.onDone();
            return code;
        } catch (Throwable t) {
            lastErrorBody = String.valueOf(t.getMessage());
            return 0;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
