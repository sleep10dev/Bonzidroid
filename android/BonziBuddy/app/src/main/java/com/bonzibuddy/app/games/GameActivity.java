package com.bonzibuddy.app.games;

import static com.bonzibuddy.app.Ui.MATCH;
import static com.bonzibuddy.app.Ui.WRAP;
import static com.bonzibuddy.app.Ui.dp;
import static com.bonzibuddy.app.Ui.lp;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.bonzibuddy.app.Art;
import com.bonzibuddy.app.BonziBar;
import com.bonzibuddy.app.BonziVoice;
import com.bonzibuddy.app.Skin;
import com.bonzibuddy.app.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Moldura comum dos jogos: placa com o nome, tabuleiro, botões e o Bonzi dando palpite. */
abstract class GameActivity extends Activity {
    protected final Handler handler = new Handler(Looper.getMainLooper());
    protected final Random rnd = new Random();
    protected BonziBar bonzi;
    private final List<Button> buttons = new ArrayList<>();
    private boolean resumed;
    private final Runnable clock = new Runnable() {
        @Override public void run() {
            onSecond();
            handler.postDelayed(this, 1000);
        }
    };

    abstract String title();
    abstract View board();
    abstract Art.Painter titlePainter();
    abstract Art.Painter background();
    abstract Art.Painter buttonPainter();
    abstract int buttonColor();
    abstract void addButtons();
    /** Frase ao tocar no Bonzi. */
    abstract String chatter();
    /** Salva a partida em andamento. */
    abstract void saveGame();
    void onSecond() {}

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        BonziVoice.init(this, null);
        bonzi = new BonziBar(this);
        bonzi.face.setOnClickListener(v -> say(chatter()));
    }

    /** Monta (ou remonta, ao girar) a tela; o tabuleiro é reaproveitado. */
    protected void layout() {
        Configuration cfg = getResources().getConfiguration();
        boolean land = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        View board = board();
        Ui.detach(board);
        Ui.detach(bonzi);
        buttons.clear();
        addButtons();

        LinearLayout root = Ui.column(this);
        root.setBackground(Art.of(background()));
        LinearLayout head = Ui.row(this);
        head.setBackground(Art.of((c, w, h) -> {
            titlePainter().paint(c, w, h);
            Art.sign(c, title(), w / 2f, h / 2f, Math.min(h * .52f, w * .075f), 0xFFFFE92E, 0xFF3A2008);
        }));
        head.setContentDescription(title());
        head.addView(new View(this), lp(0, MATCH, 1));
        Button x = Ui.button(this, "✕", 14, 0xFF000000, Art.pressable(Art.bevel(0xFFD4D0C8)), this::finish);
        x.setTypeface(Typeface.DEFAULT_BOLD);
        x.setContentDescription("Sair do jogo");
        LinearLayout.LayoutParams xp = lp(dp(36), dp(30), 0);
        xp.rightMargin = dp(6);
        head.addView(x, xp);
        root.addView(head, lp(MATCH, dp(land ? 38 : 48), 0));

        LinearLayout grid = Ui.column(this);
        int per = land ? 2 : buttons.size() <= 4 ? buttons.size() : (buttons.size() + 1) / 2;
        for (int i = 0; i < buttons.size(); i += per) {
            LinearLayout r = Ui.row(this);
            for (int k = i; k < Math.min(i + per, buttons.size()); k++) {
                LinearLayout.LayoutParams p = lp(0, dp(42), 1);
                p.setMargins(dp(2), dp(2), dp(2), dp(2));
                r.addView(buttons.get(k), p);
            }
            grid.addView(r, lp(MATCH, WRAP, 0));
        }

        if (land) {
            LinearLayout mid = Ui.row(this);
            mid.addView(board, lp(0, MATCH, 1));
            LinearLayout side = Ui.column(this);
            ScrollView scroll = new ScrollView(this);
            scroll.addView(grid);
            side.addView(scroll, lp(MATCH, 0, 1));
            side.addView(bonzi, lp(MATCH, WRAP, 0));
            mid.addView(side, lp(dp(230), MATCH, 0));
            root.addView(mid, lp(MATCH, 0, 1));
        } else {
            root.addView(board, lp(MATCH, 0, 1));
            root.addView(grid, lp(MATCH, WRAP, 0));
            root.addView(bonzi, lp(MATCH, WRAP, 0));
        }
        setContentView(root);
    }

    protected Button addButton(String label, Runnable action) {
        Button b = Ui.button(this, label, 13, buttonColor(), Art.pressable(buttonPainter()), action);
        if (buttonColor() != 0xFF000000) b.setShadowLayer(3, 0, 1, 0xFF000000);
        buttons.add(b);
        return b;
    }

    protected boolean audio() { return Skin.prefs(this).getBoolean("gameAudio", true); }

    protected void toggleAudio() {
        boolean on = !audio();
        Skin.prefs(this).edit().putBoolean("gameAudio", on).apply();
        if (!on) BonziVoice.stop();
        say(on ? "Oba, posso falar de novo!" : "Tá bom, vou falar baixinho...");
    }

    protected void say(String... options) {
        if (isFinishing()) return;
        bonzi.say(Ui.pick(options), audio() && resumed);
    }

    /** Fala só de vez em quando, para não cansar. */
    protected void sometimes(double chance, String... options) {
        if (rnd.nextDouble() < chance) say(options);
    }

    static String clockText(long s) {
        return String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        layout();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        handler.postDelayed(clock, 1000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        handler.removeCallbacks(clock);
        BonziVoice.stop();
        saveGame();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
