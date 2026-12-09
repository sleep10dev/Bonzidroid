package com.bonzibuddy.app;

import static com.bonzibuddy.app.Ui.MATCH;
import static com.bonzibuddy.app.Ui.WRAP;
import static com.bonzibuddy.app.Ui.dp;
import static com.bonzibuddy.app.Ui.lp;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/** Speedup sem truque: mede a Internet de verdade e limpa os arquivos temporários do app. */
public class SpeedupActivity extends Activity {
    private static final String TEST = "https://speed.cloudflare.com/__down?bytes=";
    private static final int BYTES = 3_000_000;
    private static final Locale PT = new Locale("pt", "BR");

    private Skin skin;
    private TextView net, space, memory;
    private Button testButton;
    private BonziBar bonzi;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        skin = Skin.current(this);
        BonziVoice.init(this, null);
        LinearLayout win = Ui.column(this);
        win.setBackground(Art.of(Art.bevel(skin.frame)));
        win.setPadding(dp(3), dp(3), dp(3), dp(3));
        win.addView(Ui.titleBar(this, "Speedup", skin.titleFrom, skin.titleTo, this::finish), lp(MATCH, dp(30), 0));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Art.of(Art.sunken(skin.panel)));
        LinearLayout box = Ui.column(this);
        box.setPadding(dp(10), dp(6), dp(10), dp(10));
        net = section(box, "Velocidade da Internet");
        net.setText("Ainda não medi. O teste baixa cerca de 3 MB.");
        testButton = button(box, "Medir a Internet", this::measure);
        space = section(box, "Arquivos temporários do app");
        button(box, "Acelerar (limpar)", this::clean);
        memory = section(box, "Memória do celular");
        scroll.addView(box);
        win.addView(scroll, lp(MATCH, 0, 1));
        bonzi = new BonziBar(this);
        win.addView(bonzi, lp(MATCH, dp(96), 0));
        setContentView(win);
        refresh();
        bonzi.say("Vamos dar uma acelerada por aqui!", true);
    }

    private TextView section(LinearLayout box, String title) {
        TextView h = Ui.text(this, title, 16, skin.label, Typeface.BOLD);
        h.setPadding(0, dp(12), 0, dp(4));
        box.addView(h);
        TextView t = Ui.text(this, "", 15, 0xFF000000, Typeface.NORMAL);
        box.addView(t, lp(MATCH, WRAP, 0));
        return t;
    }

    private Button button(LinearLayout box, String label, Runnable action) {
        Button b = Ui.button(this, label, 15, skin.plankText, Art.pressable(skin.plank), action);
        LinearLayout.LayoutParams p = lp(MATCH, dp(42), 0);
        p.topMargin = dp(6);
        box.addView(b, p);
        return b;
    }

    private void refresh() {
        space.setText("Ocupando " + size(used(getCacheDir())) + ".");
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);
        memory.setText(size(m.availMem) + " livres de " + size(m.totalMem) + ". O próprio Android cuida dela.");
    }

    private void clean() {
        long before = used(getCacheDir());
        WebView w = new WebView(this);
        w.clearCache(true);
        w.destroy();
        wipe(getCacheDir());
        refresh();
        long freed = Math.max(0, before - used(getCacheDir()));
        bonzi.say(freed < 1024 ? "Já estava tudo limpinho!" : "Pronto! Liberei " + size(freed) + ".", true);
    }

    private void measure() {
        testButton.setEnabled(false);
        net.setText("Medindo...");
        new Thread(() -> {
            String result;
            boolean ok = false;
            try {
                long t = System.nanoTime();
                download(1);
                double open = (System.nanoTime() - t) / 1e6;
                double[] r = download(BYTES);
                result = String.format(PT, "Download: %.1f Mbps\nResposta: %.0f ms", r[0] * 8 / 1e6 / r[1], open);
                ok = true;
            } catch (IOException e) {
                result = "Não consegui medir. Confira a conexão e tente de novo.";
            }
            String shown = result;
            boolean good = ok;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                testButton.setEnabled(true);
                net.setText(shown);
                bonzi.say(good ? "Medi! Dá uma olhada na sua velocidade." : "Ih, a Internet não respondeu.", true);
            });
        }).start();
    }

    /** Devolve {bytes, segundos}. */
    private static double[] download(int bytes) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(TEST + bytes).openConnection();
        try {
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setUseCaches(false);
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            long start = System.nanoTime(), total = 0;
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[16384];
                for (int n; (n = in.read(buf)) > 0; ) {
                    total += n;
                    if (System.nanoTime() - start > 20e9) break;
                }
            }
            return new double[]{total, Math.max(1e-3, (System.nanoTime() - start) / 1e9)};
        } finally {
            c.disconnect();
        }
    }

    private static long used(File f) {
        File[] in = f.listFiles();
        if (in == null) return f.length();
        long sum = 0;
        for (File x : in) sum += used(x);
        return sum;
    }

    private static void wipe(File dir) {
        File[] in = dir.listFiles();
        if (in == null) return;
        for (File x : in) {
            wipe(x);
            x.delete();
        }
    }

    private static String size(long b) {
        return b < 1 << 20 ? String.format(PT, "%.0f KB", b / 1024.0)
                : b < 1 << 30 ? String.format(PT, "%.1f MB", b / 1048576.0)
                : String.format(PT, "%.1f GB", b / 1073741824.0);
    }

    @Override
    protected void onStop() {
        super.onStop();
        BonziVoice.stop();
    }
}
