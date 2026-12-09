package com.bonzibuddy.app;

import android.content.Context;
import android.graphics.Typeface;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Bonzi acompanhando os jogos e o navegador: personagem com balão ao lado. */
public final class BonziBar extends LinearLayout {
    public final BonziSprite face;
    private final TextView balloon;

    public BonziBar(Context c) {
        super(c);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Ui.dp(6), Ui.dp(4), Ui.dp(6), Ui.dp(4));
        face = character(c, Skin.character(c));
        addView(face, Ui.lp(Ui.dp(64), Ui.dp(74), 0));
        balloon = Ui.text(c, "", 13, 0xFF000000, Typeface.NORMAL);
        balloon.setBackground(new BalloonDrawable(BalloonDrawable.LEFT));
        balloon.setMaxLines(4);
        balloon.setVisibility(INVISIBLE);
        balloon.setMovementMethod(new ScrollingMovementMethod());
        addView(balloon, Ui.lp(0, Ui.WRAP, 1));
    }

    public static BonziSprite character(Context c, int which) {
        BonziSprite v = new BonziSprite(c, which);
        v.setContentDescription(Skin.CHARACTERS[which]);
        return v;
    }

    public void say(String text, boolean aloud) {
        text = Persona.voiced(getContext(), text);
        balloon.setText(text);
        balloon.scrollTo(0, 0);
        balloon.setVisibility(VISIBLE);
        if (aloud) BonziVoice.speak(text);
        face.gesture();
    }
}
