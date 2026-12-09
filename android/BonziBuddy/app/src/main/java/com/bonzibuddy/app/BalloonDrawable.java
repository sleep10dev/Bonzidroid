package com.bonzibuddy.app;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Balão amarelo-claro do Microsoft Agent: cantos redondos, borda preta fina e rabicho. */
public final class BalloonDrawable extends Drawable {
    public static final int DOWN = 0, LEFT = 1;
    private final int side;

    public BalloonDrawable(int side) { this.side = side; }

    @Override public void draw(Canvas c) {
        float d = Art.D, tail = 14 * d, rad = 10 * d, half = 7 * d;
        RectF b = new RectF(getBounds());
        b.inset(d, d);
        Path p = new Path(), t = new Path();
        if (side == DOWN) {
            b.bottom -= tail;
            float x = b.centerX();
            t.moveTo(x - half, b.bottom - d);
            t.lineTo(x - half * .3f, b.bottom + tail);
            t.lineTo(x + half, b.bottom - d);
        } else {
            b.left += tail;
            float y = b.centerY();
            t.moveTo(b.left + d, y - half);
            t.lineTo(b.left - tail, y + half * .3f);
            t.lineTo(b.left + d, y + half);
        }
        t.close();
        p.addRoundRect(b, rad, rad, Path.Direction.CW);
        p.op(t, Path.Op.UNION);
        c.drawPath(p, Art.fill(0xFFFFFFE1));
        c.drawPath(p, Art.line(0xFF000000, 1.3f * d));
    }

    @Override public boolean getPadding(Rect r) {
        int p = Ui.dp(10), t = Ui.dp(14);
        r.set(p + (side == LEFT ? t : 0), p, p, p + (side == DOWN ? t : 0));
        return true;
    }

    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
