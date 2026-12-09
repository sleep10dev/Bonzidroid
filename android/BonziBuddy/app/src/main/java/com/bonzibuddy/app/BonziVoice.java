package com.bonzibuddy.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import com.reecedunn.espeak.SpeechSynthesis;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Iterator;
import java.util.function.Supplier;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Voz do personagem, compartilhada por todas as telas. A voz clássica (robótica) é o eSpeak NG, que funciona
 * sem internet; se ele não abrir no aparelho, ou se o usuário preferir, fala a voz do Android.
 */
public final class BonziVoice {
    public static final String[] NAMES = {"Clássica (robótica)", "Do Android"};
    public static final String[] SPEEDS = {"Devagar", "Normal", "Rápida"};
    public static final String[] PITCHES = {"Grave", "Normal", "Agudo"};
    private static final int[] WORDS_PER_MINUTE = {120, 157, 200}; // 157 é a do Bonzi original
    private static final int[] PITCH = {25, 50, 75};
    private static final String DATA_VERSION = "1.52.0-bonzi2";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private static final Set<BonziSprite> FACES = Collections.newSetFromMap(new WeakHashMap<>());

    private static Context app;
    private static TextToSpeech tts;
    private static boolean ttsReady, initialized;
    private static Runnable whenInitialized;
    private static SpeechSynthesis espeak; // só na thread WORK
    private static boolean espeakBroken;   // só na thread WORK
    private static volatile int turn;
    private static volatile boolean speaking;

    private BonziVoice() {}

    private static int get(Context c, String key, int normal) {
        return Math.max(0, Math.min(2, Skin.prefs(c).getInt(key, normal)));
    }

    public static int voice(Context c) { return Math.min(1, get(c, "voice", 0)); }
    public static int speed(Context c) { return get(c, "voice_speed", 1); }
    public static int pitch(Context c) { return get(c, "voice_pitch", 1); }

    public static void save(Context c, int voice, int speed, int pitch) {
        Skin.prefs(c).edit().putInt("voice", voice).putInt("voice_speed", speed).putInt("voice_pitch", pitch).apply();
    }

    public static boolean isSpeaking() { return speaking; }

    static void watch(BonziSprite s) { FACES.add(s); }

    static void unwatch(BonziSprite s) { FACES.remove(s); }

    /** Liga a voz se preciso; done roda quando a inicialização termina, com ou sem sucesso. */
    public static void init(Context c, Runnable done) {
        app = c.getApplicationContext();
        if (tts != null) {
            if (initialized && done != null) done.run();
            else if (done != null) whenInitialized = done;
            return;
        }
        whenInitialized = done;
        WORK.execute(BonziVoice::openEspeak);
        tts = new TextToSpeech(app, status -> {
            initialized = true;
            if (status == TextToSpeech.SUCCESS && tts != null) {
                int r = tts.setLanguage(new Locale("pt", "BR"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.US);
                }
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) { over(id); }
                    @Override public void onError(String id) { over(id); }
                    private void over(String id) { quiet(Integer.parseInt(id)); }
                });
                ttsReady = true;
            }
            Runnable w = whenInitialized;
            whenInitialized = null;
            if (w != null) w.run();
        });
    }

    public static void speak(String text) {
        if (app != null) speak(text, Skin.character(app), voice(app), speed(app), pitch(app));
    }

    public static void speak(String text, int who, int voice, int speed, int pitch) {
        if (app == null) return;
        stop();
        int mine = turn;
        String clean = Chat.readable(text);
        if (clean.isEmpty()) return;
        int wpm = WORDS_PER_MINUTE[speed], tone = PITCH[pitch];
        speaking = true;
        mouth(0);
        if (voice == 1) speakAndroid(clean, who, wpm, tone, mine);
        else WORK.execute(() -> speakClassic(clean, who, wpm, tone, mine));
    }

    public static void stop() {
        turn++;
        speaking = false;
        if (tts != null) tts.stop();
        mouth(-1);
    }

    public static void shutdown() {
        stop();
        if (tts != null) tts.shutdown();
        tts = null;
        ttsReady = initialized = false;
        whenInitialized = null;
    }

    // ---- Voz do Android -------------------------------------------------------------------

    private static void speakAndroid(String text, int who, int wpm, int tone, int mine) {
        if (!ttsReady || tts == null) {
            quiet(mine);
            return;
        }
        tts.setSpeechRate(wpm / 165f * Persona.PACE[who]);
        tts.setPitch((.6f + tone / 100f) * Persona.TONE[who]);
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, String.valueOf(mine)) != TextToSpeech.SUCCESS) {
            quiet(mine);
            return;
        }
        // O TTS do Android não entrega o som: a boca mexe em ritmo fixo.
        MAIN.post(new Runnable() {
            private final int[] shapes = {2, 0, 4, 1, 3, 0, 2};
            private int step;

            @Override public void run() {
                if (mine != turn || !speaking) return;
                mouth(shapes[step++ % shapes.length]);
                MAIN.postDelayed(this, 110);
            }
        });
    }

    // ---- Voz clássica ---------------------------------------------------------------------

    private static void openEspeak() {
        if (espeak != null || espeakBroken) return;
        try {
            File base = app.getNoBackupFilesDir();
            File mark = new File(base, "espeak-" + DATA_VERSION);
            if (!mark.exists()) {
                unzip(base);
                new FileOutputStream(mark).close();
            }
            SpeechSynthesis s = new SpeechSynthesis(base.getPath());
            if (s.sampleRate <= 0) throw new IOException("sem dados de voz");
            espeak = s;
        } catch (IOException | RuntimeException | LinkageError e) {
            Log.w("BonziVoice", "eSpeak indisponível", e);
            espeakBroken = true;
        }
    }

    private static void unzip(File base) throws IOException {
        byte[] buf = new byte[65536];
        try (ZipInputStream in = new ZipInputStream(app.getAssets().open("espeak.zip"))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                File out = new File(base, e.getName());
                File dir = out.getParentFile();
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException(dir.getPath());
                try (FileOutputStream o = new FileOutputStream(out)) {
                    for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
                }
            }
        }
    }

    /** Canta uma música inteira; qualquer fala nova interrompe. */
    static void sing(Song song) {
        if (app == null) return;
        stop();
        int mine = turn;
        speaking = true;
        mouth(0);
        WORK.execute(() -> {
            if (mine != turn) return;
            openEspeak();
            if (espeak == null) quiet(mine);
            else playPcm(song.pieces(espeak, "en-us+bonzi"), mine);
        });
    }

    private static void speakClassic(String text, int who, int wpm, int tone, int mine) {
        if (mine != turn) return;
        openEspeak();
        byte[] pcm = espeak == null ? new byte[0] : espeak.speak(text, Persona.VOICE[who], Math.round(wpm * Persona.PACE[who]), tone);
        if (mine != turn) return;
        if (pcm.length == 0) {
            MAIN.post(() -> {
                if (mine == turn) speakAndroid(text, who, wpm, tone, mine);
            });
            return;
        }
        Iterator<byte[]> once = Collections.singletonList(pcm).iterator();
        playPcm(() -> once.hasNext() ? once.next() : new byte[0], mine);
    }

    private static void playPcm(Supplier<byte[]> pieces, int mine) {
        int rate = espeak.sampleRate, chunk = rate / 25 * 2; // 40 ms
        AudioTrack t = null;
        try {
            int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            t = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(Math.max(min, chunk * 6)).build();
            t.play();
            for (byte[] pcm; mine == turn && (pcm = pieces.get()).length > 0; ) {
                loud(pcm);
                for (int at = 0; at < pcm.length && mine == turn; at += chunk) {
                    int n = Math.min(chunk, pcm.length - at);
                    int shape = shape(pcm, at, n);
                    MAIN.postDelayed(() -> {
                        if (mine == turn && speaking) mouth(shape);
                    }, 180);
                    if (t.write(pcm, at, n) < 0) break;
                }
            }
            if (mine == turn) {
                t.stop(); // toca o que falta no buffer
                Thread.sleep(400);
            } else {
                t.pause();
                t.flush();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            Log.w("BonziVoice", "falha no áudio", e);
        } finally {
            if (t != null) t.release();
        }
        quiet(mine);
    }

    /** Deixa a fala alta e sempre no mesmo volume; os picos são arredondados em vez de estourar. */
    static void loud(byte[] pcm) {
        double sum = 0;
        int count = 0;
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            int v = (pcm[i] & 255) | pcm[i + 1] << 8;
            if (Math.abs(v) < 200) continue; // as pausas não contam
            sum += (double) v * v;
            count++;
        }
        if (count == 0) return;
        double gain = Math.min(12, 13000 / Math.sqrt(sum / count));
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            int v = (pcm[i] & 255) | pcm[i + 1] << 8;
            int out = (int) (32000 * Math.tanh(v * gain / 32000));
            pcm[i] = (byte) out;
            pcm[i + 1] = (byte) (out >> 8);
        }
    }

    /** Formato da boca (0 fechada a 4 bem aberta) pelo volume do trecho. */
    static int shape(byte[] pcm, int at, int n) {
        long sum = 0;
        int count = n / 2;
        for (int i = 0; i < count; i++) {
            sum += Math.abs((pcm[at + 2 * i] & 255) | pcm[at + 2 * i + 1] << 8);
        }
        int level = count == 0 ? 0 : (int) (sum / count);
        return level < 600 ? 0 : level < 4000 ? 1 : level < 8000 ? 2 : level < 12000 ? 3 : 4;
    }

    private static void quiet(int mine) {
        MAIN.post(() -> {
            if (mine != turn) return;
            speaking = false;
            mouth(-1);
        });
    }

    private static void mouth(int m) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(() -> mouth(m));
            return;
        }
        for (BonziSprite s : FACES) s.setMouth(m);
    }
}
