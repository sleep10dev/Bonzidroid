package com.bonzibuddy.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class SongTest {
    private static short[] tone(double hz) {
        short[] s = new short[22050];
        for (int i = 0; i < s.length; i++) s[i] = (short) (8000 * (Math.sin(2 * Math.PI * hz * i / 22050) + .5 * Math.sin(4 * Math.PI * hz * i / 22050)));
        return s;
    }

    @Test public void achaEMudaANota() {
        assertEquals(130, Song.pitchOf(tone(130), 22050), 2);
        assertEquals(195, Song.pitchOf(Song.resample(tone(130), 1.5), 22050), 3);
        short[] longer = Song.hold(tone(220.5), 2, 100);
        assertTrue(longer.length > 42000);
        assertEquals(220.5, Song.pitchOf(longer, 22050), 3);
    }

    @Test public void todasAsMusicasSaoLidas() throws Exception {
        List<Song> all = Song.parse(Files.readAllLines(Paths.get("src/main/assets/musicas.txt"), StandardCharsets.UTF_8));
        assertEquals(19, all.size());
        for (Song s : all) assertTrue(s.title, s.length() > 50);
    }
}
