package com.bonzibuddy.app;

import android.content.Context;

import com.reecedunn.espeak.SpeechSynthesis;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/** Música original do Bonzi: sílabas com a nota em Hz e a velocidade, cantadas pela voz clássica. */
final class Song {
    private static final int SLOWEST = 80; // palavras por minuto que a voz aceita
    private static List<Song> cache;

    final String title;
    private final List<String> events = new ArrayList<>(); // "nota velocidade sílabas" ou "p milissegundos"

    private Song(String title) { this.title = title; }

    static synchronized List<Song> all(Context c) {
        if (cache != null) return cache;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                c.getAssets().open("musicas.txt"), StandardCharsets.UTF_8))) {
            List<String> lines = new ArrayList<>();
            for (String l; (l = in.readLine()) != null; ) lines.add(l);
            cache = parse(lines);
        } catch (IOException e) {
            cache = Collections.emptyList();
        }
        return cache;
    }

    static List<Song> parse(List<String> lines) {
        List<Song> all = new ArrayList<>();
        for (String l : lines) {
            if (l.startsWith("#")) all.add(new Song(l.substring(1)));
            else if (!l.isEmpty() && !all.isEmpty()) all.get(all.size() - 1).events.add(l);
        }
        return all;
    }

    int length() { return events.size(); }

    /** Cada chamada devolve o próximo pedaço, de um segundo ou mais; vazio no fim. */
    Supplier<byte[]> pieces(SpeechSynthesis voice, String name) {
        int rate = voice.sampleRate;
        double[] hz = new double[5]; // nota que a voz dá em cada altura: 0, 25, 50, 75 e 99
        for (int i = 0; i < hz.length; i++) {
            hz[i] = pitchOf(samples(voice.speak("ah", name, 120, Math.min(99, i * 25), 0)), rate);
            if (hz[i] <= 0) return () -> new byte[0];
        }
        Iterator<String> all = events.iterator();
        return () -> piece(voice, name, hz, all);
    }

    private static byte[] piece(SpeechSynthesis voice, String name, double[] hz, Iterator<String> all) {
        int rate = voice.sampleRate;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        while (all.hasNext() && out.size() < rate * 2) {
            String e = all.next();
            String[] p = e.split(" ", 3);
            if (p[0].equals("p")) {
                write(out, new short[Math.min(3000, Integer.parseInt(p[1])) * rate / 1000]);
                continue;
            }
            double note = Integer.parseInt(p[0]);
            int speed = Math.max(20, Integer.parseInt(p[1]));
            int step = 0;
            while (step < hz.length - 1 && hz[step + 1] <= note) step++;
            int next = Math.min(step + 1, hz.length - 1);
            double part = next == step || hz[next] <= hz[step] ? 0
                    : Math.max(0, Math.min(1, (note - hz[step]) / (hz[next] - hz[step])));
            int at = (int) Math.min(99, Math.round((step + part) * 25));
            double got = hz[step] + part * (hz[next] - hz[step]);
            short[] s = trim(samples(voice.speak(p[2], name, Math.max(SLOWEST, Math.min(400, speed)), at, 0)));
            s = resample(s, note / got);
            if (speed < SLOWEST) s = hold(s, SLOWEST / (double) speed, (int) Math.round(rate / note));
            write(out, fade(s, rate / 200));
        }
        return out.toByteArray();
    }

    private static short[] samples(byte[] pcm) {
        short[] s = new short[pcm.length / 2];
        for (int i = 0; i < s.length; i++) s[i] = (short) ((pcm[2 * i] & 255) | pcm[2 * i + 1] << 8);
        return s;
    }

    private static void write(ByteArrayOutputStream out, short[] s) {
        for (short v : s) {
            out.write(v);
            out.write(v >> 8);
        }
    }

    /** Tira o silêncio que a voz põe em volta de cada sílaba. */
    static short[] trim(short[] s) {
        int a = 0, b = s.length;
        while (a < b && Math.abs(s[a]) < 250) a++;
        while (b > a && Math.abs(s[b - 1]) < 250) b--;
        return java.util.Arrays.copyOfRange(s, a, b);
    }

    /** Frequência fundamental por autocorrelação no meio do som; 0 se não houver nota. */
    static double pitchOf(short[] raw, int rate) {
        short[] s = trim(raw);
        int n = Math.min(s.length / 2, rate / 10), from = (s.length - n) / 2;
        int min = rate / 500, max = Math.min(rate / 50, n / 2);
        double best = 0;
        double[] score = new double[Math.max(0, max + 1)];
        for (int lag = min; lag <= max; lag++) {
            double xy = 0, xx = 1, yy = 1;
            for (int i = from; i + lag < from + n; i++) {
                xy += (double) s[i] * s[i + lag];
                xx += (double) s[i] * s[i];
                yy += (double) s[i + lag] * s[i + lag];
            }
            score[lag] = xy / Math.sqrt(xx * yy);
            best = Math.max(best, score[lag]);
        }
        if (best < .3) return 0;
        // o primeiro pico quase tão bom quanto o melhor evita cair uma oitava
        for (int lag = min + 1; lag < max; lag++) {
            if (score[lag] >= best * .93 && score[lag] >= score[lag - 1] && score[lag] >= score[lag + 1]) return rate / (double) lag;
        }
        return 0;
    }

    static short[] resample(short[] s, double ratio) {
        if (Math.abs(ratio - 1) < .01 || s.length == 0) return s;
        short[] r = new short[(int) (s.length / ratio)];
        for (int i = 0; i < r.length; i++) {
            double x = i * ratio;
            int k = (int) x;
            double f = x - k;
            r[i] = (short) (s[Math.min(k, s.length - 1)] * (1 - f) + s[Math.min(k + 1, s.length - 1)] * f);
        }
        return r;
    }

    /** Segura a nota: repete alguns ciclos do trecho mais forte da sílaba. */
    static short[] hold(short[] s, double times, int period) {
        int block = period * 4, extra = (int) (s.length * (Math.min(4, times) - 1));
        if (period < 8 || s.length < block * 3 || extra < block) return s;
        int at = block;
        long loudest = -1;
        for (int i = block; i + block <= s.length - block; i += period) {
            long sum = 0;
            for (int k = i; k < i + block; k++) sum += Math.abs(s[k]);
            if (sum > loudest) {
                loudest = sum;
                at = i;
            }
        }
        int copies = extra / block;
        short[] r = new short[s.length + copies * block];
        System.arraycopy(s, 0, r, 0, at + block);
        for (int c = 1; c <= copies; c++) {
            for (int k = 0; k < block; k++) {
                double f = Math.min(1, k / (double) period); // emenda macia de um ciclo
                int before = Math.min(s.length - 1, at + block + k);
                r[at + c * block + k] = (short) (s[before] * (1 - f) + s[at + k] * f);
            }
        }
        System.arraycopy(s, at + block, r, at + block + copies * block, s.length - at - block);
        return r;
    }

    private static short[] fade(short[] s, int n) {
        n = Math.min(n, s.length / 2);
        for (int i = 0; i < n; i++) {
            s[i] = (short) (s[i] * i / n);
            s[s.length - 1 - i] = (short) (s[s.length - 1 - i] * i / n);
        }
        return s;
    }
}
