package com.bonzibuddy.app.games;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Paciência Klondike. Carta = naipe*13 + valor (0=Ás..12=Rei); naipes na ordem das bases do
 * original: 0 ouros, 1 copas, 2 paus, 3 espadas. Sem dependências de Android.
 */
public final class Solitaire {
    public static final int STOCK = 0, WASTE = 1, FOUND = 2, TAB = 6, PILES = 13;
    private static final int MAX_UNDO = 300;

    public final List<List<Integer>> piles = new ArrayList<>();
    /** Quantas cartas do início de cada coluna estão viradas para baixo. */
    public final int[] down = new int[7];
    public int drawCount = 1;
    public long seconds = 0;
    private final ArrayDeque<String> undo = new ArrayDeque<>();

    private Solitaire() {
        for (int i = 0; i < PILES; i++) piles.add(new ArrayList<>());
    }

    public static Solitaire deal(int drawCount, Random rnd) {
        Solitaire g = new Solitaire();
        g.drawCount = drawCount;
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < 52; i++) deck.add(i);
        Collections.shuffle(deck, rnd);
        for (int c = 0; c < 7; c++) {
            for (int k = 0; k <= c; k++) g.pile(TAB + c).add(deck.remove(deck.size() - 1));
            g.down[c] = c;
        }
        g.pile(STOCK).addAll(deck);
        return g;
    }

    public static int suit(int card) { return card / 13; }
    public static int rank(int card) { return card % 13; }
    public static boolean red(int card) { return suit(card) < 2; }

    public List<Integer> pile(int i) { return piles.get(i); }

    /** Vira carta(s) do monte; se vazio, recicla o descarte. False se não há nada a virar. */
    public boolean draw() {
        List<Integer> s = pile(STOCK), w = pile(WASTE);
        if (s.isEmpty() && w.isEmpty()) return false;
        remember();
        if (s.isEmpty()) {
            Collections.reverse(w);
            s.addAll(w);
            w.clear();
        } else {
            for (int i = 0; i < drawCount && !s.isEmpty(); i++) w.add(s.remove(s.size() - 1));
        }
        return true;
    }

    /** As cartas a partir de index podem ser pegas juntas? */
    public boolean canPick(int from, int index) {
        List<Integer> p = pile(from);
        if (from == STOCK || index < 0 || index >= p.size()) return false;
        if (from < TAB) return index == p.size() - 1;
        return index >= down[from - TAB];
    }

    public boolean canMove(int from, int index, int to) {
        if (from == to || to < FOUND || !canPick(from, index)) return false;
        List<Integer> p = pile(from), t = pile(to);
        int card = p.get(index);
        if (to < TAB) {
            return index == p.size() - 1 && suit(card) == to - FOUND && rank(card) == t.size();
        }
        if (t.isEmpty()) return rank(card) == 12;
        int top = t.get(t.size() - 1);
        return red(card) != red(top) && rank(card) == rank(top) - 1;
    }

    public boolean move(int from, int index, int to) {
        if (!canMove(from, index, to)) return false;
        remember();
        List<Integer> p = pile(from), run = new ArrayList<>(p.subList(index, p.size()));
        p.subList(index, p.size()).clear();
        pile(to).addAll(run);
        if (from >= TAB && down[from - TAB] >= p.size()) down[from - TAB] = Math.max(0, p.size() - 1);
        return true;
    }

    /** Destino automático ao tocar numa carta (base primeiro); -1 se nenhum. */
    public int autoTarget(int from, int index) {
        if (from >= FOUND && from < TAB) return -1;
        for (int to = FOUND; to < PILES; to++) {
            // mover uma coluna inteira para outra coluna vazia não serve para nada
            if (from >= TAB && to >= TAB && index == 0 && pile(to).isEmpty()) continue;
            if (canMove(from, index, to)) return to;
        }
        return -1;
    }

    /** Dica {de, índice, para}; {STOCK,-1,WASTE} = virar o monte; null = sem jogadas. */
    public int[] hint() {
        for (int from = WASTE; from < PILES; from++) {
            if (from >= FOUND && from < TAB) continue;
            int i = pile(from).size() - 1;
            for (int to = FOUND; to < TAB; to++) if (canMove(from, i, to)) return new int[]{from, i, to};
        }
        for (int from = TAB; from < PILES; from++) {
            int i = down[from - TAB];
            if (i >= pile(from).size()) continue;
            for (int to = TAB; to < PILES; to++) {
                if (i == 0 && (pile(to).isEmpty() || !kingWaiting())) continue;
                if (canMove(from, i, to)) return new int[]{from, i, to};
            }
        }
        int w = pile(WASTE).size() - 1;
        for (int to = TAB; to < PILES; to++) if (canMove(WASTE, w, to)) return new int[]{WASTE, w, to};
        return pile(STOCK).isEmpty() && pile(WASTE).isEmpty() ? null : new int[]{STOCK, -1, WASTE};
    }

    /** Há um rei esperando por uma coluna vazia? */
    private boolean kingWaiting() {
        for (int c = 0; c < 7; c++) {
            if (down[c] > 0 && rank(pile(TAB + c).get(down[c])) == 12) return true;
        }
        for (int x : pile(WASTE)) if (rank(x) == 12) return true;
        for (int x : pile(STOCK)) if (rank(x) == 12) return true;
        return false;
    }

    public boolean won() {
        for (int i = FOUND; i < TAB; i++) if (pile(i).size() != 13) return false;
        return true;
    }

    public boolean undo() {
        if (undo.isEmpty()) return false;
        long t = seconds;
        read(undo.pop());
        seconds = t;
        return true;
    }

    private void remember() {
        undo.push(save());
        if (undo.size() > MAX_UNDO) undo.removeLast();
    }

    public String save() {
        StringBuilder s = new StringBuilder().append(drawCount).append(';').append(seconds).append(';');
        for (int d : down) s.append(d).append(',');
        for (List<Integer> p : piles) {
            s.append(';');
            for (int c : p) s.append(c).append(',');
        }
        return s.toString();
    }

    private void read(String text) {
        String[] f = text.split(";", -1);
        if (f.length != PILES + 3) throw new IllegalArgumentException("formato");
        drawCount = Integer.parseInt(f[0]);
        seconds = Long.parseLong(f[1]);
        String[] d = f[2].split(",");
        for (int i = 0; i < 7; i++) down[i] = Integer.parseInt(d[i]);
        for (int i = 0; i < PILES; i++) {
            List<Integer> p = pile(i);
            p.clear();
            for (String x : f[3 + i].split(",")) if (!x.isEmpty()) p.add(Integer.parseInt(x));
        }
    }

    /** Retorna null se o texto for inválido (baralho incompleto inclusive). */
    public static Solitaire load(String s) {
        try {
            Solitaire g = new Solitaire();
            g.read(s);
            boolean[] seen = new boolean[52];
            for (List<Integer> p : g.piles) {
                for (int c : p) {
                    if (seen[c]) return null;
                    seen[c] = true;
                }
            }
            for (boolean b : seen) if (!b) return null;
            for (int c = 0; c < 7; c++) {
                int n = g.pile(TAB + c).size();
                if (g.down[c] < 0 || g.down[c] > Math.max(0, n - 1)) return null;
            }
            return g.drawCount == 1 || g.drawCount == 3 ? g : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override public String toString() { return save() + Arrays.toString(down); }
}
