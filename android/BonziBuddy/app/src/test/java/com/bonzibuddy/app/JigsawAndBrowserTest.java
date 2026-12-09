package com.bonzibuddy.app;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.bonzibuddy.app.browser.Address;
import com.bonzibuddy.app.browser.PageList;
import com.bonzibuddy.app.games.Jigsaw;

import org.junit.Test;

import java.util.Random;

public class JigsawAndBrowserTest {
    @Test public void jigsawShuffleAndSolveByHints() {
        for (int seed = 0; seed < 50; seed++) {
            Jigsaw j = new Jigsaw(8, 6);
            j.shuffle(new Random(seed));
            assertFalse(j.solved());
            assertArrayEquals(j.cell, Jigsaw.load(j.save()).cell);
            int n = 0;
            while (j.hint() >= 0) n++;
            assertTrue(j.solved());
            assertTrue(n <= 47);
        }
    }

    @Test public void jigsawRejectsBadSave() {
        assertNull(Jigsaw.load("2,1,0,0,1,1"));
        assertNull(Jigsaw.load("-1,-2,0,0,0,1"));
        assertNull(Jigsaw.load(""));
        assertNull(Jigsaw.load(null));
    }

    @Test public void address() {
        String q = "https://s/?q=";
        assertEquals("https://example.com", Address.resolve(" example.com ", q));
        assertEquals("http://a.b/c", Address.resolve("http://a.b/c", q));
        assertEquals("http://192.168.0.1:80/x", Address.resolve("192.168.0.1:80/x", q));
        assertEquals("https://s/?q=gorila+roxo", Address.resolve("gorila roxo", q));
        assertEquals("https://s/?q=javascript%3Aalert%281%29", Address.resolve("javascript:alert(1)", q));
        assertEquals("https://s/?q=file%3A%2F%2F%2Fetc", Address.resolve("file:///etc", q));
        assertEquals(Address.HOME, Address.resolve("bonzi:home", q));
        assertNull(Address.resolve("  ", q));
        assertTrue(Address.isWeb("https://x"));
        assertFalse(Address.isWeb("intent://x"));
    }

    @Test public void pageList() {
        PageList l = new PageList(3);
        for (int i = 0; i < 5; i++) l.add("t" + i, "u" + i, i);
        l.add("de novo", "u3", 9);
        assertEquals(3, l.pages.size());
        assertEquals("de novo", l.pages.get(0).title);
        PageList r = PageList.fromJson(l.toJson(), 3);
        assertEquals(l.toJson(), r.toJson());
        assertTrue(r.remove("u3"));
        assertFalse(r.has("u3"));
        assertEquals(0, PageList.fromJson("{ruim", 3).pages.size());
    }
}
