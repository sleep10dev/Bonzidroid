package com.bonzibuddy.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.os.SystemClock;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** O personagem original na tela: toca as animações do .acs, fala mexendo a boca e faz graça quando parado. */
public class BonziSprite extends ImageView {
    private static final String[] FILES = {"bonzi.acs", "peedy.acs", "merlin.acs"};
    private static final AcsFile[] CACHE = new AcsFile[FILES.length];
    private static final int LONGEST_LOOP_MS = 12000;
    private static final Random RND = new Random();

    private final AcsFile acs;
    private final int character;
    private final int[] pixels;
    private final Bitmap bitmap;
    private final Paint paint = new Paint();
    private final Rect dest = new Rect();
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private final List<String> idles = new ArrayList<>();
    private final Runnable tick = this::advance;
    private AcsFile.Anim anim;
    private int index, mouth = -1, shownMouth = -2;
    private AcsFile.Frame shown;
    private long started, nextIdle;
    private boolean holding, asleep, leaving;
    private MediaPlayer player;

    public BonziSprite(Context c, int which) {
        super(c);
        character = which;
        acs = load(c, which);
        pixels = new int[acs.width * acs.height];
        bitmap = Bitmap.createBitmap(acs.width, acs.height, Bitmap.Config.ARGB_8888);
        for (String n : acs.anims.keySet()) if (n.startsWith("Idle1") || n.startsWith("Idle2")) idles.add(n);
        for (String n : EXTRA_IDLES) if (acs.anims.containsKey(n)) idles.add(n);
        show(rest());
        scheduleIdle();
    }

    static synchronized AcsFile load(Context c, int which) {
        if (CACHE[which] == null) {
            try (InputStream in = c.getAssets().open(FILES[which])) {
                ByteArrayOutputStream all = new ByteArrayOutputStream(6 << 20);
                byte[] buf = new byte[65536];
                for (int n; (n = in.read(buf)) > 0; ) all.write(buf, 0, n);
                CACHE[which] = new AcsFile(all.toByteArray());
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return CACHE[which];
    }

    /** Retrato parado do personagem, recortado, para ícones e cartas. */
    public static Drawable portrait(Context c, int which) {
        AcsFile a = load(c, which);
        int[] px = new int[a.width * a.height];
        a.render(a.anims.get("RestPose").frames[0], -1, px);
        int l = a.width, t = a.height, r = 0, b = 0;
        for (int i = 0; i < px.length; i++) {
            if (px[i] == 0) continue;
            l = Math.min(l, i % a.width);
            r = Math.max(r, i % a.width);
            t = Math.min(t, i / a.width);
            b = Math.max(b, i / a.width);
        }
        int w = r - l + 1, h = b - t + 1;
        BitmapDrawable d = new BitmapDrawable(c.getResources(),
                Bitmap.createBitmap(px, t * a.width + l, a.width, w, h, Bitmap.Config.ARGB_8888));
        d.setFilterBitmap(false);
        d.setGravity(android.view.Gravity.FILL);
        return d;
    }

    // ---- O que as telas pedem -------------------------------------------------------------

    /** Interrompe o que estiver fazendo e toca as animações que existirem, na ordem. */
    public void play(String... names) {
        queue.clear();
        for (String n : names) if (acs.anims.containsKey(n)) queue.add(n);
        if (queue.isEmpty()) return;
        holding = false;
        begin(queue.poll());
    }

    public void playAny(String... names) {
        List<String> ok = new ArrayList<>();
        for (String n : names) if (acs.anims.containsKey(n)) ok.add(n);
        if (!ok.isEmpty()) play(ok.get(RND.nextInt(ok.size())));
    }

    /** Começa a gesticular enquanto a voz fala; a voz avisa a boca por setMouth. */
    public void gesture() {
        playAny("Explain", "Explain2", "Explain3", "Explain4", "GestureLeft", "GestureRight", "HandsBehind", "RestPose");
    }

    /** Boca -1 = calado; 0 a 6 = formatos do Microsoft Agent. */
    public void setMouth(int m) {
        if (m == mouth) return;
        mouth = m;
        if (m < 0 && holding) {
            holding = false;
            post(tick);
        } else if (shown != null && shown.mouths.length > 0 && (holding || anim == null)) {
            show(shown);
        }
    }

    public void setAsleep(boolean on) {
        asleep = on;
        if (on) {
            queue.clear();
            anim = null;
            holding = false;
            removeCallbacks(tick);
            AcsFile.Anim blink = acs.anims.get("Blink");
            show(blink == null ? rest() : blink.frames[blink.frames.length / 2]);
        } else {
            show(rest());
            scheduleIdle();
        }
    }

    // ---- Animação -------------------------------------------------------------------------

    private AcsFile.Frame rest() { return acs.anims.get("RestPose").frames[0]; }

    private void begin(String name) {
        anim = acs.anims.get(name);
        leaving = name.equals("Hide");
        started = SystemClock.uptimeMillis();
        index = 0;
        frame();
    }

    private void frame() {
        removeCallbacks(tick);
        if (anim == null || anim.frames.length == 0) {
            finishAnim();
            return;
        }
        AcsFile.Frame f = anim.frames[index];
        show(f);
        sound(f.sound);
        // Falando, para no primeiro quadro que tem boca e espera a voz terminar.
        if (mouth >= 0 && f.mouths.length > 0 && (index > 0 || anim.frames.length == 1)) {
            holding = true;
            return;
        }
        if (isAttachedToWindow()) postDelayed(tick, Math.max(10, f.millis));
    }

    private void advance() {
        if (anim == null) {
            idle();
            return;
        }
        AcsFile.Frame f = anim.frames[index];
        int next = index + 1;
        if (SystemClock.uptimeMillis() - started > LONGEST_LOOP_MS) {
            next = f.exit >= 0 && f.exit > index ? f.exit : index + 1;
        } else {
            int dice = RND.nextInt(100);
            for (int i = 0; i < f.branchTo.length; i++) {
                if ((dice -= f.branchChance[i]) < 0) {
                    next = f.branchTo[i];
                    break;
                }
            }
        }
        if (next < 0 || next >= anim.frames.length) {
            finishAnim();
        } else {
            index = next;
            frame();
        }
    }

    private void finishAnim() {
        String back = anim == null ? "" : find(anim.back);
        anim = null;
        if (!queue.isEmpty()) {
            begin(queue.poll());
        } else if (!back.isEmpty()) {
            begin(back);
        } else {
            if (leaving) return; // saiu de cena
            show(rest());
            scheduleIdle();
        }
    }

    private String find(String name) {
        for (String n : acs.anims.keySet()) if (n.equalsIgnoreCase(name)) return n;
        return "";
    }

    private void scheduleIdle() {
        removeCallbacks(tick);
        if (!isAttachedToWindow() || asleep) return;
        nextIdle = 3000 + RND.nextInt(6000);
        postDelayed(tick, nextIdle);
    }

    /** Poses soltas do original que voltam sozinhas ao repouso. */
    private static final String[] EXTRA_IDLES = {"LookLeft", "LookRight", "LookUp", "Scout", "Wink", "Banana", "HandsBehind"};

    private void idle() {
        if (asleep || mouth >= 0) {
            scheduleIdle();
            return;
        }
        if (RND.nextInt(3) > 0 && acs.anims.containsKey("Blink")) begin("Blink");
        else if (idles.isEmpty()) scheduleIdle();
        else begin(idles.get(RND.nextInt(idles.size())));
    }

    private void show(AcsFile.Frame f) {
        int m = f.mouths.length > 0 ? mouth : -1;
        if (f == shown && m == shownMouth) return;
        if (f.layers.length == 0) return; // quadro vazio: o Agent mantém a imagem até a próxima pose
        shown = f;
        shownMouth = m;
        acs.render(f, m, pixels);
        bitmap.setPixels(pixels, 0, acs.width, 0, 0, acs.width, acs.height);
        invalidate();
    }

    private void sound(int i) {
        if (!isShown() || BonziVoice.isSpeaking()) return;
        byte[] wav = acs.sound(i);
        if (wav == null) return;
        try {
            File f = new File(getContext().getCacheDir(), FILES[character] + "-" + i + ".wav");
            if (f.length() != wav.length) {
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(wav); }
            }
            stopSound();
            player = new MediaPlayer();
            player.setDataSource(f.getPath());
            player.setOnErrorListener((p, a, b) -> true);
            player.setOnPreparedListener(MediaPlayer::start);
            player.prepareAsync();
        } catch (IOException | RuntimeException e) {
            stopSound(); // alguns sons usam formatos antigos do Windows; a animação segue sem eles
        }
    }

    private void stopSound() {
        if (player != null) player.release();
        player = null;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        BonziVoice.watch(this);
        mouth = BonziVoice.isSpeaking() ? 0 : -1;
        if (anim != null) frame();
        else scheduleIdle();
    }

    @Override
    protected void onDetachedFromWindow() {
        BonziVoice.unwatch(this);
        removeCallbacks(tick);
        stopSound();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        removeCallbacks(tick);
        if (v == VISIBLE && !holding) {
            if (anim != null) frame();
            else scheduleIdle();
        } else {
            stopSound();
        }
    }

    /** Pixels inteiros quando cabe; o quadro tem folga em volta do corpo, que pode passar da borda. */
    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth() / (acs.width * .55f), getHeight() / (acs.height * (acs.height > 128 ? .78f : .95f)));
        paint.setFilterBitmap(s < 2); // ampliado fica em pixels; reduzido precisa de suavização
        if (s >= 2) s = (float) Math.floor(s);
        int w = Math.round(acs.width * s), h = Math.round(acs.height * s);
        int foot = Math.round(acs.height * .05f * s);
        dest.set((getWidth() - w) / 2, getHeight() - h + foot, (getWidth() + w) / 2, getHeight() + foot);
        c.drawBitmap(bitmap, null, dest, paint);
    }
}
