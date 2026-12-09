package com.bonzibuddy.app;

import static com.bonzibuddy.app.games.Solitaire.FOUND;
import static com.bonzibuddy.app.games.Solitaire.STOCK;
import static com.bonzibuddy.app.games.Solitaire.TAB;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.bonzibuddy.app.games.Solitaire;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class SolitaireTest {
    private static Solitaire empty() {
        Solitaire g = Solitaire.deal(1, new Random(1));
        for (List<Integer> p : g.piles) p.clear();
        Arrays.fill(g.down, 0);
        return g;
    }

    @Test public void deal() {
        Solitaire g = Solitaire.deal(1, new Random(1));
        for (int c = 0; c < 7; c++) {
            assertEquals(c + 1, g.pile(TAB + c).size());
            assertEquals(c, g.down[c]);
        }
        assertEquals(24, g.pile(STOCK).size());
        assertNotNull(Solitaire.load(g.save()));
    }

    @Test public void drawThreeAndRecycleKeepsOrder() {
        Solitaire g = Solitaire.deal(3, new Random(2));
        String stock = g.pile(STOCK).toString();
        for (int i = 0; i < 8; i++) g.draw();
        assertTrue(g.pile(STOCK).isEmpty());
        g.draw();
        assertEquals(stock, g.pile(STOCK).toString());
    }

    @Test public void rules() {
        Solitaire g = empty();
        g.pile(TAB).add(8);               // 9 de ouros
        g.pile(TAB + 1).add(3 * 13 + 7);  // 8 de espadas
        g.pile(TAB + 2).add(13 + 7);      // 8 de copas
        g.pile(TAB + 3).add(2 * 13);      // ás de paus
        g.pile(TAB + 4).add(2 * 13 + 12); // rei de paus
        assertFalse("mesma cor", g.canMove(TAB + 2, 0, TAB));
        assertTrue(g.move(TAB + 1, 0, TAB));
        assertFalse("só rei em coluna vazia", g.canMove(TAB + 2, 0, TAB + 1));
        assertTrue(g.canMove(TAB + 4, 0, TAB + 1));
        assertFalse("base de outro naipe", g.canMove(TAB + 3, 0, FOUND));
        assertTrue(g.move(TAB + 3, 0, FOUND + 2));
        assertTrue(g.canPick(TAB, 0));
    }

    @Test public void movingRunFlipsCardAndUndoRestores() {
        Solitaire g = empty();
        g.pile(TAB).add(5);
        g.pile(TAB).add(8);
        g.pile(TAB).add(3 * 13 + 7);
        g.down[0] = 1;
        g.pile(TAB + 1).add(2 * 13 + 9);
        String before = g.save();
        assertFalse(g.canPick(TAB, 0));
        assertTrue(g.move(TAB, 1, TAB + 1));
        assertEquals(0, g.down[0]);
        assertEquals(3, g.pile(TAB + 1).size());
        assertTrue(g.undo());
        assertEquals(before, g.save());
        assertFalse(g.undo());
    }

    /** Joga partidas inteiras pelas dicas: nunca perde cartas e chega a vencer algumas. */
    @Test public void hintsArePlayableAndSomeGamesAreWon() {
        int wins = 0;
        for (int seed = 0; seed < 60; seed++) {
            Solitaire g = Solitaire.deal(1, new Random(seed));
            int idle = 0;
            for (int i = 0; i < 2000 && !g.won() && idle < 60; i++) {
                int[] h = g.hint();
                if (h == null) break;
                if (h[0] == STOCK) {
                    idle++;
                    assertTrue(g.draw());
                } else {
                    idle = 0;
                    assertTrue(g.move(h[0], h[1], h[2]));
                }
            }
            assertNotNull("seed " + seed, Solitaire.load(g.save()));
            if (g.won()) wins++;
        }
        assertTrue("vitórias: " + wins, wins > 0);
    }

    @Test public void corruptedSaveIsRejected() {
        assertNull(Solitaire.load(null));
        assertNull(Solitaire.load("1;2;3"));
        assertNull(Solitaire.load(empty().save()));
    }
}
