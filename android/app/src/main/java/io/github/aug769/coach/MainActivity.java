package io.github.aug769.coach;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.webkit.WebViewAssetLoader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collections;

/**
 * Le coach, embarqué dans l'appli. Ses fichiers viennent de l'APK mais gardent l'adresse du site, que Google connaît
 * pour la connexion à Drive. Tout autre lien s'ouvre dans le navigateur : le pont CoachApp n'est visible que du coach.
 */
public class MainActivity extends Activity {
    static final String HOST = "aug769.github.io", PATH = "/coach-echecs/", URL = "https://" + HOST + PATH;
    private static final int OPEN = 1, SAVE = 2;
    private WebView web;
    private ValueCallback<Uri[]> chooser;
    private String toSave;
    private volatile File version;
    private boolean touched;
    private long left, checked;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        version = Maj.active(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getColor(R.color.wood));
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            }
            v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            return in.consumeSystemWindowInsets();
        });
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.wood));
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "CoachApp");
        WebViewAssetLoader files = new WebViewAssetLoader.Builder().setDomain(HOST).addPathHandler(PATH, this::file).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return files.shouldInterceptRequest(r.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (ours(r.getUrl())) return false;
                browse(r.getUrl());
                return true;
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { recreate(); return true; }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (chooser != null) chooser.onReceiveValue(null);
                chooser = cb;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try { startActivityForResult(i, OPEN); } catch (ActivityNotFoundException e) { chooser = null; return false; }
                return true;
            }
            // Les liens target=_blank ouvrent le navigateur
            @Override public boolean onCreateWindow(WebView v, boolean dialog, boolean gesture, android.os.Message msg) { return false; }
        });
        web.loadUrl(target(getIntent()));
    }

    private static boolean ours(Uri u) { return "https".equals(u.getScheme()) && HOST.equals(u.getHost()) && u.getPath() != null && u.getPath().startsWith(PATH); }

    /** Adresse à ouvrir : accueil, lien direct du widget (#…) ou retour de Google (?code=…). */
    private static String target(Intent i) {
        Uri u = i == null ? null : i.getData();
        if (u == null) return URL;
        if ("coachechecs".equals(u.getScheme())) return u.getEncodedQuery() == null ? URL : URL + "?" + u.getEncodedQuery();
        String f = u.getEncodedFragment();
        return ours(u) && f != null && f.matches("(go|pos)=[\\w.]{1,40}") ? URL + "#" + f : URL;
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (i.getData() != null) web.loadUrl(target(i)); // un simple # ne recharge pas la page : le coach suit hashchange
    }

    /** Cherche une mise à jour au plus une fois par heure. Elle s'affiche aussitôt si l'écran n'a pas été touché, sinon à l'ouverture suivante ou au retour après 10 minutes. */
    @Override protected void onStart() {
        super.onStart();
        long t = SystemClock.elapsedRealtime();
        File ready = Maj.active(this);
        if (left > 0 && t - left > 600000 && ready != null && !ready.equals(version)) { recreate(); return; }
        if (checked > 0 && t - checked < 3600000) return;
        checked = t;
        look(0);
    }

    /** Le réseau n'est pas toujours là dès l'ouverture : nouvel essai après 5, 20 puis 60 secondes. */
    private void look(int tries) {
        new Thread(() -> {
            int r = Maj.check(getApplicationContext(), URL, version);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (r == Maj.READY) updated();
                else if (r == Maj.FAILED && tries < 3) web.postDelayed(() -> { if (!isDestroyed()) look(tries + 1); }, new long[] {5000, 20000, 60000}[tries]);
                else if (r == Maj.FAILED) checked = 0; // réessaie au prochain retour dans l'appli
            });
        }).start();
    }

    private void updated() {
        if (touched || getIntent().getData() != null) { toast("Nouvelle version du coach prête : elle s'affichera à la prochaine ouverture"); return; }
        version = Maj.active(this);
        web.reload();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) { touched = true; return super.dispatchTouchEvent(e); }

    @Override protected void onStop() { super.onStop(); left = SystemClock.elapsedRealtime(); }

    private WebResourceResponse file(String path) {
        String p = path.isEmpty() ? "index.html" : path, ext = p.substring(p.lastIndexOf('.') + 1);
        String type = ext.equals("html") ? "text/html" : ext.equals("js") ? "text/javascript" : ext.equals("json") ? "application/json" : ext.equals("wasm") ? "application/wasm" : "text/plain";
        try {
            InputStream in = p.equals("sauvegarde.json") ? getAssets().open(p) : Maj.open(this, version, p);
            return new WebResourceResponse(type, ext.equals("wasm") ? null : "utf-8", in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", Collections.emptyMap(), new java.io.ByteArrayInputStream(new byte[0]));
        }
    }

    private void browse(Uri u) {
        if (!"https".equals(u.getScheme()) && !"http".equals(u.getScheme()) && !"mailto".equals(u.getScheme())) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException e) { toast("Aucun navigateur trouvé"); }
    }

    private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req == OPEN && chooser != null) {
            Uri[] out = null;
            if (res == RESULT_OK && d != null) {
                ClipData c = d.getClipData();
                if (c != null) { out = new Uri[c.getItemCount()]; for (int i = 0; i < out.length; i++) out[i] = c.getItemAt(i).getUri(); }
                else if (d.getData() != null) out = new Uri[] {d.getData()};
            }
            chooser.onReceiveValue(out);
            chooser = null;
        } else if (req == SAVE) {
            String t = toSave;
            toSave = null;
            if (res != RESULT_OK || d == null || d.getData() == null || t == null) return;
            try (OutputStream o = getContentResolver().openOutputStream(d.getData(), "wt")) { o.write(t.getBytes(StandardCharsets.UTF_8)); toast("Fichier enregistré"); } catch (Exception e) { toast("Le fichier n'a pas pu être enregistré"); }
        }
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    @Override protected void onDestroy() { ((FrameLayout) web.getParent()).removeView(web); web.destroy(); super.onDestroy(); }

    private class Bridge {
        @JavascriptInterface public void openUrl(String u) { runOnUiThread(() -> browse(Uri.parse(u))); }
        @JavascriptInterface public void copy(String t) { runOnUiThread(() -> getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Coach échecs", t))); }
        @JavascriptInterface public void saveFile(String name, String text) {
            runOnUiThread(() -> {
                toSave = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(name.endsWith(".json") ? "application/json" : "text/plain").putExtra(Intent.EXTRA_TITLE, name);
                try { startActivityForResult(i, SAVE); } catch (ActivityNotFoundException e) { toast("Aucune appli de fichiers trouvée"); }
            });
        }
        @JavascriptInterface public void setWidget(String json) {
            try {
                File t = new File(getFilesDir(), "widget.tmp");
                Files.write(t.toPath(), json.getBytes(StandardCharsets.UTF_8));
                Files.move(t.toPath(), new File(getFilesDir(), "widget.json").toPath(), StandardCopyOption.REPLACE_EXISTING);
                PositionWidget.refresh(getApplicationContext());
            } catch (IOException e) { /* le widget garde son contenu */ }
        }
    }
}
