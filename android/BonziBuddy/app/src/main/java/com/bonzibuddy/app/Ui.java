package com.bonzibuddy.app;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;
import java.util.function.IntConsumer;

/** Atalhos para montar telas por código. */
public final class Ui {
    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    public static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final Random RND = new Random();

    private Ui() {}

    public static int dp(float v) { return Math.round(v * Art.D); }

    private static final java.util.ArrayDeque<String> RECENT = new java.util.ArrayDeque<>();

    /** Sorteia evitando o que saiu há pouco. */
    public static String pick(String... options) {
        java.util.List<String> fresh = new java.util.ArrayList<>(java.util.Arrays.asList(options));
        // da mais recente para a mais antiga, enquanto sobrar o que sortear
        for (String old : RECENT) if (fresh.size() > 1) fresh.remove(old);
        String s = fresh.get(RND.nextInt(fresh.size()));
        RECENT.remove(s);
        RECENT.addFirst(s);
        if (RECENT.size() > 300) RECENT.removeLast();
        return s;
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static TextView text(Context c, String s, float sp, int color, int style) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.SANS_SERIF, style);
        return t;
    }

    public static Button button(Context c, String label, float sp, int color, Drawable bg, Runnable action) {
        Button b = new Button(c);
        b.setText(label);
        b.setTextSize(sp);
        b.setTextColor(color);
        b.setAllCaps(false);
        b.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC);
        b.setBackground(bg);
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(3), dp(2), dp(3), dp(2));
        b.setSingleLine();
        b.setOnClickListener(v -> action.run());
        return b;
    }

    /** Barra de título azul de janela do Windows, com botão X. */
    public static LinearLayout titleBar(Context c, String title, int from, int to, Runnable close) {
        LinearLayout r = row(c);
        r.setBackground(Art.of(Art.titleBar(from, to)));
        r.setPadding(dp(8), 0, dp(3), 0);
        TextView t = text(c, title, 13, 0xFFFFFFFF, Typeface.BOLD);
        t.setSingleLine();
        r.addView(t, lp(0, WRAP, 1));
        Button x = button(c, "✕", 13, 0xFF000000, Art.pressable(Art.bevel(0xFFD4D0C8)), close);
        x.setTypeface(Typeface.DEFAULT_BOLD);
        x.setContentDescription("Fechar");
        r.addView(x, lp(dp(34), dp(28), 0));
        return r;
    }

    public static void choose(Context c, String title, String[] items, int checked, IntConsumer onPick) {
        new AlertDialog.Builder(c).setTitle(title)
                .setSingleChoiceItems(items, checked, (d, i) -> {
                    d.dismiss();
                    onPick.accept(i);
                })
                .setNegativeButton("Cancelar", null).show();
    }

    public static void menu(Context c, String title, String[] items, IntConsumer onPick) {
        new AlertDialog.Builder(c).setTitle(title)
                .setItems(items, (d, i) -> onPick.accept(i))
                .setNegativeButton("Fechar", null).show();
    }

    public static void info(Context c, String title, String message) {
        new AlertDialog.Builder(c).setTitle(title).setMessage(message).setPositiveButton("OK", null).show();
    }

    public static void confirm(Context c, String title, String message, Runnable yes) {
        new AlertDialog.Builder(c).setTitle(title).setMessage(message)
                .setPositiveButton("Sim", (d, i) -> yes.run()).setNegativeButton("Não", null).show();
    }

    public static void detach(View v) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    }
}
