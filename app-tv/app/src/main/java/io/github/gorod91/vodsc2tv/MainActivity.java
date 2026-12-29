package io.github.gorod91.vodsc2tv;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;

/** Una finestra a tutto schermo sulla versione TV del sito: quello che si vede sta tutto online. */
public class MainActivity extends Activity {
    private static final String HOST = "gorod91.github.io";
    private static final String PAGINA = "https://" + HOST + "/vod-sc2/tv/";
    /** Dopo una pausa cosi' lunga la pagina si ricarica, per prendere gli aggiornamenti del sito. */
    private static final long VECCHIA_MS = 30 * 60 * 1000L;

    private WebView web;
    private boolean errore, visibile;
    private long fermaDa;

    @Override
    protected void onCreate(Bundle stato) {
        super.onCreate(stato);
        crea();
    }

    private void crea() {
        web = new WebView(this);
        web.setBackgroundColor(0xff040b19);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setTextZoom(100);
        s.setAllowFileAccess(false);
        // Il nome di Chrome normale: alcuni lettori trattano a parte le finestre dentro le app.
        s.setUserAgentString(s.getUserAgentString().replace("; wv)", ")").replace("Version/4.0 ", "") + " VodSC2TV/1");
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Ponte(), "VodTV");
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, leggi("audio.js"), new HashSet<>(Arrays.asList(
                    "https://player.twitch.tv", "https://www.youtube-nocookie.com", "https://www.youtube.com")));
        }
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                return r.isForMainFrame() && !("https".equals(u.getScheme()) && HOST.equals(u.getHost()));
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) mostraErrore();
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse x) {
                if (r.isForMainFrame()) mostraErrore();
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                // Memoria finita: si riparte dalla pagina. La posizione nel video e' gia' salvata.
                if (v == web) {
                    v.destroy();
                    crea();
                }
                return true;
            }
        });
        setContentView(web);
        web.requestFocus();
        carica();
    }

    private void carica() {
        errore = false;
        acceso(false);
        web.loadUrl(PAGINA);
    }

    private void mostraErrore() {
        errore = true;
        web.post(() -> web.loadDataWithBaseURL(null, "<meta charset=utf-8><body style='margin:0;height:100vh;display:grid;"
                + "place-content:center;text-align:center;background:#040b19;color:#f3f3ea;font:4vh sans-serif'>"
                + "<p>Non riesco a raggiungere il sito.</p><p>Controlla la connessione e premi OK per riprovare.</p>",
                "text/html", "utf-8", null));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER
                || k == KeyEvent.KEYCODE_BUTTON_A;
        if (errore && ok) {
            if (e.getAction() == KeyEvent.ACTION_UP) carica();
            return true;
        }
        if (k == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) indietro();
            return true;
        }
        // Per la pagina OK e' sempre Invio.
        if (ok && k != KeyEvent.KEYCODE_ENTER) {
            return super.dispatchKeyEvent(new KeyEvent(e.getDownTime(), e.getEventTime(), e.getAction(),
                    KeyEvent.KEYCODE_ENTER, e.getRepeatCount()));
        }
        return super.dispatchKeyEvent(e);
    }

    /** Indietro lo decide la pagina; se non ha dove tornare si esce. */
    private void indietro() {
        if (errore) {
            finish();
            return;
        }
        web.evaluateJavascript("!!(window.tvIndietro&&tvIndietro())", r -> {
            if (!"true".equals(r)) finish();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        visibile = true;
        web.onResume();
        if (fermaDa > 0 && SystemClock.elapsedRealtime() - fermaDa > VECCHIA_MS) carica();
        fermaDa = 0;
    }

    @Override
    protected void onStop() {
        super.onStop();
        visibile = false;
        fermaDa = SystemClock.elapsedRealtime();
        WebView w = web;
        w.evaluateJavascript("window.tvPausa&&tvPausa()", r -> {
            if (!visibile && w == web) w.onPause();
        });
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private void acceso(boolean si) {
        if (si) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private String leggi(String nome) {
        try (InputStream i = getAssets().open(nome); ByteArrayOutputStream o = new ByteArrayOutputStream()) {
            byte[] b = new byte[4096];
            for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n);
            return o.toString("UTF-8");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private class Ponte {
        /** La pagina dice se un video sta andando: solo allora la TV non deve spegnersi. */
        @JavascriptInterface
        public void acceso(boolean si) {
            runOnUiThread(() -> MainActivity.this.acceso(si));
        }
    }
}
