package com.bonzibuddy.app.games;

import java.util.Random;

/** Quebra-cabeça de peças quadradas trocadas de lugar, como no Jigsaw do BonziBUDDY. */
public final class Jigsaw {
    public final int cols, rows;
    /** cell[posição] = peça que está ali; resolvido quando cell[i] == i. */
    public final int[] cell;
    public long seconds = 0;
    public int moves = 0;

    public Jigsaw(int cols, int rows) {
        this.cols = cols;
        this.rows = rows;
        cell = new int[cols * rows];
        for (int i = 0; i < cell.length; i++) cell[i] = i;
    }

    public void shuffle(Random rnd) {
        do {
            for (int i = cell.length - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1), t = cell[i];
                cell[i] = cell[j];
                cell[j] = t;
            }
        } while (solved());
        seconds = 0;
        moves = 0;
    }

    public void swap(int a, int b) {
        if (a == b) return;
        int t = cell[a];
        cell[a] = cell[b];
        cell[b] = t;
        moves++;
    }

    public int correct() {
        int n = 0;
        for (int i = 0; i < cell.length; i++) if (cell[i] == i) n++;
        return n;
    }

    public boolean solved() { return correct() == cell.length; }

    /** Coloca uma peça no lugar certo; retorna a posição ou -1 se já resolvido. */
    public int hint() {
        for (int i = 0; i < cell.length; i++) {
            if (cell[i] == i) continue;
            for (int j = 0; j < cell.length; j++) {
                if (cell[j] == i) {
                    swap(i, j);
                    return i;
                }
            }
        }
        return -1;
    }

    public String save() {
        StringBuilder s = new StringBuilder();
        s.append(cols).append(',').append(rows).append(',').append(seconds).append(',').append(moves);
        for (int c : cell) s.append(',').append(c);
        return s.toString();
    }

    /** Retorna null se o texto for inválido. */
    public static Jigsaw load(String s) {
        try {
            String[] p = s.split(",");
            int cols = Integer.parseInt(p[0]), rows = Integer.parseInt(p[1]);
            if (cols < 1 || rows < 1 || p.length != cols * rows + 4) return null;
            Jigsaw g = new Jigsaw(cols, rows);
            g.seconds = Long.parseLong(p[2]);
            g.moves = Integer.parseInt(p[3]);
            boolean[] seen = new boolean[g.cell.length];
            for (int i = 0; i < g.cell.length; i++) {
                g.cell[i] = Integer.parseInt(p[i + 4]);
                if (seen[g.cell[i]]) return null;
                seen[g.cell[i]] = true;
            }
            return g;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
