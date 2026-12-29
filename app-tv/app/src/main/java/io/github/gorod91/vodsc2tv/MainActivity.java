package io.github.gorod91.vodsc2tv;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.hardware.display.DisplayManager;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import java.util.Locale;

/** Una finestra a tutto schermo sulla versione TV del sito: quello che si vede sta tutto online. */
public class MainActivity extends Activity {
    private static final String HOST = "gorod91.github.io";
    private static final String PAGINA = "https://" + HOST + "/vod-sc2/tv/";
    /** Dopo una pausa cosi' lunga la pagina si ricarica, per prendere gli aggiornamenti del sito. */
    private static final long VECCHIA_MS = 30 * 60 * 1000L;

    private WebView web;
    private Grande grande;
    private boolean errore, visibile;
    private long fermaDa;

    @Override
    protected void onCreate(Bundle stato) {
        super.onCreate(stato);
        if (!getResources().getBoolean(R.bool.quattrok) || Build.VERSION.SDK_INT < 30 || !Grande.chiedi4k(this)) {
            crea();
            return;
        }
        // La TV sta passando a 4K: si parte a cambio fatto, cosi' la pagina nasce gia' della misura giusta.
        DisplayManager d = getSystemService(DisplayManager.class);
        Handler h = new Handler(Looper.getMainLooper());
        DisplayManager.DisplayListener[] l = new DisplayManager.DisplayListener[1];
        Runnable via = () -> {
            d.unregisterDisplayListener(l[0]);
            h.removeCallbacksAndMessages(null);
            if (web == null && !isDestroyed()) crea();
        };
        l[0] = new DisplayManager.DisplayListener() {
            @Override
            public void onDisplayAdded(int id) {
            }

            @Override
            public void onDisplayRemoved(int id) {
            }

            @Override
            public void onDisplayChanged(int id) {
                if (!Grande.uscita4k(MainActivity.this)) return;
                h.removeCallbacksAndMessages(null);
                h.postDelayed(via, 700);
            }
        };
        d.registerDisplayListener(l[0], h);
        h.postDelayed(via, 4000);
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
            WebViewCompat.addDocumentStartJavaScript(web, leggi("youtube.js").replaceFirst("= SENZA_CHIP;", "= " + senzaChip() + ";"),
                    new HashSet<>(Arrays.asList("https://www.youtube-nocookie.com", "https://www.youtube.com")));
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
        if (grande != null) grande.togli();
        grande = null;
        // Se la finestra e' gia' a 3840 punti basta la WebView normale; se resta a 1920 serve la superficie grande.
        if (getResources().getBoolean(R.bool.quattrok) && Build.VERSION.SDK_INT >= 30 && !Grande.finestra4k(this)) {
            grande = new Grande(this, web, this::tasto);
            setContentView(grande.vista);
            grande.vista.requestFocus();
        } else setContentView(web);
        web.requestFocus();
        carica();
    }

    private void carica() {
        errore = false;
        acceso(false);
        web.loadUrl(pagina());
    }

    /** Nelle versioni di prova si puo' aprire la pagina col video finto dentro l'app. */
    private String pagina() {
        boolean prova = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        return prova && getIntent().getBooleanExtra("video", false) ? "file:///android_asset/video.html" : PAGINA;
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
        KeyEvent x = tasto(e);
        return x == null || (grande != null ? grande.manda(x) : super.dispatchKeyEvent(x));
    }

    /** Il tasto da passare alla pagina, o null se e' gia' stato usato qui. */
    private KeyEvent tasto(KeyEvent e) {
        if (web == null) return e;
        int k = e.getKeyCode();
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER
                || k == KeyEvent.KEYCODE_BUTTON_A;
        if (errore && ok) {
            if (e.getAction() == KeyEvent.ACTION_UP) carica();
            return null;
        }
        if (k == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) indietro();
            return null;
        }
        // Per la pagina OK e' sempre Invio.
        if (ok && k != KeyEvent.KEYCODE_ENTER) {
            return new KeyEvent(e.getDownTime(), e.getEventTime(), e.getAction(),
                    KeyEvent.KEYCODE_ENTER, e.getRepeatCount());
        }
        return e;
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
        if (web == null) return;
        web.onResume();
        if (fermaDa > 0 && SystemClock.elapsedRealtime() - fermaDa > VECCHIA_MS) carica();
        fermaDa = 0;
    }

    @Override
    protected void onStop() {
        super.onStop();
        visibile = false;
        if (web == null) return;
        fermaDa = SystemClock.elapsedRealtime();
        WebView w = web;
        w.evaluateJavascript("window.tvPausa&&tvPausa()", r -> {
            if (!visibile && w == web) w.onPause();
        });
    }

    @Override
    protected void onDestroy() {
        if (grande != null) grande.togli();
        if (web != null) web.destroy();
        super.onDestroy();
    }

    private void acceso(boolean si) {
        if (si) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** I formati che questa TV legge solo col processore, a scatti: elenco per youtube.js. L'H.264 resta sempre. */
    private static String senzaChip() {
        StringBuilder b = new StringBuilder("[");
        if (!conChip("video/av01")) b.append("'av01',");
        if (!conChip("video/x-vnd.on2.vp9")) b.append("'vp9',");
        return b.append("]").toString();
    }

    private static boolean conChip(String tipo) {
        for (MediaCodecInfo c : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
            if (c.isEncoder()) continue;
            String n = c.getName().toLowerCase(Locale.ROOT);
            boolean chip = Build.VERSION.SDK_INT >= 29 ? c.isHardwareAccelerated()
                    : !n.startsWith("omx.google.") && !n.startsWith("c2.android.");
            if (!chip) continue;
            for (String t : c.getSupportedTypes()) {
                if (!t.equalsIgnoreCase(tipo)) continue;
                MediaCodecInfo.VideoCapabilities v = c.getCapabilitiesForType(t).getVideoCapabilities();
                if (v != null && v.areSizeAndRateSupported(1920, 1080, 60)) return true;
            }
        }
        return false;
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
        /** Vero solo nell'app "VOD SC2 4K" quando la pagina e' disegnata a 3840x2160. */
        @JavascriptInterface
        public boolean quattroK() {
            return grande != null || getResources().getBoolean(R.bool.quattrok) && Build.VERSION.SDK_INT >= 30
                    && Grande.finestra4k(MainActivity.this);
        }

        /** Per capire cosa fa la TV: uscita HDMI in corso, misura dell'interfaccia, versione di Android. */
        @JavascriptInterface
        public String schermo() {
            android.view.Display.Mode m = getWindowManager().getDefaultDisplay().getMode();
            android.util.DisplayMetrics d = getResources().getDisplayMetrics();
            return "uscita " + m.getPhysicalWidth() + "×" + m.getPhysicalHeight() + " a " + Math.round(m.getRefreshRate())
                    + " Hz, interfaccia " + d.widthPixels + "×" + d.heightPixels + ", Android " + Build.VERSION.RELEASE
                    + (grande != null ? ", superficie grande" : ", finestra normale");
        }

        /** Dalla 2 c'e' youtube.js: qualita' vera e formati leggeri. */
        @JavascriptInterface
        public int versione() {
            return 2;
        }

        /** La pagina dice se un video sta andando: solo allora la TV non deve spegnersi. */
        @JavascriptInterface
        public void acceso(boolean si) {
            runOnUiThread(() -> MainActivity.this.acceso(si));
        }
    }
}
