package com.bonzibuddy.app.games;

import static com.bonzibuddy.app.games.Solitaire.FOUND;
import static com.bonzibuddy.app.games.Solitaire.PILES;
import static com.bonzibuddy.app.games.Solitaire.STOCK;
import static com.bonzibuddy.app.games.Solitaire.TAB;
import static com.bonzibuddy.app.games.Solitaire.WASTE;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.bonzibuddy.app.Art;
import com.bonzibuddy.app.BonziSprite;
import com.bonzibuddy.app.R;
import com.bonzibuddy.app.Skin;
import com.bonzibuddy.app.Ui;

import java.util.List;

/** Paciência do Bonzi (Bonzi's Solitaire): Klondike sobre pranchas, com cartas de bambu. */
public class SolitaireActivity extends GameActivity {
    private static final String[] THEMES = {"Praia", "Selva", "Ruínas"};
    private static final String[] SUITS = {"♦︎", "♥︎", "♣︎", "♠︎"};
    private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};

    private Solitaire game;
    private Table view;
    private boolean over;
    private int[] hint;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        view = new Table(this);
        layout();
        Solitaire saved = Solitaire.load(Skin.prefs(this).getString("solitaire", null));
        if (saved != null && !saved.won()) {
            game = saved;
            say("Guardei as suas cartas! Só espiei um pouquinho.");
        } else {
            start();
        }
    }

    private void start() {
        game = Solitaire.deal(pref("solitaireDraw", 1) == 3 ? 3 : 1, rnd);
        over = false;
        hint = null;
        say("Cartas na mesa! Eu embaralhei com os pés.", "Paciência é comigo mesmo. Eu espero banana amadurecer!");
        view.invalidate();
    }

    private int pref(String key, int def) { return Skin.prefs(this).getInt(key, def); }
    private void put(String key, int v) { Skin.prefs(this).edit().putInt(key, v).apply(); }
    private boolean help() { return Skin.prefs(this).getBoolean("solitaireHelp", true); }
    private int theme() { return Math.max(0, Math.min(2, pref("solitaireTheme", 0))); }

    @Override String title() { return "Paciência do Bonzi"; }
    @Override View board() { return view; }
    @Override Art.Painter titlePainter() { return theme() == 2 ? Art.stone(0xFF8E8A7C) : Art.wood(theme() == 1 ? 0xFFA8672C : 0xFF8F8478); }
    @Override Art.Painter background() {
        return theme() == 0 ? Art.sand() : theme() == 1 ? Art.foliage(0xFF2E6E28) : Art.stone(0xFF6E6A5C);
    }
    @Override Art.Painter buttonPainter() { return Art.bevel(0xFFD4D0C8); }
    @Override int buttonColor() { return 0xFF000000; }

    @Override void addButtons() {
        addButton("Arquivo", () -> Ui.menu(this, "Arquivo", new String[]{"Novo jogo", "Sair"}, i -> {
            if (i == 1) finish();
            else if (over) start();
            else Ui.confirm(this, "Paciência do Bonzi", "Dar as cartas de novo?", this::start);
        }));
        addButton("Opções", this::options);
        addButton("Desfazer", () -> {
            if (over || !game.undo()) say("Não tem nada para desfazer!");
            hint = null;
            view.invalidate();
        });
        addButton("Dica", this::showHint);
    }

    private void options() {
        int draw = pref("solitaireDraw", 1);
        Ui.menu(this, "Opções", new String[]{"Variação: virar " + draw + (draw == 1 ? " carta" : " cartas"),
                "Tema: " + THEMES[theme()], "Voz do Bonzi: " + (audio() ? "ligada" : "desligada"),
                "Ajuda durante o jogo: " + (help() ? "ligada" : "desligada"), "Como jogar"}, i -> {
            if (i == 0) Ui.choose(this, "Variação", new String[]{"Virar 1 carta", "Virar 3 cartas"}, draw == 3 ? 1 : 0, k -> {
                put("solitaireDraw", k == 1 ? 3 : 1);
                say("Combinado! Vale a partir do próximo jogo.");
            });
            else if (i == 1) Ui.choose(this, "Tema", THEMES, theme(), k -> {
                put("solitaireTheme", k);
                view.forget();
                layout();
            });
            else if (i == 2) toggleAudio();
            else if (i == 3) {
                Skin.prefs(this).edit().putBoolean("solitaireHelp", !help()).apply();
                say(help() ? "Pode deixar, eu dou uns palpites!" : "Minha boca é um túmulo. De bananas.");
            } else Ui.info(this, "Como jogar", "Monte os quatro naipes do Ás ao Rei nas bases, lá em cima à direita.\n\n"
                    + "• Nas colunas, desça alternando vermelho e preto.\n• Só um Rei pode ocupar uma coluna vazia.\n"
                    + "• Arraste as cartas, ou toque nelas que eu acho um lugar.\n• Toque no monte para virar cartas.");
        });
    }

    @Override String chatter() {
        if (over) return "Vitória! Quer jogar mais uma?";
        return Ui.pick("Essas cartas são de bambu. Não pode comer!", "Liberte primeiro as cartas viradas para baixo!",
                "Não tenha pressa de esvaziar uma coluna se não tiver um Rei.", "Se travar, toque em Dica!");
    }

    private void showHint() {
        if (over) return;
        hint = game.hint();
        if (hint == null) say("Xi, não vejo mais nenhuma jogada. Vamos dar as cartas de novo?");
        else if (hint[0] == STOCK) say("Que tal virar uma carta do monte?");
        else {
            int card = game.pile(hint[0]).get(hint[1]);
            say("Psiu! Olhe bem para o " + name(card) + "!");
        }
        view.invalidate();
    }

    private static String name(int card) {
        String[] r = {"Ás", "2", "3", "4", "5", "6", "7", "8", "9", "10", "Valete", "Dama", "Rei"};
        String[] s = {"ouros", "copas", "paus", "espadas"};
        return r[Solitaire.rank(card)] + " de " + s[Solitaire.suit(card)];
    }

    private void moved(int to) {
        hint = null;
        if (game.won()) {
            over = true;
            Skin.prefs(this).edit().remove("solitaire").apply();
            say("Você ganhou! Em " + clockText(game.seconds) + "! Estou batendo palmas com as quatro mãos!");
        } else if (to >= FOUND && to < TAB) {
            sometimes(.15, "Isso aí!", "Mais uma para a base!", "Muito bem!");
        }
    }

    private void mistake(int from, int index, int to) {
        if (!help()) return;
        int card = game.pile(from).get(index);
        if (to >= TAB && game.pile(to).isEmpty()) say("Só um Rei pode morar em coluna vazia!");
        else if (to >= TAB && Solitaire.red(card) == Solitaire.red(game.pile(to).get(game.pile(to).size() - 1)))
            say("As cores têm que alternar: vermelho, preto, vermelho...");
        else if (to >= TAB) say("A carta de cima tem que ser uma a menos!");
        else if (to >= FOUND) say("As bases vão do Ás ao Rei, cada uma com o seu naipe!");
    }

    @Override void onSecond() {
        if (game == null || over) return;
        game.seconds++;
        view.invalidate();
    }

    @Override void saveGame() {
        if (game != null && !over) Skin.prefs(this).edit().putString("solitaire", game.save()).apply();
    }

    // ---- Mesa -----------------------------------------------------------------------------

    private final class Table extends View {
        private final Drawable bonziArt = BonziSprite.portrait(SolitaireActivity.this, 0);
        private final Drawable peedyArt = BonziSprite.portrait(SolitaireActivity.this, 1);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        private float cw, ch, gap, left, top;
        private int from = -1, index;
        private float downX, downY, dx, dy;
        private boolean dragging;
        private Drawable planks;

        Table(Context c) {
            super(c);
            setContentDescription("Mesa de paciência");
            forget();
        }

        void forget() {
            int t = theme();
            android.graphics.Bitmap found = null;
            try (java.io.InputStream in = getAssets().open("jogos/mesa" + (t + 1) + ".jpg")) {
                found = android.graphics.BitmapFactory.decodeStream(in);
            } catch (java.io.IOException e) {
                android.util.Log.w("Bonzi", "mesa", e);
            }
            android.graphics.Bitmap table = found;
            planks = Art.of((c, w, h) -> {
                if (table != null) { // cobre a mesa toda, a partir da folhagem da esquerda
                    float k = Math.max(w / (float) table.getWidth(), h / (float) table.getHeight());
                    c.drawBitmap(table, null, new RectF(0, 0, table.getWidth() * k, table.getHeight() * k),
                            new Paint(Paint.FILTER_BITMAP_FLAG));
                    return;
                }
                float ph = Ui.dp(64);
                Art.Painter p = t == 2 ? Art.stone(0xFF7C7768) : Art.wood(t == 1 ? 0xFF6E4A24 : 0xFF9A9084);
                for (float y = 0; y < h; y += ph) {
                    c.save();
                    c.translate(0, y);
                    c.clipRect(0, 0, w, ph);
                    p.paint(c, w, (int) ph);
                    c.restore();
                }
                for (int i = 0; i < 4; i++) {
                    Art.leaf(c, w, h, Ui.dp(50), 185 + i * 24, 0xFF3F8F35);
                    Art.leaf(c, 0, h, Ui.dp(44), -10 - i * 24, 0xFF4F9F3F);
                }
            });
        }

        private void measureCards() {
            float status = Ui.dp(20);
            float w = getWidth() - Ui.dp(8), h = getHeight() - status;
            cw = Math.min(w / 7.6f, h * .27f / 1.4f);
            ch = cw * 1.4f;
            gap = Math.min(cw * .14f, (w - 7 * cw) / 6);
            left = (getWidth() - 7 * cw - 6 * gap) / 2;
            top = Ui.dp(6);
        }

        private float colX(int c) { return left + c * (cw + gap); }

        /** Distância entre cartas abertas da coluna, encolhida se não couber. */
        private float fan(int pile) {
            int n = game.pile(pile).size(), d = game.down[pile - TAB];
            float room = getHeight() - Ui.dp(22) - tabTop() - ch, f = ch * .3f;
            float units = d * .5f + Math.max(0, n - d - 1);
            return units * f > room ? room / units : f;
        }

        private float tabTop() { return top + ch + ch * .18f; }

        private RectF rect(int pile, int i) {
            float x, y = top;
            if (pile == STOCK) x = colX(0);
            else if (pile == WASTE) {
                int n = game.pile(WASTE).size(), shown = Math.min(n, game.drawCount == 3 ? 3 : 1);
                x = colX(1) + Math.max(0, i - (n - shown)) * cw * .28f;
            } else if (pile < TAB) x = colX(pile - FOUND + 3);
            else {
                x = colX(pile - TAB);
                float f = fan(pile);
                int d = game.down[pile - TAB];
                y = tabTop() + Math.min(i, d) * f * .5f + Math.max(0, i - d) * f;
            }
            return new RectF(x, y, x + cw, y + ch);
        }

        @Override protected void onDraw(Canvas c) {
            planks.setBounds(0, 0, getWidth(), getHeight());
            planks.draw(c);
            if (game == null) return;
            measureCards();

            // nichos entalhados
            for (int p = 0; p < PILES; p++) {
                RectF r = rect(p, 0);
                if (p == WASTE) r.offsetTo(colX(1), top);
                c.drawRoundRect(r, cw * .08f, cw * .08f, Art.fill(0x40000000));
                c.drawRoundRect(r, cw * .08f, cw * .08f, Art.line(0x60FFFFFF, Ui.dp(1)));
                if (p >= FOUND && p < TAB) {
                    text(c, SUITS[p - FOUND], r.centerX(), r.centerY(), cw * .7f, 0x90000000, Paint.Align.CENTER);
                } else if (p == STOCK) {
                    text(c, "↻", r.centerX(), r.centerY(), cw * .6f, 0x90000000, Paint.Align.CENTER);
                }
            }
            for (int p = 0; p < PILES; p++) {
                List<Integer> l = game.pile(p);
                int n = l.size();
                int first = p >= TAB ? 0 : p == WASTE ? Math.max(0, n - (game.drawCount == 3 ? 4 : 2)) : Math.max(0, n - 2);
                for (int i = first; i < n; i++) {
                    if (dragging && p == from && i >= index) break;
                    boolean up = p != STOCK && (p < TAB || i >= game.down[p - TAB]);
                    card(c, rect(p, i), l.get(i), up);
                }
            }
            if (hint != null) {
                Paint glow = Art.line(0xFFFFF04A, Ui.dp(3));
                RectF a = hint[0] == STOCK ? rect(STOCK, 0) : rect(hint[0], hint[1]);
                RectF b = hint[0] == STOCK ? a : rect(hint[2], Math.max(0, game.pile(hint[2]).size() - 1));
                c.drawRoundRect(a, cw * .08f, cw * .08f, glow);
                c.drawRoundRect(b, cw * .08f, cw * .08f, glow);
            }
            if (dragging) {
                List<Integer> l = game.pile(from);
                for (int i = index; i < l.size(); i++) {
                    RectF r = rect(from, i);
                    r.offset(dx, dy);
                    card(c, r, l.get(i), true);
                }
            }
            float y = getHeight() - Ui.dp(20);
            c.drawRect(0, y, getWidth(), getHeight(), Art.fill(0xFFD4D0C8));
            text(c, "Tempo de jogo: " + game.seconds + " s", Ui.dp(8), y + Ui.dp(10), Ui.dp(12), 0xFF000000, Paint.Align.LEFT);
        }

        private void text(Canvas c, String s, float x, float cy, float size, int color, Paint.Align align) {
            txt.setTypeface(Typeface.DEFAULT_BOLD);
            txt.setTextSize(size);
            txt.setColor(color);
            txt.setTextAlign(align);
            c.drawText(s, x, cy - (txt.ascent() + txt.descent()) / 2, txt);
        }

        private void card(Canvas c, RectF r, int card, boolean up) {
            float rad = cw * .08f;
            if (!up) {
                c.drawRoundRect(r, rad, rad, Art.fill(0xFFB9A04A));
                c.save();
                c.clipRect(r.left + rad, r.top, r.right - rad, r.bottom);
                for (int i = 0; i < 6; i++) {
                    float x = r.left + cw * i / 6f;
                    c.drawRect(x, r.top, x + cw / 6f - 1, r.bottom, Art.fill(i % 2 == 0 ? 0xFFD3BC63 : 0xFFC2A94F));
                    for (int k = 0; k < 3; k++) {
                        float ny = r.top + ch * ((k + (i % 2) * .5f) / 3f + .08f);
                        c.drawLine(x, ny, x + cw / 6f, ny, Art.line(0xFF7D6A24, 1.5f));
                    }
                }
                c.restore();
                c.save();
                c.rotate(-18, r.centerX(), r.centerY());
                Art.sign(c, "BONZI", r.centerX(), r.centerY(), cw * .26f, 0xFF7B2FB0, 0xFFFFF4C0);
                c.restore();
                c.drawRoundRect(r, rad, rad, Art.line(0xFF4A3C10, Ui.dp(1)));
                return;
            }
            c.drawRoundRect(r, rad, rad, Art.fill(0xFFFFFFF4));
            c.drawRoundRect(r, rad, rad, Art.line(0xFF404040, 1));
            int col = Solitaire.red(card) ? 0xFFCC1515 : 0xFF101010, rank = Solitaire.rank(card);
            String suit = SUITS[Solitaire.suit(card)];
            float s = cw * .34f;
            text(c, RANKS[rank], r.left + cw * .08f, r.top + s * .58f, s, col, Paint.Align.LEFT);
            text(c, suit, r.right - cw * .07f, r.top + s * .58f, s * .95f, col, Paint.Align.RIGHT);
            if (rank >= 10) {
                Drawable d = rank == 10 ? peedyArt : bonziArt;
                d.setBounds((int) (r.left + cw * .12f), (int) (r.top + ch * .34f), (int) (r.right - cw * .12f), (int) (r.bottom - ch * .03f));
                d.draw(c);
                if (rank == 12) text(c, "♛︎", r.centerX(), r.top + ch * .34f, cw * .34f, 0xFFD9A400, Paint.Align.CENTER);
                if (rank == 11) text(c, "✿︎", r.centerX() + cw * .16f, r.top + ch * .42f, cw * .26f, 0xFFE0409A, Paint.Align.CENTER);
            } else {
                text(c, suit, r.centerX(), r.top + ch * .64f, cw * .66f, col, Paint.Align.CENTER);
            }
        }

        /** {pilha, índice} sob o ponto; null se não houver. */
        private int[] hit(float x, float y) {
            for (int p = PILES - 1; p >= 0; p--) {
                int n = game.pile(p).size();
                if (n == 0) {
                    if (rect(p, 0).contains(x, y)) return new int[]{p, -1};
                    continue;
                }
                int low = p >= TAB ? 0 : n - 1;
                for (int i = n - 1; i >= low; i--) if (rect(p, i).contains(x, y)) return new int[]{p, i};
            }
            return null;
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (game == null || over) return true;
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    from = -1;
                    dragging = false;
                    int[] h = hit(x, y);
                    if (h == null) break;
                    downX = x;
                    downY = y;
                    dx = dy = 0;
                    from = h[0];
                    index = h[1];
                    break;
                }
                case MotionEvent.ACTION_MOVE:
                    if (from < 0) break;
                    dx = x - downX;
                    dy = y - downY;
                    if (!dragging && Math.hypot(dx, dy) > slop && game.canPick(from, index)) dragging = true;
                    if (dragging) invalidate();
                    break;
                case MotionEvent.ACTION_UP:
                    if (from >= 0) {
                        if (dragging) drop();
                        else if (Math.hypot(x - downX, y - downY) <= slop * 2) tapped();
                    }
                    reset();
                    break;
                case MotionEvent.ACTION_CANCEL:
                    reset();
                    break;
                default:
            }
            return true;
        }

        private void reset() {
            from = -1;
            dragging = false;
            invalidate();
        }

        private void tapped() {
            if (from == STOCK) {
                hint = null;
                if (!game.draw()) say("O monte acabou!");
                return;
            }
            if (!game.canPick(from, index)) return;
            int to = game.autoTarget(from, index);
            if (to >= 0 && game.move(from, index, to)) moved(to);
            else if (help() && from != FOUND) sometimes(.4, "Essa não tem para onde ir agora.", "Hmm, essa vai ter que esperar.");
        }

        private void drop() {
            RectF d = rect(from, index);
            d.offset(dx, dy);
            int best = -1, near = -1;
            float bestArea = 0, nearArea = 0;
            for (int p = FOUND; p < PILES; p++) {
                if (p == from) continue;
                RectF r = rect(p, Math.max(0, game.pile(p).size() - 1));
                if (p >= TAB) r.bottom += ch * .3f;
                RectF o = new RectF();
                if (!o.setIntersect(r, d)) continue;
                float area = o.width() * o.height();
                if (area > nearArea) {
                    nearArea = area;
                    near = p;
                }
                if (area > bestArea && game.canMove(from, index, p)) {
                    bestArea = area;
                    best = p;
                }
            }
            if (best >= 0) {
                game.move(from, index, best);
                moved(best);
            } else if (near >= 0 && nearArea > cw * ch * .25f) {
                mistake(from, index, near);
            }
        }
    }
}
