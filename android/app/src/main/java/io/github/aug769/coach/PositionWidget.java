package io.github.aug769.coach;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.net.Uri;
import android.widget.RemoteViews;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Position du jour. Lignes de positions.txt : placement FEN | camp au trait (w/b) | dernier coup (e2e4 ou vide) | partie.coup | légende.
 * L'appli fournit ses propres positions (widget.json) dès qu'elle a été ouverte. Le fichier personnel est ajouté à l'APK après la compilation ; sample.txt sert sinon.
 */
public class PositionWidget extends AppWidgetProvider {
    static final String URL = "https://aug769.github.io/coach-echecs/", NEXT = "io.github.aug769.coach.NEXT";

    @Override public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        if (!NEXT.equals(i.getAction())) return;
        SharedPreferences p = c.getSharedPreferences("w", 0);
        p.edit().putInt("skip", p.getInt("skip", 0) + 1).apply();
        refresh(c);
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, PositionWidget.class));
        if (ids.length > 0) m.updateAppWidget(ids, views(c));
    }

    private static JSONObject status(Context c) {
        try { return new JSONObject(new String(java.nio.file.Files.readAllBytes(new File(c.getFilesDir(), "widget.json").toPath()), StandardCharsets.UTF_8)); } catch (Exception e) { return new JSONObject(); }
    }

    static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setOnClickPendingIntent(R.id.seance, open(c, 1, "#go=seance"));
        v.setOnClickPendingIntent(R.id.next, PendingIntent.getBroadcast(c, 2, new Intent(c, PositionWidget.class).setAction(NEXT), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        PendingIntent go = open(c, 3, "");
        JSONObject st = status(c);
        int due = st.optInt("due", 0);
        v.setTextViewText(R.id.seance, LocalDate.now().toString().equals(st.optString("done")) ? "Séance faite ✓" : "Séance ▸");
        List<String> all = load(c, st);
        if (!all.isEmpty()) {
            long n = LocalDate.now().toEpochDay() + c.getSharedPreferences("w", 0).getInt("skip", 0);
            String[] f = all.get((int) Math.floorMod(n, (long) all.size())).split("\\|", -1);
            boolean black = f[1].equals("b");
            v.setTextViewText(R.id.title, "Trait aux " + (black ? "noirs" : "blancs") + " : trouve le coup");
            v.setTextViewText(R.id.sub, f[4] + (due > 0 ? " · " + due + (due > 1 ? " ouvertures" : " ouverture") + " à revoir" : ""));
            v.setImageViewBitmap(R.id.board, board(c, f[0], black, f[2]));
            go = open(c, 3, "#pos=" + f[3]);
        }
        v.setOnClickPendingIntent(R.id.board, go);
        v.setOnClickPendingIntent(R.id.title, go);
        v.setOnClickPendingIntent(R.id.sub, go);
        return v;
    }

    private static PendingIntent open(Context c, int code, String hash) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(URL + hash)).setClass(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static List<String> load(Context c, JSONObject st) {
        JSONArray a = st.optJSONArray("pos");
        if (a != null && a.length() > 0) {
            List<String> out = new ArrayList<>();
            for (int i = 0; i < a.length(); i++) if (a.optString(i).split("\\|", -1).length == 5) out.add(a.optString(i));
            if (!out.isEmpty()) return out;
        }
        for (String name : new String[] {"positions.txt", "sample.txt"}) {
            List<String> out = new ArrayList<>();
            try (InputStream s = c.getAssets().open(name); BufferedReader r = new BufferedReader(new InputStreamReader(s, StandardCharsets.UTF_8))) {
                for (String l; (l = r.readLine()) != null; ) if (l.split("\\|", -1).length == 5) out.add(l);
            } catch (IOException e) { continue; }
            if (!out.isEmpty()) return out;
        }
        return new ArrayList<>();
    }

    private static Bitmap board(Context c, String fen, boolean flip, String last) {
        final int q = 72, n = q * 8;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas g = new Canvas(b);
        Path round = new Path();
        round.addRoundRect(new RectF(0, 0, n, n), 14, 14, Path.Direction.CW);
        g.clipPath(round);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (int r = 0; r < 8; r++) for (int f = 0; f < 8; f++) {
            p.setColor((r + f) % 2 == 0 ? 0xFFE6CBA0 : 0xFFA8774F);
            g.drawRect(f * q, r * q, (f + 1) * q, (r + 1) * q, p);
        }
        p.setColor(0x6BFFCD28);
        for (int k = 0; k + 2 <= last.length() && k < 4; k += 2) {
            int f = last.charAt(k) - 'a', r = 8 - (last.charAt(k + 1) - '0');
            if (flip) { f = 7 - f; r = 7 - r; }
            g.drawRect(f * q, r * q, (f + 1) * q, (r + 1) * q, p);
        }
        p.setColor(0xFFFFFFFF);
        int[] ids = {R.drawable.wp, R.drawable.wn, R.drawable.wb, R.drawable.wr, R.drawable.wq, R.drawable.wk, R.drawable.bp, R.drawable.bn, R.drawable.bb, R.drawable.br, R.drawable.bq, R.drawable.bk};
        int r = 0, f = 0;
        for (char ch : fen.toCharArray()) {
            if (ch == '/') { r++; f = 0; continue; }
            if (Character.isDigit(ch)) { f += ch - '0'; continue; }
            Bitmap pc = BitmapFactory.decodeResource(c.getResources(), ids["PNBRQKpnbrqk".indexOf(ch)]);
            int x = flip ? 7 - f : f, y = flip ? 7 - r : r;
            g.drawBitmap(pc, null, new RectF(x * q + 2, y * q + 2, (x + 1) * q - 2, (y + 1) * q - 2), p);
            f++;
        }
        return b;
    }
}
