package com.bonzibuddy.app.games;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.bonzibuddy.app.Art;
import com.bonzibuddy.app.BonziSprite;
import com.bonzibuddy.app.R;
import com.bonzibuddy.app.Skin;
import com.bonzibuddy.app.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Quebra-cabeça (Jigsaw): peças quadradas trocadas de lugar numa moldura de madeira avermelhada. */
public class JigsawActivity extends GameActivity {
    private static final int W = 960, H = 720, PICK_PHOTO = 1;
    private static final int[][] SIZES = {{4, 3}, {6, 4}, {8, 6}};
    private static final String[] SIZE_NAMES = {"4 x 3 (fácil)", "6 x 4 (médio)", "8 x 6 (original)"};
    private static final int PICTURES = 12, SCENES = 4, PHOTO = PICTURES;

    private Jigsaw game;
    private Bitmap picture;
    private int pictureId;
    private boolean over, peek;
    private int selected = -1;
    private Board view;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        view = new Board(this);
        layout();
        SharedPreferences p = Skin.prefs(this);
        pictureId = Math.max(0, Math.min(PHOTO, p.getInt("jigsawPicture", 0)));
        loadPicture();
        Jigsaw saved = Jigsaw.load(p.getString("jigsaw", null));
        if (saved != null && !saved.solved()) {
            game = saved;
            say("Ainda bem que você voltou! Faltava alguém para achar as peças.");
        } else {
            start();
        }
    }

    private void start() {
        int[] s = SIZES[size()];
        game = new Jigsaw(s[0], s[1]);
        game.shuffle(rnd);
        over = peek = false;
        selected = -1;
        say("É hora do quebra-cabeça!", "Ops! Derrubei tudo. Me ajuda a arrumar?");
        saveGame();
        view.invalidate();
    }

    private int size() { return Math.max(0, Math.min(2, Skin.prefs(this).getInt("jigsawSize", 2))); }

    @Override String title() { return "Quebra-cabeça"; }
    @Override View board() { return view; }
    @Override Art.Painter titlePainter() { return Art.wood(0xFF8E3A22); }
    @Override Art.Painter background() { return Art.foliage(0xFF2E6E28); }
    @Override Art.Painter buttonPainter() { return Art.wood(0xFFA8492C); }
    @Override int buttonColor() { return 0xFFFFE92E; }

    @Override void addButtons() {
        addButton("◄", () -> changePicture(-1)).setContentDescription("Figura anterior");
        addButton("►", () -> changePicture(1)).setContentDescription("Próxima figura");
        addButton("Espiar", () -> {
            if (over) return;
            peek = !peek;
            selected = -1;
            if (peek) say("Espiando, hein? Eu não conto para ninguém.");
            view.invalidate();
        });
        addButton("Dica", () -> {
            if (over) return;
            peek = false;
            selected = -1;
            game.hint();
            sometimes(.5, "Achei essa aqui embaixo do meu pé!", "Deixa comigo!");
            check();
        });
        addButton("Novo", () -> {
            if (over) start();
            else Ui.confirm(this, title(), "Embaralhar tudo de novo?", this::start);
        });
        addButton("Foto", this::pickPhoto);
        addButton("Peças", () -> Ui.choose(this, "Quantas peças?", SIZE_NAMES, size(), k -> {
            Skin.prefs(this).edit().putInt("jigsawSize", k).apply();
            start();
        }));
        addButton("Recordes", this::scores);
    }

    private void scores() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < SIZES.length; i++) {
            long t = Skin.prefs(this).getLong("jigsawBest" + i, -1);
            s.append(SIZE_NAMES[i]).append(":  ").append(t < 0 ? "--:--:--" : clockText(t)).append('\n');
        }
        s.append('\n').append("Voz do Bonzi: ").append(audio() ? "ligada" : "desligada");
        new android.app.AlertDialog.Builder(this).setTitle("Recordes").setMessage(s)
                .setPositiveButton("OK", null)
                .setNeutralButton(audio() ? "Desligar voz" : "Ligar voz", (d, w) -> toggleAudio()).show();
    }

    @Override String chatter() {
        if (over) return "Ficou lindo! Vamos montar outro?";
        return Ui.pick("As peças com borda preta ficam na beirada!", "Já tem " + game.correct() + " peças no lugar certo!",
                "Se não encaixar, não vale morder!", "Toque em Espiar para ver a figura inteira.");
    }

    @Override void onSecond() {
        if (game == null || over) return;
        game.seconds++;
        view.invalidate();
    }

    @Override void saveGame() {
        if (game == null) return;
        SharedPreferences.Editor e = Skin.prefs(this).edit().putInt("jigsawPicture", pictureId);
        if (over) e.remove("jigsaw");
        else e.putString("jigsaw", game.save());
        e.apply();
    }

    private void check() {
        view.invalidate();
        if (!game.solved()) return;
        over = true;
        int i = -1;
        for (int k = 0; k < SIZES.length; k++) if (SIZES[k][0] == game.cols && SIZES[k][1] == game.rows) i = k;
        SharedPreferences p = Skin.prefs(this);
        long best = p.getLong("jigsawBest" + i, -1);
        boolean record = i >= 0 && (best < 0 || game.seconds < best);
        if (record) p.edit().putLong("jigsawBest" + i, game.seconds).apply();
        saveGame();
        say(record ? "Novo recorde: " + clockText(game.seconds) + "! Você é um gênio da selva!"
                : "Conseguiu! Ficou igualzinho à foto!");
    }

    // ---- Figuras --------------------------------------------------------------------------

    private File photoFile() { return new File(getFilesDir(), "jigsaw.jpg"); }

    private void changePicture(int step) {
        Runnable change = () -> {
            int n = photoFile().exists() ? PICTURES + 1 : PICTURES;
            pictureId = ((pictureId + step) % n + n) % n;
            loadPicture();
            start();
        };
        if (over || game.moves == 0) change.run();
        else Ui.confirm(this, title(), "Trocar a figura e começar de novo?", change);
    }

    private void loadPicture() {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Bitmap photo = pictureId == PHOTO ? BitmapFactory.decodeFile(photoFile().getPath()) : null;
        if (pictureId >= SCENES && pictureId < PICTURES) { // desenhos dos livrinhos originais
            try (java.io.InputStream in = getAssets().open("jogos/livro" + (pictureId - SCENES + 1) + ".jpg")) {
                photo = BitmapFactory.decodeStream(in);
            } catch (java.io.IOException e) {
                pictureId = 0;
            }
        }
        if (photo != null) {
            c.drawBitmap(photo, null, new Rect(0, 0, W, H), new Paint(Paint.FILTER_BITMAP_FLAG));
        } else {
            if (pictureId >= SCENES) pictureId = 0;
            int[] scenes = {Art.JUNGLE, Art.BEACH, Art.RUINS, Art.MOUNTAIN};
            Art.scene(scenes[pictureId]).paint(c, W, H);
            Drawable bonzi = BonziSprite.portrait(JigsawActivity.this, 0);
            Drawable peedy = BonziSprite.portrait(JigsawActivity.this, 1);
            int[][] at = {{310, 220}, {430, 250}, {90, 270}, {520, 260}};
            bonzi.setBounds(at[pictureId][0], at[pictureId][1], at[pictureId][0] + 360, at[pictureId][1] + 425);
            bonzi.draw(c);
            if (pictureId == 1 || pictureId == 3) {
                peedy.setBounds(140, 380, 380, 663);
                peedy.draw(c);
            } else if (pictureId == 2) {
                peedy.setBounds(660, 400, 880, 660);
                peedy.draw(c);
            }
        }
        // borda preta da figura: só as peças da beirada a carregam, como no original
        Paint edge = Art.line(0xFF000000, 14);
        edge.setStrokeJoin(Paint.Join.MITER);
        c.drawRect(5, 5, W - 5, H - 5, edge);
        picture = b;
    }

    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(i, PICK_PHOTO);
        } catch (ActivityNotFoundException e) {
            say("Não achei nenhum álbum de fotos neste aparelho.");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_PHOTO || result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Bitmap b = readPhoto(data.getData());
            try (OutputStream o = new FileOutputStream(photoFile())) {
                b.compress(Bitmap.CompressFormat.JPEG, 92, o);
            }
            pictureId = PHOTO;
            loadPicture();
            start();
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            say("Não consegui abrir essa foto. Tente outra!");
        }
    }

    /** Lê a foto reduzida, na orientação certa e cortada em 4:3. */
    private Bitmap readPhoto(Uri uri) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = open(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        if (o.outWidth <= 0) throw new IOException("não é imagem");
        o.inSampleSize = 1;
        while (Math.min(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= H) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        Bitmap b;
        try (InputStream in = open(uri)) {
            b = BitmapFactory.decodeStream(in, null, o);
        }
        if (b == null) throw new IOException("imagem ilegível");
        Matrix m = new Matrix();
        try (InputStream in = open(uri)) {
            int r = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            m.postRotate(r == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : r == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : r == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0);
        }
        b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        int w = Math.min(b.getWidth(), b.getHeight() * W / H), h = Math.min(b.getHeight(), w * H / W);
        b = Bitmap.createBitmap(b, (b.getWidth() - w) / 2, (b.getHeight() - h) / 2, w, h);
        return Bitmap.createScaledBitmap(b, W, H, true);
    }

    private InputStream open(Uri uri) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("sem acesso");
        return in;
    }

    // ---- Tabuleiro ------------------------------------------------------------------------

    private final class Board extends View {
        private final RectF area = new RectF();
        private final Paint smooth = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        private int drag = -1;
        private float downX, downY, x, y;
        private boolean moving;

        Board(Context c) {
            super(c);
            setContentDescription("Tabuleiro do quebra-cabeça");
        }

        @Override protected void onDraw(Canvas c) {
            if (game == null || picture == null) return;
            float frame = Ui.dp(14), clockH = Ui.dp(40);
            float w = getWidth() - 2 * frame, h = getHeight() - 2 * frame - clockH;
            float s = Math.min(w / W, h / H);
            area.set(0, 0, W * s, H * s);
            area.offset((getWidth() - area.width()) / 2, frame + (h - area.height()) / 2);

            RectF f = new RectF(area);
            f.inset(-frame, -frame);
            c.save();
            c.translate(f.left, f.top);
            c.clipRect(0, 0, f.width(), f.height());
            Art.wood(0xFF8E3A22).paint(c, (int) f.width(), (int) f.height());
            c.restore();
            for (int i = 0; i < 4; i++) {
                Art.leaf(c, f.left + 4, f.top + 4, Ui.dp(34), 10 + i * 24, 0xFF3F9F35);
                Art.leaf(c, f.right - 4, f.top + 4, Ui.dp(34), 100 + i * 22, 0xFF4FAF3F);
            }
            RectF in = new RectF(area);
            in.inset(-Ui.dp(3), -Ui.dp(3));
            c.drawRect(in, Art.fill(0xFF2E8B2A));

            if (peek || over) {
                c.drawBitmap(picture, null, area, smooth);
            } else {
                for (int i = 0; i < game.cell.length; i++) if (!(moving && i == drag)) piece(c, i, 0, 0);
                if (selected >= 0) c.drawRect(cellRect(selected), Art.line(0xFFFFF04A, Ui.dp(3)));
                if (moving) piece(c, drag, x - downX, y - downY);
            }

            float cy = getHeight() - clockH / 2, bw = Ui.dp(116), bh = Ui.dp(30);
            RectF led = new RectF(getWidth() / 2f - bw / 2, cy - bh / 2, getWidth() / 2f + bw / 2, cy + bh / 2);
            c.drawRect(led, Art.fill(0xFF101010));
            c.drawRect(led, Art.line(0xFF8E3A22, Ui.dp(2)));
            Paint t = Art.fill(0xFF44FF44);
            t.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            t.setTextSize(Ui.dp(19));
            t.setTextAlign(Paint.Align.CENTER);
            c.drawText(clockText(game.seconds), led.centerX(), cy - (t.ascent() + t.descent()) / 2, t);
        }

        private RectF cellRect(int i) {
            float cw = area.width() / game.cols, ch = area.height() / game.rows;
            float l = area.left + i % game.cols * cw, t = area.top + i / game.cols * ch;
            return new RectF(l, t, l + cw, t + ch);
        }

        private void piece(Canvas c, int pos, float dx, float dy) {
            int p = game.cell[pos], pw = W / game.cols, ph = H / game.rows;
            int sx = p % game.cols * pw, sy = p / game.cols * ph;
            RectF r = cellRect(pos);
            r.offset(dx, dy);
            c.drawBitmap(picture, new Rect(sx, sy, sx + pw, sy + ph), r, smooth);
            c.drawRect(r, Art.line(0x70FFFFFF, 1.5f));
        }

        private int cellAt(float px, float py) {
            if (!area.contains(px, py)) return -1;
            int col = Math.min(game.cols - 1, (int) ((px - area.left) / (area.width() / game.cols)));
            int row = Math.min(game.rows - 1, (int) ((py - area.top) / (area.height() / game.rows)));
            return row * game.cols + col;
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (game == null || over) return true;
            x = e.getX();
            y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (peek) {
                        peek = false;
                        drag = -1;
                        break;
                    }
                    downX = x;
                    downY = y;
                    moving = false;
                    drag = cellAt(x, y);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (drag >= 0 && Math.hypot(x - downX, y - downY) > slop) {
                        moving = true;
                        selected = -1;
                    }
                    break;
                case MotionEvent.ACTION_UP: {
                    int to = cellAt(x, y);
                    int d = drag;
                    boolean wasMoving = moving;
                    drag = -1;
                    moving = false;
                    if (d < 0 || to < 0) break;
                    if (wasMoving) put(d, to);
                    else if (selected < 0) selected = to;
                    else {
                        int a = selected;
                        selected = -1;
                        put(a, to);
                    }
                    break;
                }
                case MotionEvent.ACTION_CANCEL:
                    drag = -1;
                    moving = false;
                    break;
                default:
            }
            invalidate();
            return true;
        }

        private void put(int a, int b) {
            if (a == b) return;
            int before = game.correct();
            game.swap(a, b);
            int gained = game.correct() - before;
            if (gained > 1) say("Duas de uma vez! Que olho!");
            else if (gained == 1) sometimes(.2, "Essa é aí mesmo!", "Encaixou!", "Boa!");
            else sometimes(.06, "Hmm, será que é aí?", "Eu acho que essa é do céu. Ou do mar.");
            check();
        }
    }
}
