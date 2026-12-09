package com.bonzibuddy.app.games;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import com.bonzibuddy.app.Art;
import com.bonzibuddy.app.Skin;
import com.bonzibuddy.app.Ui;

import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Damas na Praia (Bonzi's Beach Checkers): caranguejos verdes (você) contra roxos (Bonzi). */
public class CheckersActivity extends GameActivity {
    private static final int GREEN = 0xFF3FB83A, PURPLE = 0xFF8E3FC4;
    private static final String[] LEVELS = {"Fácil", "Médio", "Difícil"};

    private Checkers game;
    private List<int[]> moves = Collections.emptyList();
    /** Caminho já tocado pelo jogador na jogada atual. */
    private int[] path = {};
    private boolean busy, over, thinking;
    /** Muda a cada partida nova, para descartar animações e jogadas antigas. */
    private int round;
    private Board view;

    // animação em curso
    private int[] animPath;
    private float animAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        view = new Board(this);
        layout();
        Checkers saved = Checkers.load(Skin.prefs(this).getString("checkers", null));
        if (saved != null && saved.winner() == 0 && !saved.isDraw()) {
            game = saved;
            say("Voltou! Nosso jogo está do jeitinho que você deixou.");
            nextTurn();
        } else {
            start();
        }
    }

    private void start() {
        round++;
        game = new Checkers();
        animPath = null;
        busy = over = false;
        say("Areia, sol e damas! Você fica com os caranguejos verdes. Pode começar!",
                "Vamos jogar damas na praia! Prometo não jogar areia em você.");
        nextTurn();
    }

    @Override String title() { return "Damas na Praia"; }
    @Override View board() { return view; }
    @Override Art.Painter titlePainter() { return Art.wood(0xFFA8672C); }
    @Override Art.Painter background() { return Art.scene(Art.BEACH); }
    @Override Art.Painter buttonPainter() { return Art.stone(0xFF8E8A7C); }
    @Override int buttonColor() { return 0xFFFFFFFF; }

    @Override void addButtons() {
        addButton("Começar jogo", () -> {
            if (over || game.count(1) + game.count(-1) == 24) start();
            else Ui.confirm(this, "Damas na Praia", "Começar um jogo novo?", this::start);
        });
        addButton("Opções", this::options);
        addButton("Sair", this::finish);
    }

    private int level() { return Math.max(0, Math.min(2, Skin.prefs(this).getInt("checkersLevel", 1))); }

    private void options() {
        Ui.menu(this, "Opções", new String[]{"Dificuldade: " + LEVELS[level()],
                "Voz do Bonzi: " + (audio() ? "ligada" : "desligada"), "Como jogar"}, i -> {
            if (i == 0) Ui.choose(this, "Dificuldade", LEVELS, level(), k -> {
                Skin.prefs(this).edit().putInt("checkersLevel", k).apply();
                say(k == 2 ? "Difícil? Agora eu vou jogar com os dois pés também!"
                        : k == 0 ? "Tá bom, eu jogo de olho fechado." : "Combinado, nem tanto ao mar, nem tanto à areia.");
            });
            else if (i == 1) toggleAudio();
            else Ui.info(this, "Como jogar", "Toque num caranguejo verde e depois na casa de destino.\n\n"
                        + "• Os caranguejos andam na diagonal, sempre para a frente.\n"
                        + "• Se der para capturar, tem que capturar (em sequência, se possível).\n"
                        + "• Quem chega ao outro lado ganha uma coroa e anda para trás também.\n"
                        + "• Ganha quem deixar o outro sem jogadas.");
        });
    }

    @Override String chatter() {
        if (over) return "Vamos de novo? Toque em Começar jogo!";
        if (thinking) return "Shhh! Estou pensando...";
        return Ui.pick("É a sua vez! Olhe bem as casas marcadas.",
                "Fique de olho nas bordas: lá ninguém te captura!",
                "Guardar a última fileira evita que eu ganhe coroas. Ops, não era pra contar!",
                "Meu caranguejo da sorte se chama Beliscão.");
    }

    // ---- Andamento ------------------------------------------------------------------------

    private void nextTurn() {
        path = new int[0];
        moves = Collections.emptyList();
        view.invalidate();
        int w = game.winner();
        if (w != 0 || game.isDraw()) {
            end(w);
            return;
        }
        if (game.turn == Checkers.PLAYER) {
            moves = game.legal();
            return;
        }
        thinking = true;
        final int mine = round, depth = new int[]{2, 4, 6}[level()];
        final Checkers copy = game.copy();
        new Thread(() -> {
            int[] m = copy.best(depth, new Random());
            handler.postDelayed(() -> {
                if (mine != round) return;
                thinking = false;
                play(m);
            }, 500);
        }, "damas").start();
    }

    private void play(int[] m) {
        busy = true;
        moves = Collections.emptyList();
        animPath = m;
        animAt = 0;
        final int mine = round;
        ValueAnimator a = ValueAnimator.ofFloat(0, m.length - 1);
        a.setDuration(320L * (m.length - 1));
        a.addUpdateListener(v -> {
            if (mine != round) return;
            animAt = (float) v.getAnimatedValue();
            view.invalidate();
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                if (mine != round) return;
                animPath = null;
                busy = false;
                int side = game.turn;
                boolean capture = Checkers.isCapture(m);
                boolean crowned = game.apply(m);
                comment(side, capture, m.length - 1, crowned);
                nextTurn();
            }
        });
        a.start();
    }

    private void comment(int side, boolean capture, int hops, boolean crowned) {
        if (game.winner() != 0) return;
        if (side == Checkers.PLAYER) {
            if (crowned) say("Uau, um caranguejo rei! Posso ver a coroa?", "Coroado! Vossa Majestade de casca dura!");
            else if (capture && hops > 1) say("Nossa! Foram " + hops + " de uma vez! Você andou treinando?");
            else if (capture) say("Ai! Esse era o meu favorito!", "Boa jogada, amigo!", "Ei, devolve o meu caranguejo!");
            else sometimes(.2, "Hmm, boa jogada!", "Interessante...", "Você está indo muito bem!");
        } else {
            if (crowned) say("Olha a coroa do Bonzi! Quem é o rei da selva?", "Rei da praia! Rei da praia!");
            else if (capture) say("Peguei! Ha ha!", "Desculpe, estava com fome de caranguejo!", "Nhac!");
            else sometimes(.15, "Sua vez!", "Quero ver sair dessa!", "Vai na fé, você consegue!");
        }
    }

    private void end(int winner) {
        over = true;
        Skin.prefs(this).edit().remove("checkers").apply();
        if (winner == Checkers.PLAYER) say("Você venceu! Parabéns! Vou ali chorar na areia.", "Perdi! Acho que vou manter meu emprego de macaco... melhor continuar contando piadas.");
        else if (winner == Checkers.BONZI) say("Ganhei! Mas você jogou muito bem. Revanche?", "O Bonzi venceu! Não fique triste, quer uma banana?");
        else say("Empate! Que tal dividir um coco?");
    }

    private void tap(int sq) {
        if (busy || over || thinking || moves.isEmpty()) return;
        if (game.b[sq] > 0 && (path.length == 0 || sq != path[0])) {
            path = new int[0];
            for (int[] m : moves) if (m[0] == sq) path = new int[]{sq};
            if (path.length == 0) {
                say(Checkers.isCapture(moves.get(0)) ? "Você tem que capturar! Olhe os caranguejos marcados."
                        : "Esse caranguejo está sem saída.");
            }
        } else if (path.length > 0) {
            int[] chosen = null, longer = null;
            for (int[] m : moves) {
                if (!startsWith(m, path)) continue;
                if (m.length > path.length && m[path.length] == sq) {
                    if (m.length == path.length + 1) chosen = m;
                    else longer = m;
                }
            }
            if (chosen != null) {
                play(chosen);
            } else if (longer != null) {
                path = java.util.Arrays.copyOf(longer, path.length + 1);
            } else if (path.length == 1) {
                path = new int[0];
            }
        }
        view.invalidate();
    }

    private static boolean startsWith(int[] m, int[] prefix) {
        if (m.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) if (m[i] != prefix[i]) return false;
        return true;
    }

    @Override void saveGame() {
        if (game != null && !over) Skin.prefs(this).edit().putString("checkers", game.save()).apply();
    }

    // ---- Desenho --------------------------------------------------------------------------

    private final class Board extends View {
        private float x0, y0, cell;

        Board(Context c) {
            super(c);
            setContentDescription("Tabuleiro de damas");
        }

        @Override protected void onDraw(Canvas c) {
            cell = (Math.min(getWidth(), getHeight()) - Ui.dp(28)) / 8f;
            x0 = (getWidth() - cell * 8) / 2;
            y0 = (getHeight() - cell * 8) / 2;
            float m = Ui.dp(9);
            RectF frame = new RectF(x0 - m, y0 - m, x0 + cell * 8 + m, y0 + cell * 8 + m);
            c.save();
            c.translate(frame.left, frame.top);
            c.clipRect(0, 0, frame.width(), frame.height());
            Art.wood(0xFF9A6A34).paint(c, (int) frame.width(), (int) frame.height());
            c.restore();
            Paint light = Art.fill(0xFFF7E8BE), dark = Art.fill(0xFFB98A4C), ripple = Art.line(0x30FFFFFF, Ui.dp(1));
            for (int i = 0; i < 64; i++) {
                float x = x0 + i % 8 * cell, y = y0 + i / 8 * cell;
                boolean d = (i / 8 + i % 8) % 2 == 1;
                c.drawRect(x, y, x + cell, y + cell, d ? dark : light);
                if (d) for (int k = 1; k < 4; k++) {
                    c.drawArc(new RectF(x + cell * .1f, y + cell * k / 4, x + cell * .9f, y + cell * (k / 4f + .2f)), 200, 140, false, ripple);
                }
            }
            if (game == null) return;

            Paint can = Art.line(0xFFFFF04A, Ui.dp(2)), go = Art.fill(0xB0FFF04A);
            for (int[] mv : moves) {
                if (path.length == 0) {
                    square(c, mv[0], can);
                } else if (startsWith(mv, path) && mv.length > path.length) {
                    int t = mv[path.length];
                    c.drawCircle(x0 + (t % 8 + .5f) * cell, y0 + (t / 8 + .5f) * cell, cell * .17f, go);
                }
            }
            if (path.length > 0) square(c, path[path.length - 1], Art.line(0xFFFFFFFF, Ui.dp(3)));

            int moving = animPath != null ? animPath[0] : path.length > 1 ? path[0] : -1;
            for (int i = 0; i < 64; i++) {
                int p = game.b[i];
                if (p != 0 && i != moving) piece(c, p, x0 + (i % 8 + .5f) * cell, y0 + (i / 8 + .5f) * cell);
            }
            if (animPath != null) {
                int k = Math.min((int) animAt, animPath.length - 2);
                float f = animAt - k;
                int a = animPath[k], b = animPath[k + 1];
                float px = x0 + (a % 8 + (b % 8 - a % 8) * f + .5f) * cell;
                float py = y0 + (a / 8 + (b / 8 - a / 8) * f + .5f) * cell;
                if (Checkers.isCapture(animPath)) py -= Math.sin(f * Math.PI) * cell * .5;
                piece(c, game.b[animPath[0]], px, py);
            } else if (path.length > 1) {
                int s = path[path.length - 1];
                piece(c, game.b[path[0]], x0 + (s % 8 + .5f) * cell, y0 + (s / 8 + .5f) * cell);
            }
        }

        private void square(Canvas c, int i, Paint p) {
            float x = x0 + i % 8 * cell, y = y0 + i / 8 * cell, d = Ui.dp(2);
            c.drawRect(x + d, y + d, x + cell - d, y + cell - d, p);
        }

        private void piece(Canvas c, int p, float x, float y) {
            Art.crab(c, x, y + cell * .06f, cell * .4f, p > 0 ? GREEN : PURPLE, Math.abs(p) == 2);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP && cell > 0) {
                int col = (int) Math.floor((e.getX() - x0) / cell), row = (int) Math.floor((e.getY() - y0) / cell);
                if (col >= 0 && col < 8 && row >= 0 && row < 8) tap(row * 8 + col);
            }
            return true;
        }
    }
}
