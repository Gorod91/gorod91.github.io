package io.github.gorod91.vodsc2tv;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.graphics.Rect;
import android.os.Build;
import android.view.Display;
import android.view.KeyEvent;
import android.view.SurfaceControl;
import android.view.SurfaceControlViewHost;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.FrameLayout;

import java.util.function.UnaryOperator;

/**
 * Disegna la pagina a 3840x2160 anche se l'interfaccia della TV e' a 1920x1080: la WebView sta in una superficie sua,
 * grande il doppio, che il sistema rimpicciolisce solo nelle coordinate. Se la TV esce in 4K i punti restano tutti.
 */
@TargetApi(30)
@SuppressLint("ViewConstructor")
class Grande {
    private static final int L = 3840, A = 2160;

    final SurfaceView vista;
    private final Cornice cornice;
    private SurfaceControlViewHost ospite;

    Grande(Activity a, WebView web, UnaryOperator<KeyEvent> tasto) {
        uscita4k(a);
        cornice = new Cornice(a, tasto);
        cornice.addView(web, new FrameLayout.LayoutParams(L, A));
        vista = new SurfaceView(a);
        vista.setZOrderOnTop(true);
        vista.setFocusable(true);
        vista.setFocusableInTouchMode(true);
        vista.setDefaultFocusHighlightEnabled(false);
        vista.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder h) {
            }

            @Override
            public void surfaceChanged(SurfaceHolder h, int f, int w, int alt) {
                if (ospite == null) {
                    ospite = new SurfaceControlViewHost(a, a.getDisplay(), vista.getHostToken());
                    ospite.setView(cornice, L, A);
                }
                SurfaceControlViewHost.SurfacePackage p = ospite.getSurfacePackage();
                if (p == null) return;
                SurfaceControl c = p.getSurfaceControl();
                try (SurfaceControl.Transaction t = new SurfaceControl.Transaction()) {
                    if (Build.VERSION.SDK_INT >= 33) t.setScale(c, w / (float) L, alt / (float) A);
                    else t.setGeometry(c, new Rect(0, 0, L, A), new Rect(0, 0, w, alt), 0);
                    t.apply();
                }
                vista.setChildSurfacePackage(p);
                web.requestFocus();
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder h) {
            }
        });
    }

    boolean manda(KeyEvent e) {
        return cornice.diretto(e);
    }

    void togli() {
        if (ospite != null) ospite.release();
        ospite = null;
        cornice.removeAllViews();
    }

    /** Se la TV sta uscendo a meno di 4K ma puo' farlo a 60 Hz, lo si chiede. */
    private static void uscita4k(Activity a) {
        Display d = a.getDisplay();
        if (d == null || d.getMode().getPhysicalWidth() >= L) return;
        for (Display.Mode m : d.getSupportedModes()) {
            if (m.getPhysicalWidth() != L || m.getRefreshRate() < 59) continue;
            WindowManager.LayoutParams p = a.getWindow().getAttributes();
            p.preferredDisplayModeId = m.getModeId();
            a.getWindow().setAttributes(p);
            return;
        }
    }

    /** I tasti possono arrivare qui o alla finestra principale, secondo la versione di Android: la regola e' la stessa. */
    private static class Cornice extends FrameLayout {
        private final UnaryOperator<KeyEvent> tasto;

        Cornice(Activity a, UnaryOperator<KeyEvent> tasto) {
            super(a);
            this.tasto = tasto;
        }

        boolean diretto(KeyEvent e) {
            View w = getChildAt(0);
            return w != null && w.dispatchKeyEvent(e);
        }

        @Override
        public boolean dispatchKeyEvent(KeyEvent e) {
            KeyEvent x = tasto.apply(e);
            return x == null || diretto(x);
        }
    }
}
