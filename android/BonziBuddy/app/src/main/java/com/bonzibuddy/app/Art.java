package com.bonzibuddy.app;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

import java.util.Random;

/** Toda a arte desenhada por código: madeira, pedra, folhas, cenários e peças. Arte própria. */
public final class Art {
    public interface Painter { void paint(Canvas c, int w, int h); }

    public static final int JUNGLE = 0, BEACH = 1, RUINS = 2, DESKTOP = 3, MOUNTAIN = 4;
    static final float D = Resources.getSystem().getDisplayMetrics().density;

    private Art() {}

    // ---- Drawables ------------------------------------------------------------------------

    public static Drawable of(Painter p) { return new Painted(p); }

    /** Fundo de botão que escurece ao ser pressionado. */
    public static Drawable pressable(Painter p) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, dim(p));
        s.addState(new int[]{android.R.attr.state_focused}, dim(p));
        s.addState(new int[0], of(p));
        return s;
    }

    private static Drawable dim(Painter p) {
        return of((c, w, h) -> {
            p.paint(c, w, h);
            c.drawColor(0x40000000);
        });
    }

    private static final class Painted extends Drawable {
        private final Painter p;
        Painted(Painter p) { this.p = p; }
        @Override public void draw(Canvas c) {
            RectF b = new RectF(getBounds());
            c.save();
            c.clipRect(b);
            c.translate(b.left, b.top);
            p.paint(c, (int) b.width(), (int) b.height());
            c.restore();
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ---- Ferramentas ----------------------------------------------------------------------

    public static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    public static Paint line(int color, float width) {
        Paint p = fill(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    static Paint grad(float y0, float y1, int a, int b) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, y0, 0, y1, a, b, Shader.TileMode.CLAMP));
        return p;
    }

    /** f > 1 clareia, f < 1 escurece. */
    public static int shade(int color, float f) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        if (f > 1) {
            float k = f - 1;
            return Color.rgb((int) (r + (255 - r) * k), (int) (g + (255 - g) * k), (int) (b + (255 - b) * k));
        }
        return Color.rgb((int) (r * f), (int) (g * f), (int) (b * f));
    }

    /** Letreiro amarelo em negrito itálico com contorno escuro, como nas placas do BonziWORLD. */
    public static void sign(Canvas c, String s, float cx, float cy, float size, int color, int edge) {
        Paint p = line(edge, size * .14f);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size);
        float y = cy - (p.ascent() + p.descent()) / 2;
        c.drawText(s, cx, y, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawText(s, cx, y, p);
    }

    // ---- Materiais ------------------------------------------------------------------------

    public static Painter wood(int color) {
        return (c, w, h) -> {
            c.drawRect(0, 0, w, h, grad(0, h, shade(color, 1.25f), shade(color, .8f)));
            Random r = new Random(w * 31L + h);
            Paint g = line(shade(color, .68f), D * .8f);
            for (float y = 3 * D; y < h; y += (3 + r.nextInt(4)) * D) {
                Path p = new Path();
                p.moveTo(0, y);
                p.cubicTo(w * .3f, y + (r.nextInt(7) - 3) * D, w * .6f, y + (r.nextInt(7) - 3) * D, w, y);
                g.setAlpha(60 + r.nextInt(80));
                c.drawPath(p, g);
            }
            edge(c, w, h, shade(color, 1.45f), shade(color, .4f), 1.5f * D);
            Paint nail = fill(shade(color, .4f));
            if (w > 50 * D && h > 16 * D) {
                c.drawCircle(5 * D, h / 2f, 1.8f * D, nail);
                c.drawCircle(w - 5 * D, h / 2f, 1.8f * D, nail);
            }
        };
    }

    public static Painter stone(int color) {
        return (c, w, h) -> {
            RectF b = new RectF(D, D, w - D, h - D);
            float rad = Math.min(h / 2f, 12 * D);
            c.drawRoundRect(b, rad, rad, grad(0, h, shade(color, 1.35f), shade(color, .75f)));
            Random r = new Random(w * 17L + h);
            Paint s = fill(0);
            for (int i = 0; i < w * h / (D * D) / 60; i++) {
                s.setColor(r.nextBoolean() ? 0x22000000 : 0x28FFFFFF);
                c.drawCircle(rad / 2 + r.nextFloat() * (w - rad), 2 * D + r.nextFloat() * (h - 4 * D), D * .9f, s);
            }
            c.drawRoundRect(b, rad, rad, line(shade(color, .45f), 1.5f * D));
        };
    }

    /** Relevo cinza do Windows 9x. */
    public static Painter bevel(int color) {
        return (c, w, h) -> {
            c.drawColor(color);
            edge(c, w, h, Color.WHITE, shade(color, .45f), 1.5f * D);
        };
    }

    /** Relevo invertido (campo de texto / quadro). */
    public static Painter sunken(int color) {
        return (c, w, h) -> {
            c.drawColor(color);
            edge(c, w, h, 0xFF808080, Color.WHITE, 1.5f * D);
        };
    }

    private static void edge(Canvas c, int w, int h, int light, int dark, float t) {
        Paint a = fill(light), b = fill(dark);
        c.drawRect(0, 0, w, t, a);
        c.drawRect(0, 0, t, h, a);
        c.drawRect(0, h - t, w, h, b);
        c.drawRect(w - t, 0, w, h, b);
    }

    public static Painter titleBar(int from, int to) {
        return (c, w, h) -> {
            Paint p = new Paint();
            p.setShader(new LinearGradient(0, 0, w, 0, from, to, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
        };
    }

    /** Faixa de folhagem (barra de baixo do BonziWORLD). */
    public static Painter foliage(int color) {
        return (c, w, h) -> {
            c.drawColor(shade(color, .55f));
            Random r = new Random(7);
            for (float x = -10 * D; x < w + 10 * D; x += 7 * D) {
                float len = (20 + r.nextInt(16)) * D;
                leaf(c, x, r.nextFloat() * h * 1.2f, len, r.nextInt(360), shade(color, .7f + r.nextFloat() * .55f));
            }
        };
    }

    /** Céu claro com folhas penduradas no topo (cabeçalho do BonziWORLD). */
    public static Painter canopy(int leafColor, int skyTop, int skyBottom) {
        return (c, w, h) -> {
            c.drawRect(0, 0, w, h, grad(0, h, skyTop, skyBottom));
            hanging(c, w, h * .42f, leafColor, 3);
        };
    }

    public static Painter sand() {
        return (c, w, h) -> {
            c.drawColor(0xFFEBD6A0);
            grains(c, 0, 0, w, h, 5);
        };
    }

    private static void grains(Canvas c, float x0, float y0, float x1, float y1, int seed) {
        Random r = new Random(seed);
        Paint p = fill(0);
        int n = (int) Math.min(1400, (x1 - x0) * (y1 - y0) / (D * D) / 90);
        for (int i = 0; i < n; i++) {
            p.setColor(r.nextBoolean() ? 0x30805020 : 0x50FFFFFF);
            c.drawCircle(x0 + r.nextFloat() * (x1 - x0), y0 + r.nextFloat() * (y1 - y0), D * .9f, p);
        }
    }

    /** Folha com nervura, saindo de (x,y) na direção do ângulo (graus). */
    public static void leaf(Canvas c, float x, float y, float len, float angle, int color) {
        c.save();
        c.translate(x, y);
        c.rotate(angle);
        Path p = new Path();
        p.moveTo(0, 0);
        p.quadTo(len * .5f, -len * .32f, len, 0);
        p.quadTo(len * .5f, len * .32f, 0, 0);
        c.drawPath(p, fill(color));
        c.drawLine(0, 0, len * .9f, 0, line(shade(color, .65f), Math.max(1, len * .03f)));
        c.restore();
    }

    private static void palm(Canvas c, float x, float y, float len, int color) {
        for (int a = -200; a <= 20; a += 27) {
            leaf(c, x, y, len * (.8f + ((a * 7 & 3) * .08f)), a, shade(color, .75f + ((a & 7) * .05f)));
        }
    }

    private static void hanging(Canvas c, float w, float len, int color, int seed) {
        Random r = new Random(seed);
        for (float x = 0; x < w; x += len * .22f) {
            leaf(c, x, -len * .15f, len * (.6f + r.nextFloat() * .5f), 60 + r.nextInt(60),
                    shade(color, .6f + r.nextFloat() * .6f));
        }
    }

    // ---- Cenários -------------------------------------------------------------------------

    public static Painter scene(int which) {
        switch (which) {
            case JUNGLE: return Art::jungle;
            case BEACH: return Art::beach;
            case RUINS: return Art::ruins;
            case MOUNTAIN: return Art::mountain;
            default: return (c, w, h) -> c.drawColor(0xFF008080);
        }
    }

    private static void jungle(Canvas c, int w, int h) {
        float m = Math.min(w, h);
        c.drawRect(0, 0, w, h, grad(0, h * .7f, 0xFF8FD3FF, 0xFFF4FFF0));
        hill(c, w, h, h * .52f, h * .06f, 0xFF8CC878);
        hill(c, w, h, h * .6f, -h * .05f, 0xFF5FA84E);
        for (float f : new float[]{.06f, .9f}) {
            float x = w * f, t = m * .07f;
            Path p = new Path();
            p.moveTo(x - t, h * .95f);
            p.quadTo(x - t * .3f, h * .5f, x - t * .6f, 0);
            p.lineTo(x + t * .6f, 0);
            p.quadTo(x + t * .4f, h * .5f, x + t * 1.4f, h * .95f);
            p.close();
            c.drawPath(p, grad(0, h, 0xFF6B4423, 0xFF8A5A2E));
            for (int i = 1; i < 7; i++) {
                c.drawLine(x - t * .5f, h * i / 8f, x + t * .5f, h * i / 8f - t * .3f, line(0x60402010, D * 1.5f));
            }
        }
        c.drawRect(0, h * .84f, w, h, grad(h * .84f, h, 0xFF4E8F3C, 0xFF2E5E22));
        Path vine = new Path();
        vine.moveTo(0, h * .12f);
        vine.quadTo(w * .5f, h * .38f, w, h * .08f);
        c.drawPath(vine, line(0xFF3D6B2A, m * .012f));
        hanging(c, w, m * .34f, 0xFF3E9A35, 11);
        Random r = new Random(5);
        for (float x = 0; x < w; x += m * .06f) {
            leaf(c, x, h * .86f, m * .13f, -50 - r.nextInt(80), shade(0xFF4CA83C, .7f + r.nextFloat() * .5f));
        }
    }

    private static void beach(Canvas c, int w, int h) {
        float m = Math.min(w, h);
        c.drawRect(0, 0, w, h, grad(0, h * .4f, 0xFF6EC6F5, 0xFFE9F8FF));
        c.drawCircle(w * .22f, h * .12f, m * .09f, fill(0xFFFFE779));
        c.drawRect(0, h * .36f, w, h * .75f, grad(h * .36f, h * .7f, 0xFF1C8FA8, 0xFF59CFC8));
        Path shore = new Path();
        shore.moveTo(w, h * .48f);
        shore.cubicTo(w * .6f, h * .52f, w * .55f, h * .62f, 0, h * .68f);
        shore.lineTo(0, h);
        shore.lineTo(w, h);
        shore.close();
        c.drawPath(shore, line(0xFFFFFFFF, m * .025f));
        c.drawPath(shore, grad(h * .48f, h, 0xFFF6E3B0, 0xFFE0C281));
        c.save();
        c.clipPath(shore);
        grains(c, 0, h * .48f, w, h, 9);
        c.restore();
        Path trunk = new Path();
        trunk.moveTo(w * .93f, h * .72f);
        trunk.quadTo(w * .95f, h * .4f, w * .82f, h * .2f);
        c.drawPath(trunk, line(0xFF8A5F34, m * .045f));
        palm(c, w * .82f, h * .2f, m * .3f, 0xFF3F9E3A);
        crab(c, w * .16f, h * .76f, m * .05f, 0xFFE05038, false);
    }

    private static void ruins(Canvas c, int w, int h) {
        float m = Math.min(w, h);
        c.drawRect(0, 0, w, h, grad(0, h * .7f, 0xFFF3B36A, 0xFFFFF0C8));
        hill(c, w, h, h * .55f, h * .05f, 0xFF7A9A58);
        float base = h * .82f, pw = Math.min(w * .84f, h * .9f);
        for (int i = 0; i < 6; i++) {
            float sw = pw * (1 - i * .15f), sh = h * .075f, top = base - (i + 1) * sh;
            RectF s = new RectF(w / 2f - sw / 2, top, w / 2f + sw / 2, top + sh);
            c.drawRect(s, grad(s.top, s.bottom, 0xFFB9B29C, 0xFF857E6A));
            Paint j = line(0x60403828, D);
            for (float x = s.left; x < s.right; x += pw * .09f) c.drawLine(x, s.top, x, s.bottom, j);
            c.drawRect(s, line(0xFF5E5848, D));
        }
        float dw = pw * .1f;
        c.drawRect(w / 2f - dw, base - h * .18f, w / 2f + dw, base, fill(0xFF2E2A22));
        c.drawRect(0, base, w, h, grad(base, h, 0xFF8A9A52, 0xFF4F6230));
        Random r = new Random(8);
        for (float x = 0; x < w; x += m * .07f) {
            leaf(c, x, base + m * .03f, m * .1f, -60 - r.nextInt(60), shade(0xFF6E8F3C, .7f + r.nextFloat() * .5f));
        }
        hanging(c, w, m * .22f, 0xFF5E8A32, 21);
    }

    private static void mountain(Canvas c, int w, int h) {
        c.drawRect(0, 0, w, h, grad(0, h, 0xFF4B7FD0, 0xFFFFE6D0));
        float[][] peaks = {{.2f, .3f, .3f}, {.75f, .24f, .36f}, {.48f, .14f, .4f}};
        for (float[] k : peaks) {
            float x = w * k[0], y = h * k[1], half = w * k[2], base = h * .8f;
            Path p = new Path();
            p.moveTo(x - half, base);
            p.lineTo(x, y);
            p.lineTo(x + half, base);
            p.close();
            c.drawPath(p, grad(y, base, 0xFF7C6FA0, 0xFF4A5A80));
            float s = (base - y) * .28f, k2 = half * .28f;
            Path snow = new Path();
            snow.moveTo(x, y);
            snow.lineTo(x - k2, y + s);
            snow.lineTo(x - k2 * .4f, y + s * .75f);
            snow.lineTo(x, y + s * 1.1f);
            snow.lineTo(x + k2 * .4f, y + s * .75f);
            snow.lineTo(x + k2, y + s);
            snow.close();
            c.drawPath(snow, fill(Color.WHITE));
        }
        hill(c, w, h, h * .74f, h * .06f, 0xFF4F9A4A);
        c.drawOval(new RectF(w * .25f, h * .83f, w * .8f, h * .95f), grad(h * .83f, h * .95f, 0xFFBFE4FF, 0xFF4FA0D8));
    }

    private static void hill(Canvas c, int w, int h, float y, float amp, int color) {
        Path p = new Path();
        p.moveTo(0, y);
        p.cubicTo(w * .33f, y - amp * 2, w * .66f, y + amp * 2, w, y - amp);
        p.lineTo(w, h);
        p.lineTo(0, h);
        p.close();
        c.drawPath(p, fill(color));
    }

    // ---- Caranguejo das damas -------------------------------------------------------------

    public static void crab(Canvas c, float x, float y, float r, int color, boolean king) {
        int dark = shade(color, .5f);
        Paint leg = line(dark, r * .16f);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) {
                float ly = y + r * (.05f + i * .22f);
                c.drawLine(x + s * r * .5f, ly, x + s * r * .95f, ly + r * .22f, leg);
            }
            c.drawLine(x + s * r * .45f, y - r * .1f, x + s * r * .78f, y - r * .42f, leg);
            float cx = x + s * r * .78f, cy = y - r * .58f, cr = r * .28f;
            Paint claw = fill(color);
            c.drawArc(new RectF(cx - cr, cy - cr, cx + cr, cy + cr), s > 0 ? -60 : -80, 320, true, claw);
            c.drawArc(new RectF(cx - cr, cy - cr, cx + cr, cy + cr), s > 0 ? -60 : -80, 320, true, line(dark, r * .06f));
            c.drawLine(x + s * r * .2f, y - r * .2f, x + s * r * .24f, y - r * .58f, leg);
        }
        RectF body = new RectF(x - r * .72f, y - r * .35f, x + r * .72f, y + r * .65f);
        c.drawOval(body, grad(body.top, body.bottom, shade(color, 1.35f), shade(color, .8f)));
        c.drawOval(body, line(dark, r * .07f));
        for (int s = -1; s <= 1; s += 2) {
            c.drawCircle(x + s * r * .24f, y - r * .62f, r * .17f, fill(Color.WHITE));
            c.drawCircle(x + s * r * .24f, y - r * .62f, r * .17f, line(dark, r * .04f));
            c.drawCircle(x + s * r * .22f, y - r * .6f, r * .08f, fill(Color.BLACK));
        }
        c.drawArc(new RectF(x - r * .28f, y - r * .02f, x + r * .28f, y + r * .38f), 20, 140, false, line(dark, r * .07f));
        if (king) {
            float cy = y - r * .72f, cw = r * .42f;
            Path p = new Path();
            p.moveTo(x - cw, cy);
            p.lineTo(x - cw * 1.15f, cy - r * .42f);
            p.lineTo(x - cw * .45f, cy - r * .2f);
            p.lineTo(x, cy - r * .5f);
            p.lineTo(x + cw * .45f, cy - r * .2f);
            p.lineTo(x + cw * 1.15f, cy - r * .42f);
            p.lineTo(x + cw, cy);
            p.close();
            c.drawPath(p, fill(0xFFFFD21E));
            c.drawPath(p, line(0xFF8A6200, r * .06f));
        }
    }
}
