package io.github.aug769.coach;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Mise à jour du coach : reprend les pages du site quand elles ont changé, pour la prochaine ouverture.
 * Une version est un dossier files/maj/<n>, utilisé seulement une fois complet. Sans réseau, l'appli garde ce qu'elle a.
 * Stockfish n'en fait pas partie : le changer demande un nouvel APK.
 */
final class Maj {
    static final String[] FILES = {"index.html", "chess.js", "qrcode.js", "openings.json"};
    static final int FAILED = -1, SAME = 0, READY = 1;
    private static final int MAX = 8 << 20;
    private static final Object NETWORK = new Object(); // séparé de active(), appelé par le fil principal : le réseau ne doit jamais figer l'écran

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("maj", 0); }

    /** Version prête à l'emploi, ou null pour celle de l'APK. Un nouvel APK repart de ses propres fichiers. */
    static synchronized File active(Context c) {
        SharedPreferences p = prefs(c);
        if (p.getLong("apk", 0) != installed(c)) p.edit().clear().putLong("apk", installed(c)).commit();
        String n = p.getString("dir", null);
        File d = n == null ? null : new File(new File(c.getFilesDir(), "maj"), n);
        return d != null && d.isDirectory() ? d : null;
    }

    private static long installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime; } catch (Exception e) { return -1; }
    }

    static InputStream open(Context c, File version, String name) throws IOException {
        if (version != null && Arrays.asList(FILES).contains(name)) {
            File f = new File(version, name);
            if (f.isFile()) return new FileInputStream(f);
        }
        return c.getAssets().open("site/" + name);
    }

    /** Cherche une version plus récente. À appeler hors du fil principal. Renvoie READY, SAME ou FAILED (réseau absent ou réponse incomplète). */
    static int check(Context c, String base, File inUse) {
        synchronized (NETWORK) { return download(c, base, inUse); }
    }

    private static int download(Context c, String base, File inUse) {
        long t0 = System.currentTimeMillis();
        File now = active(c), root = new File(c.getFilesDir(), "maj");
        SharedPreferences p = prefs(c);
        Map<String, byte[]> fresh = new HashMap<>();
        SharedPreferences.Editor e = p.edit();
        try {
            for (String name : FILES) {
                HttpURLConnection h = (HttpURLConnection) new URL(base + name).openConnection();
                try {
                    h.setConnectTimeout(15000);
                    h.setReadTimeout(30000);
                    h.setInstanceFollowRedirects(false);
                    h.setUseCaches(false);
                    String tag = p.getString("tag " + name, null);
                    if (tag != null) h.setRequestProperty("If-None-Match", tag);
                    int code = h.getResponseCode();
                    Log.i("CoachMaj", name + " " + code + " après " + (System.currentTimeMillis() - t0) + " ms");
                    if (code == 304) continue;
                    if (code != 200) return FAILED;
                    byte[] b = read(h.getInputStream());
                    if (!complete(name, b)) return FAILED;
                    e.putString("tag " + name, h.getHeaderField("ETag"));
                    if (!Arrays.equals(b, read(open(c, now, name)))) fresh.put(name, b);
                } finally { h.disconnect(); }
            }
            if (fresh.isEmpty()) { e.apply(); return SAME; }
            File next = new File(root, String.valueOf(System.currentTimeMillis()));
            if (!next.mkdirs()) return FAILED;
            for (String name : FILES) {
                byte[] b = fresh.get(name);
                Files.write(new File(next, name).toPath(), b != null ? b : read(open(c, now, name)));
            }
            e.putString("dir", next.getName()).commit();
            Log.i("CoachMaj", "prête après " + (System.currentTimeMillis() - t0) + " ms");
            File[] old = root.listFiles();
            if (old != null) for (File d : old) if (!d.equals(next) && !d.equals(inUse)) { for (String name : FILES) new File(d, name).delete(); d.delete(); }
            return READY;
        } catch (IOException x) { Log.i("CoachMaj", "abandon après " + (System.currentTimeMillis() - t0) + " ms : " + x); return FAILED; }
    }

    /** Une page coupée en route ne doit jamais remplacer une version qui marche. */
    private static boolean complete(String name, byte[] b) {
        String s = new String(b, StandardCharsets.UTF_8).trim();
        if (name.equals("index.html")) return s.contains("CoachApp") && s.endsWith("</html>");
        return name.endsWith(".json") ? s.startsWith("{") && s.endsWith("}") || s.startsWith("[") && s.endsWith("]") : s.length() > 1000;
    }

    private static byte[] read(InputStream in) throws IOException {
        try (InputStream i = in) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int n; (n = i.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > MAX) throw new IOException("trop gros"); }
            return o.toByteArray();
        }
    }
}
