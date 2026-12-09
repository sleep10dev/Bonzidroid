package com.reecedunn.espeak;

import java.io.ByteArrayOutputStream;

/**
 * Ponte para a libttsespeak.so oficial do eSpeak NG 1.52 (GPL v3).
 * O nome do pacote e dos métodos é exigido pela biblioteca nativa.
 */
public final class SpeechSynthesis {
    private static final int RATE = 1, VOLUME = 2, PITCH = 3, RANGE = 4;

    static {
        System.loadLibrary("ttsespeak");
        nativeClassInit();
    }

    private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
    public final int sampleRate;

    /** path = pasta que contém espeak-ng-data. */
    public SpeechSynthesis(String path) {
        sampleRate = nativeCreate(path);
    }

    /** PCM 16 bits mono; vazio se a voz não existir. */
    public byte[] speak(String text, String voice, int wordsPerMinute, int pitch) {
        return speak(text, voice, wordsPerMinute, pitch, 45);
    }

    /** range 0 = tom fixo, para cantar. */
    public byte[] speak(String text, String voice, int wordsPerMinute, int pitch, int range) {
        pcm.reset();
        if (!nativeSetVoiceByName(voice)) return new byte[0];
        nativeSetParameter(RATE, wordsPerMinute);
        nativeSetParameter(VOLUME, 100);
        nativeSetParameter(PITCH, pitch);
        nativeSetParameter(RANGE, range);
        nativeSynthesize(text, false);
        return pcm.toByteArray();
    }

    /** Chamado pela biblioteca nativa. */
    private void nativeSynthCallback(byte[] audio) {
        if (audio != null) pcm.write(audio, 0, audio.length);
    }

    private static native final boolean nativeClassInit();
    private native final int nativeCreate(String path);
    private native final boolean nativeSetVoiceByName(String name);
    private native final boolean nativeSetParameter(int parameter, int value);
    private native final boolean nativeSynthesize(String text, boolean isSsml);
}
