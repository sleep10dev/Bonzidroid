package com.bonzibuddy.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;

public class AcsFileTest {
    private static AcsFile open(String name) throws Exception {
        return new AcsFile(Files.readAllBytes(new File("src/main/assets/" + name).toPath()));
    }

    private static void everyFrameRenders(AcsFile a) {
        int[] px = new int[a.width * a.height];
        for (AcsFile.Anim anim : a.anims.values()) {
            for (AcsFile.Frame f : anim.frames) {
                for (int m = -1; m < 7; m++) {
                    a.render(f, m, px);
                    if (f.mouths.length == 0) break;
                }
            }
        }
    }

    @Test public void bonziOriginal() throws Exception {
        AcsFile a = open("bonzi.acs");
        assertEquals(200, a.width);
        assertEquals(160, a.height);
        assertEquals(146, a.anims.size());
        everyFrameRenders(a);
        int[] px = new int[a.width * a.height];
        a.render(a.anims.get("RestPose").frames[0], -1, px);
        int painted = 0;
        for (int p : px) if (p != 0) painted++;
        assertTrue("" + painted, painted > 3000 && painted < 16000);
        assertEquals("vazio no canto", 0, px[0]);
    }

    @Test public void peedyOriginal() throws Exception {
        AcsFile a = open("peedy.acs");
        assertEquals(85, a.anims.size());
        everyFrameRenders(a);
    }

    @Test public void merlinOriginal() throws Exception {
        AcsFile a = open("merlin.acs");
        assertTrue(a.anims.containsKey("RestPose") && a.anims.containsKey("Hide"));
        everyFrameRenders(a);
    }

    @Test public void emojisNaoSaoLidos() {
        assertEquals("Oi, você!", Chat.readable("🎤 Oi, você! ♪"));
    }
}
