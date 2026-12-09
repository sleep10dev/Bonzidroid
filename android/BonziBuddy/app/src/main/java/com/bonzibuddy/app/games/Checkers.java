package com.bonzibuddy.app.games;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Regras das damas americanas (8x8, 12 peças). Jogador = verdes (positivo, sobe o tabuleiro);
 * Bonzi = roxos (negativo, desce). Captura é obrigatória. Sem dependências de Android.
 */
public final class Checkers {
    public static final int PLAYER = 1, BONZI = -1;
    /** Meias-jogadas só de damas, sem captura, até declarar empate. */
    static final int DRAW_LIMIT = 80;

    public final int[] b = new int[64];
    public int turn = PLAYER;
    public int quiet = 0;

    public Checkers() {
        for (int i = 0; i < 64; i++) {
            int r = i / 8, c = i % 8;
            if ((r + c) % 2 == 1) b[i] = r < 3 ? -1 : r > 4 ? 1 : 0;
        }
    }

    public Checkers copy() {
        Checkers o = new Checkers();
        System.arraycopy(b, 0, o.b, 0, 64);
        o.turn = turn;
        o.quiet = quiet;
        return o;
    }

    /** Cada jogada é o caminho de casas: origem, (pousos intermediários), destino. */
    public List<int[]> legal() {
        List<int[]> jumps = new ArrayList<>(), steps = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            if (b[i] * turn <= 0) continue;
            int piece = b[i];
            b[i] = 0;
            List<Integer> path = new ArrayList<>();
            path.add(i);
            jumps(i, piece, new boolean[64], path, jumps);
            b[i] = piece;
            for (int[] d : dirs(piece)) {
                int t = at(i, d[0], d[1]);
                if (t >= 0 && b[t] == 0) steps.add(new int[]{i, t});
            }
        }
        return jumps.isEmpty() ? steps : jumps;
    }

    private void jumps(int from, int piece, boolean[] taken, List<Integer> path, List<int[]> out) {
        boolean extended = false;
        for (int[] d : dirs(piece)) {
            int mid = at(from, d[0], d[1]), to = at(from, 2 * d[0], 2 * d[1]);
            if (to < 0 || b[to] != 0 || b[mid] * piece >= 0 || taken[mid]) continue;
            extended = true;
            taken[mid] = true;
            path.add(to);
            if (Math.abs(piece) == 1 && isCrownRow(to, piece)) out.add(toArray(path));
            else jumps(to, piece, taken, path, out);
            path.remove(path.size() - 1);
            taken[mid] = false;
        }
        if (!extended && path.size() > 1) out.add(toArray(path));
    }

    private static int[] toArray(List<Integer> l) {
        int[] a = new int[l.size()];
        for (int i = 0; i < a.length; i++) a[i] = l.get(i);
        return a;
    }

    private static int[][] dirs(int piece) {
        if (Math.abs(piece) == 2) return new int[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        int dr = piece > 0 ? -1 : 1;
        return new int[][]{{dr, -1}, {dr, 1}};
    }

    private static int at(int i, int dr, int dc) {
        int r = i / 8 + dr, c = i % 8 + dc;
        return r < 0 || r > 7 || c < 0 || c > 7 ? -1 : r * 8 + c;
    }

    private static boolean isCrownRow(int i, int piece) {
        return piece > 0 ? i / 8 == 0 : i / 8 == 7;
    }

    public static boolean isCapture(int[] m) {
        return Math.abs(m[0] / 8 - m[1] / 8) == 2;
    }

    /** Aplica a jogada e passa a vez. Retorna true se a peça virou dama. */
    public boolean apply(int[] m) {
        int piece = b[m[0]];
        boolean capture = isCapture(m);
        b[m[0]] = 0;
        if (capture) for (int k = 1; k < m.length; k++) b[(m[k - 1] + m[k]) / 2] = 0;
        int end = m[m.length - 1];
        boolean crowned = Math.abs(piece) == 1 && isCrownRow(end, piece);
        b[end] = crowned ? piece * 2 : piece;
        quiet = capture || Math.abs(piece) == 1 ? 0 : quiet + 1;
        turn = -turn;
        return crowned;
    }

    public int count(int side) {
        int n = 0;
        for (int p : b) if (p * side > 0) n++;
        return n;
    }

    public boolean isDraw() {
        return quiet >= DRAW_LIMIT;
    }

    /** PLAYER ou BONZI se alguém venceu (o outro não tem jogadas); 0 caso contrário. */
    public int winner() {
        return legal().isEmpty() ? -turn : 0;
    }

    /** Melhor jogada para quem está na vez (alfa-beta); null se não houver. */
    public int[] best(int depth, Random rnd) {
        List<int[]> ms = legal();
        Collections.shuffle(ms, rnd);
        int[] best = null;
        int alpha = -1_000_000;
        for (int[] m : ms) {
            Checkers n = copy();
            n.apply(m);
            int v = -n.search(depth - 1, -1_000_000, -alpha);
            if (best == null || v > alpha) {
                best = m;
                alpha = Math.max(alpha, v);
            }
        }
        return best;
    }

    private int search(int depth, int alpha, int beta) {
        if (isDraw()) return 0;
        List<int[]> ms = legal();
        if (ms.isEmpty()) return -100_000 - depth;
        if (depth <= 0) return score();
        for (int[] m : ms) {
            Checkers n = copy();
            n.apply(m);
            int v = -n.search(depth - 1, -beta, -alpha);
            if (v >= beta) return v;
            alpha = Math.max(alpha, v);
        }
        return alpha;
    }

    private int score() {
        int s = 0;
        for (int i = 0; i < 64; i++) {
            int p = b[i];
            if (p == 0) continue;
            int side = p > 0 ? 1 : -1, r = i / 8, c = i % 8;
            int v = Math.abs(p) == 2 ? 170 : 100 + 3 * (side > 0 ? 7 - r : r);
            if (c > 1 && c < 6) v += 2;
            s += side * v;
        }
        return s * turn;
    }

    public String save() {
        StringBuilder s = new StringBuilder().append(turn).append(',').append(quiet);
        for (int p : b) s.append(',').append(p);
        return s.toString();
    }

    /** Retorna null se o texto for inválido. */
    public static Checkers load(String s) {
        try {
            String[] p = s.split(",");
            if (p.length != 66) return null;
            Checkers g = new Checkers();
            g.turn = Integer.parseInt(p[0]) > 0 ? PLAYER : BONZI;
            g.quiet = Integer.parseInt(p[1]);
            for (int i = 0; i < 64; i++) {
                g.b[i] = Integer.parseInt(p[i + 2]);
                if (Math.abs(g.b[i]) > 2) return null;
            }
            return g;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
