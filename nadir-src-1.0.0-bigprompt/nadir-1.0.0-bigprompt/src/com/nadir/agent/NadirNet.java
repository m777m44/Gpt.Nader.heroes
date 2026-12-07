package com.nadir.agent;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** network + file helpers shared by the activity and the background service */
public final class NadirNet {
    private NadirNet() { }

    public static String readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    /** one HTTPS call, with the DNS-over-HTTPS fallback when the phone's resolver fails */
    public static JSONObject http(String method, String url, String headersJson, String bodyText) {
        JSONObject out = new JSONObject();
        HttpURLConnection c = null;
        try {
            if (!url.startsWith("https://")) throw new Exception("https only");
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod(method == null || method.isEmpty() ? "GET" : method);
            c.setConnectTimeout(20000);
            c.setReadTimeout(120000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "NadirAgent/1.0 (Android)");
            if (headersJson != null && headersJson.length() > 1) {
                JSONObject h = new JSONObject(headersJson);
                Iterator<String> it = h.keys();
                while (it.hasNext()) { String k = it.next(); c.setRequestProperty(k, h.optString(k)); }
            }
            if (bodyText != null) {
                c.setDoOutput(true);
                byte[] bytes = bodyText.getBytes("UTF-8");
                c.setFixedLengthStreamingMode(bytes.length);
                OutputStream os = c.getOutputStream();
                os.write(bytes);
                os.flush();
                os.close();
            }
            int code = c.getResponseCode();
            InputStream is = (code >= 400) ? c.getErrorStream() : c.getInputStream();
            out.put("status", code);
            out.put("body", is == null ? "" : readAll(is));
            String ra = c.getHeaderField("Retry-After");
            if (ra != null) out.put("retry_after", ra);
            String link = c.getHeaderField("Link");
            if (link != null) out.put("link", link);
        } catch (Throwable t) {
            if (DohHttp.isDnsError(t)) {
                try {
                    DohHttp.Resp dr = DohHttp.fetch(method == null || method.isEmpty() ? "GET" : method, url,
                            DohHttp.headersFrom(headersJson),
                            bodyText == null ? null : bodyText.getBytes("UTF-8"), 20000, 120000);
                    out.put("status", dr.status);
                    out.put("body", dr.body);
                    out.put("doh", true);
                    if (dr.headers.containsKey("link")) out.put("link", dr.headers.get("link"));
                    if (dr.headers.containsKey("retry-after")) out.put("retry_after", dr.headers.get("retry-after"));
                } catch (Throwable t2) {
                    try { out.put("status", 0); out.put("error", String.valueOf(t2.getMessage())); } catch (Throwable ignored) { }
                }
            } else {
                try { out.put("status", 0); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignored) { }
            }
        } finally {
            if (c != null) c.disconnect();
        }
        return out;
    }

    /** download an artifact; zips are unzipped so the APK inside is ready to install */
    public static JSONObject download(Context ctx, String url, String headersJson, String filename, boolean unzip) {
        JSONObject out = new JSONObject();
        File tmp = null;
        try {
            if (!url.startsWith("https://")) throw new Exception("https only");
            File dir = new File(ctx.getCacheDir(), "dl");
            dir.mkdirs();
            String safe = (filename == null || filename.isEmpty()) ? "file.bin" : filename.replaceAll("[^A-Za-z0-9._-]", "_");
            tmp = new File(dir, safe);
            String current = url;
            JSONObject h = new JSONObject(headersJson == null ? "{}" : headersJson);
            try {
                for (int hop = 0; hop < 6; hop++) {
                    HttpURLConnection c = (HttpURLConnection) new URL(current).openConnection();
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(180000);
                    c.setInstanceFollowRedirects(false);
                    c.setRequestProperty("User-Agent", "NadirAgent/1.0 (Android)");
                    Iterator<String> it = h.keys();
                    while (it.hasNext()) { String k = it.next(); c.setRequestProperty(k, h.optString(k)); }
                    int code = c.getResponseCode();
                    if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                        String loc = c.getHeaderField("Location");
                        c.disconnect();
                        if (loc == null) throw new Exception("redirect without location");
                        if (!loc.startsWith("https://")) throw new Exception("insecure redirect");
                        if (!new URL(current).getHost().equals(new URL(loc).getHost())) {
                            h.remove("Authorization"); h.remove("authorization");
                        }
                        current = loc;
                        continue;
                    }
                    if (code >= 400) throw new Exception("HTTP " + code);
                    InputStream is = c.getInputStream();
                    FileOutputStream fos = new FileOutputStream(tmp);
                    byte[] buf = new byte[65536];
                    long total = 0; int n;
                    while ((n = is.read(buf)) > 0) {
                        fos.write(buf, 0, n); total += n;
                        if (total > 200L * 1024 * 1024) throw new Exception("file too large");
                    }
                    fos.flush(); fos.close(); is.close(); c.disconnect();
                    out.put("bytes", total);
                    break;
                }
            } catch (Throwable dt) {
                if (!DohHttp.isDnsError(dt)) throw dt;
                out.put("bytes", DohHttp.downloadTo(current, DohHttp.headersFrom(h.toString()), tmp, 180000));
            }
            if (!tmp.exists()) throw new Exception("download failed");
            if (unzip) {
                out.put("files", saveUnzipped(ctx, tmp, safe));
                tmp.delete();
            } else {
                String instUri = safe.toLowerCase().endsWith(".apk") ? keepForInstall(ctx, tmp, safe) : "";
                String savedPath = "";
                try { savedPath = saveToDownloads(ctx, tmp, safe); } catch (Throwable st) { }
                out.put("path", savedPath);
                out.put("display_path", "Download/" + safe);
                out.put("install_uri", instUri);
                out.put("saved", savedPath.length() > 0);
                tmp.delete();
            }
            out.put("ok", true);
        } catch (Throwable t) {
            try { out.put("ok", false); out.put("error", String.valueOf(t.getMessage())); } catch (Throwable ignored) { }
        }
        return out;
    }

    public static String keepForInstall(Context ctx, File src) throws Exception {
        return keepForInstall(ctx, src, src.getName());
    }

    /** keep the apk where it will still be after a cache wipe, under the name the card shows */
    public static String keepForInstall(Context ctx, File src, String name) throws Exception {
        String safe = String.valueOf(name == null || name.length() == 0 ? src.getName() : name)
                .replaceAll("[^A-Za-z0-9._-]", "_");
        File dir = new File(ctx.getFilesDir(), "install");
        dir.mkdirs();
        File dest = new File(dir, safe);
        copyFile(src, new FileOutputStream(dest));
        try { new File(new File(ctx.getCacheDir(), "install"), safe).delete(); } catch (Throwable ignored) { }
        return "content://" + ApkProvider.AUTHORITY + "/" + dest.getName();
    }

    public static String saveToDownloads(Context ctx, File src, String name) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
            cv.put(MediaStore.Downloads.MIME_TYPE, mimeOf(name));
            cv.put(MediaStore.Downloads.IS_PENDING, 1);
            Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new Exception("media store refused");
            OutputStream os = ctx.getContentResolver().openOutputStream(uri);
            copyFile(src, os);
            cv.clear();
            cv.put(MediaStore.Downloads.IS_PENDING, 0);
            ctx.getContentResolver().update(uri, cv, null, null);
            return uri.toString();
        }
        File dir = new File(android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS), "Nadir");
        dir.mkdirs();
        File out = new File(dir, name);
        copyFile(src, new FileOutputStream(out));
        return Uri.fromFile(out).toString();
    }

    public static JSONArray saveUnzipped(Context ctx, File zip, String baseName) throws Exception {
        JSONArray arr = new JSONArray();
        String folder = baseName.replaceAll("\\.zip$", "");
        File target = new File(ctx.getCacheDir(), "unz/" + folder);
        target.mkdirs();
        ZipInputStream zis = new ZipInputStream(new FileInputStream(zip));
        ZipEntry e;
        long total = 0;
        while ((e = zis.getNextEntry()) != null) {
            if (e.isDirectory()) continue;
            String nm = e.getName();
            if (nm.contains("..")) continue;
            File out = new File(target, nm.replaceAll("[^A-Za-z0-9._/-]", "_"));
            File parent = out.getParentFile();
            if (parent != null) parent.mkdirs();
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[65536];
            int n;
            while ((n = zis.read(buf)) > 0) {
                fos.write(buf, 0, n); total += n;
                if (total > 300L * 1024 * 1024) throw new Exception("archive too large");
            }
            fos.close();
            String instUri = "";
            if (out.getName().toLowerCase().endsWith(".apk")) {
                try { instUri = keepForInstall(ctx, out); } catch (Throwable ignored) { }
            }
            String uri = "";
            boolean saved = false;
            try { uri = saveToDownloads(ctx, out, out.getName()); saved = true; } catch (Throwable st) { }
            JSONObject o = new JSONObject();
            o.put("name", out.getName());
            o.put("uri", uri.length() > 0 ? uri : instUri);
            o.put("install_uri", instUri);
            o.put("saved", saved);
            o.put("path", "Download/" + out.getName());
            o.put("bytes", out.length());
            o.put("mime", mimeOf(out.getName()));
            arr.put(o);
        }
        zis.close();
        return arr;
    }

    public static String mimeOf(String name) {
        String n = String.valueOf(name).toLowerCase();
        if (n.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (n.endsWith(".zip")) return "application/zip";
        if (n.endsWith(".txt")) return "text/plain";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }

    public static void copyFile(File src, OutputStream os) throws Exception {
        FileInputStream fis = new FileInputStream(src);
        byte[] buf = new byte[65536];
        int n;
        while ((n = fis.read(buf)) > 0) os.write(buf, 0, n);
        os.flush();
        os.close();
        fis.close();
    }
}
