package com.bonzibuddy.app;

import static com.bonzibuddy.app.Ui.MATCH;
import static com.bonzibuddy.app.Ui.WRAP;
import static com.bonzibuddy.app.Ui.dp;
import static com.bonzibuddy.app.Ui.lp;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.IntConsumer;

/** Caixa "Opções do Bonzi" no estilo do Windows: prévia, personagem, skin, fundo e OK/Cancelar/Aplicar. */
public class OptionsActivity extends Activity {
    private int character, skin, scene, voice, speed, pitch;
    private FrameLayout preview;
    private Button apply;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Bundle s = state;
        character = s != null ? s.getInt("character") : Skin.character(this);
        skin = s != null ? s.getInt("skin") : Skin.skin(this);
        scene = s != null ? s.getInt("scene") : Skin.scene(this);
        voice = s != null ? s.getInt("voice") : BonziVoice.voice(this);
        speed = s != null ? s.getInt("speed") : BonziVoice.speed(this);
        pitch = s != null ? s.getInt("pitch") : BonziVoice.pitch(this);
        BonziVoice.init(this, null);

        LinearLayout win = Ui.column(this);
        win.setBackground(Art.of(Art.bevel(0xFFD4D0C8)));
        win.setPadding(dp(3), dp(3), dp(3), dp(3));
        win.addView(Ui.titleBar(this, "Opções do Bonzi", 0xFF0A246A, 0xFFA6CAF0, this::finish), lp(MATCH, dp(30), 0));

        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(land ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        body.setPadding(dp(6), dp(6), dp(6), dp(6));

        preview = new FrameLayout(this);
        preview.setBackground(Art.of(Art.sunken(0xFF808080)));
        preview.setPadding(dp(2), dp(2), dp(2), dp(2));
        preview.setContentDescription("Prévia");
        body.addView(preview, land ? lp(0, MATCH, 1) : lp(MATCH, dp(220), 0));

        ScrollView scroll = new ScrollView(this);
        LinearLayout groups = Ui.column(this);
        group(groups, "Personagem", Skin.CHARACTERS, character, i -> character = i);
        group(groups, "Skin da janela", Skin.NAMES, skin, i -> skin = i);
        group(groups, "Fundo", Skin.SCENES, scene, i -> scene = i);
        group(groups, "Voz", BonziVoice.NAMES, voice, i -> voice = i);
        group(groups, "Velocidade da fala", BonziVoice.SPEEDS, speed, i -> speed = i);
        group(groups, "Tom da voz", BonziVoice.PITCHES, pitch, i -> pitch = i);
        dialogButton(groups, "Ouvir", () -> BonziVoice.speak(Persona.voiced(character, "Oi! Eu sou o Bonzi. É assim que eu falo!"), character, voice, speed, pitch));
        scroll.addView(groups);
        body.addView(scroll, land ? lp(0, MATCH, 1) : lp(MATCH, 0, 1));
        win.addView(body, lp(MATCH, 0, 1));

        LinearLayout buttons = Ui.row(this);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(dp(6), dp(4), dp(6), dp(6));
        dialogButton(buttons, "OK", () -> {
            save();
            finish();
        });
        dialogButton(buttons, "Cancelar", this::finish);
        apply = dialogButton(buttons, "Aplicar", () -> {
            save();
            refresh();
        });
        win.addView(buttons, lp(MATCH, WRAP, 0));
        setContentView(win);
        refresh();
    }

    private Button dialogButton(LinearLayout box, String label, Runnable action) {
        Button b = Ui.button(this, label, 14, 0xFF000000, Art.pressable(Art.bevel(0xFFD4D0C8)), action);
        b.setTypeface(Typeface.DEFAULT);
        LinearLayout.LayoutParams p = lp(dp(96), dp(40), 0);
        p.leftMargin = dp(6);
        box.addView(b, p);
        return b;
    }

    private void group(LinearLayout box, String title, String[] names, int checked, IntConsumer pick) {
        TextView t = Ui.text(this, title, 14, 0xFF000000, Typeface.BOLD);
        t.setPadding(dp(4), dp(8), 0, 0);
        box.addView(t);
        RadioGroup g = new RadioGroup(this);
        g.setPadding(dp(8), 0, 0, dp(4));
        g.setBackground(Art.of((c, w, h) -> c.drawLine(0, h - 1, w, h - 1, Art.line(0xFF808080, 1))));
        for (int i = 0; i < names.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setId(1000 + i);
            r.setText(names[i]);
            r.setTextColor(0xFF000000);
            r.setTextSize(14);
            r.setSaveEnabled(false);
            g.addView(r, new RadioGroup.LayoutParams(MATCH, dp(40)));
        }
        g.check(1000 + checked);
        g.setOnCheckedChangeListener((v, id) -> {
            pick.accept(id - 1000);
            refresh();
        });
        box.addView(g, lp(MATCH, WRAP, 0));
    }

    private void refresh() {
        preview.removeAllViews();
        Skin s = Skin.ALL[skin];
        LinearLayout desk = Ui.row(this);
        desk.setGravity(Gravity.BOTTOM);
        desk.setBackground(Art.of(Art.scene(scene)));
        desk.setPadding(dp(8), dp(8), dp(8), dp(8));

        LinearLayout who = Ui.column(this);
        who.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView b = Ui.text(this, Persona.PREVIEW[character], 12, 0xFF000000, Typeface.NORMAL);
        b.setBackground(new BalloonDrawable(BalloonDrawable.DOWN));
        who.addView(b, lp(WRAP, WRAP, 0));
        who.addView(BonziBar.character(this, character), lp(dp(100), dp(118), 0));
        desk.addView(who, lp(0, WRAP, 1));

        LinearLayout mini = Ui.column(this);
        mini.setBackground(Art.of(Art.bevel(s.frame)));
        mini.setPadding(dp(2), dp(2), dp(2), dp(2));
        TextView title = Ui.text(this, " BonziWORLD", 11, 0xFFFFFFFF, Typeface.BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setBackground(Art.of(Art.titleBar(s.titleFrom, s.titleTo)));
        mini.addView(title, lp(MATCH, dp(20), 0));
        TextView head = Ui.text(this, "", 10, 0, Typeface.NORMAL);
        head.setBackground(Art.of(s.header));
        mini.addView(head, lp(MATCH, dp(24), 0));
        LinearLayout mid = Ui.row(this);
        LinearLayout planks = Ui.column(this);
        for (String n : new String[]{"Início", "Jogos", "Viagens"}) {
            planks.addView(miniLabel(n, s.plankText, s.plank), lp(MATCH, 0, 1));
        }
        mid.addView(planks, lp(dp(64), MATCH, 0));
        mid.addView(miniLabel("Contar piada", s.label, Art.sunken(s.panel)), lp(0, MATCH, 1));
        mini.addView(mid, lp(MATCH, dp(78), 0));
        mini.addView(miniLabel("Opções", s.barText, s.bar), lp(MATCH, dp(24), 0));
        desk.addView(mini, lp(0, WRAP, 1));
        preview.addView(desk, new FrameLayout.LayoutParams(MATCH, MATCH));

        boolean changed = character != Skin.character(this) || skin != Skin.skin(this) || scene != Skin.scene(this)
                || voice != BonziVoice.voice(this) || speed != BonziVoice.speed(this) || pitch != BonziVoice.pitch(this);
        apply.setEnabled(changed);
        apply.setTextColor(changed ? 0xFF000000 : 0xFF909090);
    }

    private TextView miniLabel(String text, int color, Art.Painter bg) {
        TextView t = Ui.text(this, text, 11, color, Typeface.BOLD_ITALIC);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Art.of(bg));
        return t;
    }

    private void save() {
        Skin.save(this, character, skin, scene);
        BonziVoice.save(this, voice, speed, pitch);
    }

    @Override
    protected void onPause() {
        super.onPause();
        BonziVoice.stop();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("character", character);
        out.putInt("skin", skin);
        out.putInt("scene", scene);
        out.putInt("voice", voice);
        out.putInt("speed", speed);
        out.putInt("pitch", pitch);
    }
}
