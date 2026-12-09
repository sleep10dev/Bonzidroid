package com.bonzibuddy.app;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.bonzibuddy.app.games.Checkers;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class CheckersTest {
    private static Checkers empty() {
        Checkers g = new Checkers();
        Arrays.fill(g.b, 0);
        return g;
    }

    private static long perft(Checkers g, int d) {
        if (d == 0) return 1;
        long n = 0;
        for (int[] m : g.legal()) {
            Checkers c = g.copy();
            c.apply(m);
            n += perft(c, d - 1);
        }
        return n;
    }

    /** Contagens conhecidas das damas americanas: valida o gerador de jogadas inteiro. */
    @Test public void perftMatchesPublishedNumbers() {
        long[] expected = {1, 7, 49, 302, 1469, 7361, 36768, 179740};
        for (int d = 1; d < expected.length; d++) assertEquals("d=" + d, expected[d], perft(new Checkers(), d));
    }

    @Test public void captureIsMandatoryAndMulti() {
        Checkers g = empty();
        g.b[56] = 1;
        g.b[49] = -1;
        g.b[35] = -1;
        g.b[46] = 1;
        List<int[]> l = g.legal();
        assertEquals(1, l.size());
        assertArrayEquals(new int[]{56, 42, 28}, l.get(0));
        g.apply(l.get(0));
        assertEquals(0, g.count(Checkers.BONZI));
        assertEquals(Checkers.PLAYER, g.winner());
    }

    @Test public void crowningEndsTheMoveAndKingsGoBack() {
        Checkers g = empty();
        g.b[17] = 1;  // (2,1)
        g.b[10] = -1; // (1,2) -> pula para (0,3) e vira dama
        g.b[12] = -1; // (1,4) poderia ser pulado por uma dama: a jogada acaba ao coroar
        assertEquals(1, g.legal().size());
        assertArrayEquals(new int[]{17, 3}, g.legal().get(0));
        assertTrue(g.apply(g.legal().get(0)));
        assertEquals(2, g.b[3]);
        g.turn = Checkers.PLAYER;
        assertArrayEquals(new int[]{3, 21}, g.legal().get(0));
    }

    @Test public void drawAfterQuietMoves() {
        Checkers g = empty();
        g.b[1] = 2;
        g.b[62] = -2;
        int[][] cycle = {{1, 8}, {62, 55}, {8, 1}, {55, 62}};
        for (int i = 0; i < 80; i++) {
            assertTrue(!g.isDraw());
            g.apply(cycle[i % 4]);
        }
        assertTrue(g.isDraw());
    }

    @Test public void bonziBeatsRandomPlayer() {
        int wins = 0;
        for (int seed = 0; seed < 6; seed++) {
            Checkers g = new Checkers();
            Random r = new Random(seed);
            while (g.winner() == 0 && !g.isDraw()) {
                List<int[]> l = g.legal();
                g.apply(g.turn == Checkers.BONZI ? g.best(4, r) : l.get(r.nextInt(l.size())));
            }
            if (g.winner() == Checkers.BONZI) wins++;
        }
        assertTrue("vitórias: " + wins, wins >= 5);
    }

    @Test public void saveLoad() {
        Checkers g = new Checkers();
        g.apply(g.legal().get(2));
        assertEquals(g.save(), Checkers.load(g.save()).save());
        assertNull(Checkers.load("lixo"));
        assertNull(Checkers.load(null));
    }
}
