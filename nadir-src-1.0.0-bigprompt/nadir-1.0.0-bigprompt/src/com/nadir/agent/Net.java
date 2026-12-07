package com.nadir.agent;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** تنزيل بايتات (artifacts) مع متابعة التحويلات وحفظ الملف على الجهاز */
final class Net {
    private Net() { }

    static final class Bin {
        int status;
        String contentType;
        byte[] data;
        String location;
    }

    /** يتابع redirects يدويًا، ولا يرسل توكن GitHub إلا إلى api.github.com */
    static Bin fetch(String url, String token, boolean wantBody) throws Exception {
        String current = url;
        for (int hop = 0; hop < 6; hop++) {
            HttpURLConnection c = (HttpURLConnection) new URL(current).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(20000);
            c.setReadTimeout(180000);
            c.setRequestProperty("User-Agent", "NadirNative/2.0 (Android)");
            if (token != null && !token.isEmpty() && current.contains("api.github.com")) {
                c.setRequestProperty("Authorization", "Bearer " + token);
            }
            c.setRequestProperty("Accept", "application/vnd.github+json");
            int code = c.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = c.getHeaderField("Location");
                c.disconnect();
                if (loc == null) throw new Exception("تحويل بدون عنوان");
                current = loc.startsWith("http") ? loc : new URL(new URL(current), loc).toString();
                continue;
            }
            Bin b = new Bin();
            b.status = code;
            b.contentType = c.getContentType();
            if (wantBody) {
                InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                if (is != null) {
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                    is.close();
                }
                b.data = bos.toByteArray();
            }
            c.disconnect();
            return b;
        }
        throw new Exception("تحويلات كثيرة في الرابط");
    }

    static void save(byte[] data, File out) throws Exception {
        File parent = out.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(data);
        fos.flush();
        fos.close();
    }
}
