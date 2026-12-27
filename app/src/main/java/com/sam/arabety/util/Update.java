package com.sam.arabety.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import com.sam.arabety.data.Prefs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Update check against the public GitHub release of this app.
 * The release body carries "versionCode N"; the first .apk asset is the download.
 * This is the only part of the app that uses the INTERNET permission.
 */
public class Update {

    public static final String OWNER = "SAMEHGOBA";
    public static final String REPO = "arabety";
    private static final String API = "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases/latest";
    private static final long EVERY_MS = 6L * 60 * 60 * 1000;

    public interface Cb {
        void done(boolean ok, int remoteCode, String tag, String apkUrl, String message);
    }

    public static int currentCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public static String currentName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean due(Context c) {
        long last = 0;
        try {
            last = Long.parseLong(Prefs.get("update_checked_at", "0"));
        } catch (Exception ignored) {
        }
        return System.currentTimeMillis() - last > EVERY_MS;
    }

    public static String lastCheck(Context c) {
        long last = 0;
        try {
            last = Long.parseLong(Prefs.get("update_checked_at", "0"));
        } catch (Exception ignored) {
        }
        if (last == 0) return "";
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date(last));
    }

    public static void check(final Context c, final Cb cb) {
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                int code = 0;
                String tag = "";
                String apk = "";
                String msg = "";
                String sha = "";
                HttpURLConnection con = null;
                try {
                    URL url = new URL(API);
                    con = (HttpURLConnection) url.openConnection();
                    con.setConnectTimeout(12000);
                    con.setReadTimeout(12000);
                    con.setRequestProperty("Accept", "application/vnd.github+json");
                    con.setRequestProperty("User-Agent", "arabety-android");
                    int rc = con.getResponseCode();
                    if (rc != 200) {
                        msg = rc == 404 ? "مفيش إصدارات منشورة لسه" : "جيت هاب رد بكود " + rc;
                    } else {
                        StringBuilder sb = new StringBuilder();
                        BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                        br.close();
                        JSONObject root = new JSONObject(sb.toString());
                        tag = root.optString("tag_name", "");
                        String body = root.optString("body", "");
                        Matcher m = Pattern.compile("(?i)version\\s*code\\D{0,10}(\\d{1,9})").matcher(body);
                        if (m.find()) {
                            try {
                                code = Integer.parseInt(m.group(1));
                            } catch (Exception ignored) {
                            }
                        }
                        JSONArray assets = root.optJSONArray("assets");
                        if (assets != null) {
                            for (int i = 0; i < assets.length(); i++) {
                                JSONObject a = assets.getJSONObject(i);
                                String name = a.optString("name", "");
                                if (name.toLowerCase().endsWith(".apk")) {
                                    apk = a.optString("browser_download_url", "");
                                    break;
                                }
                            }
                        }
                        if (code == 0 && tagNewer(tag, currentName(app))) {
                            // release body without a versionCode line: fall back to the tag
                            code = currentCode(app) + 1;
                        }
                        Matcher sm = Pattern.compile("(?i)sha-?256\\s*[:：]?\\s*([a-f0-9]{64})").matcher(body);
                        if (sm.find()) sha = sm.group(1).toLowerCase();
                        ok = code > 0 && !apk.isEmpty();
                        if (!ok) msg = "الإصدار الأخير مش فيه رقم نسخة أو ملف APK";
                    }
                } catch (Exception e) {
                    msg = "مش قادر أوصل لجيت هاب";
                } finally {
                    if (con != null) con.disconnect();
                }

                if (ok) {
                    Prefs.set("update_code", String.valueOf(code));
                    Prefs.set("update_tag", tag);
                    Prefs.set("update_url", apk);
                    Prefs.set("update_sha", sha);
                    Prefs.set("update_error", "");
                } else {
                    Prefs.set("update_error", msg);
                }
                Prefs.set("update_checked_at", String.valueOf(System.currentTimeMillis()));
                if (cb != null) cb.done(ok, code, tag, apk, msg);
            }
        }).start();
    }

    /** true when tag (like v1.0.2) is a newer version than current (like 1.0.1) */
    static boolean tagNewer(String tag, String current) {
        try {
            String a = tag == null ? "" : tag.replaceAll("[^0-9.]", "");
            String b = current == null ? "" : current.replaceAll("[^0-9.]", "");
            if (a.isEmpty() || b.isEmpty()) return false;
            String[] pa = a.split("\\.");
            String[] pb = b.split("\\.");
            for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
                int x = i < pa.length && !pa[i].isEmpty() ? Integer.parseInt(pa[i]) : 0;
                int y = i < pb.length && !pb[i].isEmpty() ? Integer.parseInt(pb[i]) : 0;
                if (x > y) return true;
                if (x < y) return false;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static String publishedSha(Context c) {
        return Prefs.get("update_sha", "");
    }

    public interface DownloadCb {
        /** file is null on failure; message says why in Arabic */
        void done(java.io.File file, String message);
    }

    /**
     * Downloads the release apk and refuses it unless its bytes hash to the SHA-256
     * published in the same release body. No hash, or a mismatch, means no install.
     */
    public static void download(final Context c, final DownloadCb cb) {
        final Context app = c.getApplicationContext();
        final String urlStr = Prefs.get("update_url", "");
        final String expected = publishedSha(app);
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (urlStr.isEmpty()) {
                    cb.done(null, "مفيش رابط تنزيل محفوظ. دوّر على تحديث الأول.");
                    return;
                }
                if (expected == null || expected.length() != 64) {
                    cb.done(null, "الإصدار ده مش منشور معاه بصمة SHA-256، ومش هنثبت ملف من غير بصمة.");
                    return;
                }
                HttpURLConnection con = null;
                java.io.File out = null;
                try {
                    java.io.File dir = new java.io.File(app.getCacheDir(), "apk");
                    if (!dir.exists()) dir.mkdirs();
                    out = new java.io.File(dir, "update.apk");
                    con = (HttpURLConnection) new URL(urlStr).openConnection();
                    con.setConnectTimeout(20000);
                    con.setReadTimeout(30000);
                    con.setRequestProperty("User-Agent", "arabety-android");
                    int rc = con.getResponseCode();
                    if (rc != 200) {
                        cb.done(null, "التنزيل فشل (كود " + rc + ")");
                        return;
                    }
                    java.io.InputStream in = con.getInputStream();
                    java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                    fos.close();
                    in.close();

                    String actual = sha256(out);
                    if (actual == null || !actual.equalsIgnoreCase(expected)) {
                        out.delete();
                        cb.done(null, "الملف اللي نزل مش مطابق للبصمة المنشورة، فمش هتثبت. جرّب تاني.");
                        return;
                    }
                    cb.done(out, "");
                } catch (Exception e) {
                    if (out != null) out.delete();
                    cb.done(null, "التنزيل فشل: " + (e.getMessage() == null ? "خطأ في الشبكة" : e.getMessage()));
                } finally {
                    if (con != null) con.disconnect();
                }
            }
        }).start();
    }

    private static String sha256(java.io.File f) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean hasNewer(Context c) {
        int remote = Prefs.getInt("update_code", 0);
        return remote > currentCode(c) && !Prefs.get("update_url", "").isEmpty();
    }
}
