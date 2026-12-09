package com.bonzibuddy.app;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.function.Consumer;

/** Ouvido do Bonzi: reconhecimento de fala em português, no próprio aparelho quando ele oferece. */
final class BonziEars implements RecognitionListener {
    private final Context context;
    private final Consumer<String> heard, problem;
    private SpeechRecognizer recognizer;
    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable giveUp = () -> {
        if (recognizer != null) recognizer.cancel();
        onError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT);
    };
    private boolean onDevice, refuseOnDevice, busy;

    BonziEars(Context c, Consumer<String> heard, Consumer<String> problem) {
        context = c;
        this.heard = heard;
        this.problem = problem;
    }

    void listen() {
        close();
        onDevice = !refuseOnDevice && Build.VERSION.SDK_INT >= 31
                && SpeechRecognizer.isOnDeviceRecognitionAvailable(context);
        if (!onDevice && !SpeechRecognizer.isRecognitionAvailable(context)) {
            problem.accept("Este aparelho não tem reconhecimento de voz. Digite que eu respondo!");
            return;
        }
        recognizer = onDevice ? SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                : SpeechRecognizer.createSpeechRecognizer(context);
        recognizer.setRecognitionListener(this);
        busy = true;
        clock.postDelayed(giveUp, 15000); // alguns reconhecedores nunca respondem
        recognizer.startListening(request());
    }

    private Intent request() {
        return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !isOnline());
    }

    /** Sem internet, pede o reconhecimento baixado no aparelho; com internet, o melhor disponível. */
    private boolean isOnline() {
        try {
            android.net.ConnectivityManager cm = context.getSystemService(android.net.ConnectivityManager.class);
            return cm != null && cm.getActiveNetwork() != null;
        } catch (SecurityException e) {
            return true; // sem permissão para saber: deixa o serviço decidir
        }
    }

    void cancel() {
        clock.removeCallbacks(giveUp);
        busy = false;
        if (recognizer != null) recognizer.cancel();
    }

    void close() {
        clock.removeCallbacks(giveUp);
        busy = false;
        if (recognizer != null) recognizer.destroy();
        recognizer = null;
    }

    @Override
    public void onResults(Bundle results) {
        if (!busy) return;
        busy = false;
        clock.removeCallbacks(giveUp);
        ArrayList<String> all = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (all == null || all.isEmpty() || all.get(0).trim().isEmpty()) problem.accept("Não entendi. Fala de novo?");
        else heard.accept(all.get(0).trim());
    }

    @Override
    public void onError(int error) {
        if (!busy) return;
        busy = false;
        clock.removeCallbacks(giveUp);
        if (onDevice && error >= 12) { // 12 e 13: português não disponível no reconhecedor do aparelho
            refuseOnDevice = true;
            if (Build.VERSION.SDK_INT >= 33 && recognizer != null) recognizer.triggerModelDownload(request());
            listen();
            return;
        }
        switch (error) {
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
            case SpeechRecognizer.ERROR_SERVER:
            case 12:
            case 13:
                problem.accept("Para eu ouvir sem internet, baixe o português nas configurações de voz do Android.");
                break;
            case SpeechRecognizer.ERROR_NO_MATCH:
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                problem.accept("Não ouvi nada. Toque no microfone e fale pertinho!");
                break;
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                problem.accept("Preciso da permissão do microfone para te ouvir.");
                break;
            default:
                problem.accept("Meu ouvido falhou. Tenta de novo?");
        }
    }

    @Override public void onReadyForSpeech(Bundle params) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float db) {}
    @Override public void onBufferReceived(byte[] buffer) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onPartialResults(Bundle partial) {}
    @Override public void onEvent(int type, Bundle params) {}
}
