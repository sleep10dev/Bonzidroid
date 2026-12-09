package com.bonzibuddy.app;

import java.text.Normalizer;
import java.util.Locale;

/** Descobre o que o usuário quer pelas palavras digitadas (mesma ordem de prioridade de antes). */
public final class Chat {
    public enum Intent {
        JOKE, FACT, SONG, STORY, FORTUNE, TIME, CHECKERS, SOLITAIRE, JIGSAW, BROWSER, MAIL, OPTIONS, SPEEDUP, UPDATE,
        GREETING, SHARE, DANCE, GOODBYE, ABOUT, HELP, UNKNOWN
    }

    private Chat() {}

    public static Intent intent(String text) {
        String s = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String w = " " + s.replaceAll("[^a-z0-9]+", " ").trim() + " ";
        if (starts(w, "piada")) return Intent.JOKE;
        if (starts(w, "curios", "fato")) return Intent.FACT;
        if (starts(w, "canta", "musica", "song")) return Intent.SONG;
        if (starts(w, "histor")) return Intent.STORY;
        if (starts(w, "sorte", "fortune")) return Intent.FORTUNE;
        if (starts(w, "hora", "time")) return Intent.TIME;
        if (word(w, "damas", "dama", "checkers")) return Intent.CHECKERS;
        if (word(w, "paciencia", "solitaire")) return Intent.SOLITAIRE;
        if (starts(w, "quebra cabeca", "jigsaw")) return Intent.JIGSAW;
        if (starts(w, "internet", "navega")) return Intent.BROWSER;
        if (word(w, "opcoes", "opcao", "skin", "skins")) return Intent.OPTIONS;
        if (word(w, "e mail", "email", "emails", "e mails", "correio")) return Intent.MAIL;
        if (starts(w, "speedup", "speed up", "aceler")) return Intent.SPEEDUP;
        if (starts(w, "atualiz", "versao nova", "nova versao")) return Intent.UPDATE;
        if (starts(w, "compart")) return Intent.SHARE;
        if (starts(w, "danca", "dance")) return Intent.DANCE;
        if (word(w, "tchau", "bye", "sair")) return Intent.GOODBYE;
        if (word(w, "sobre", "about")) return Intent.ABOUT;
        if (word(w, "ajuda", "help")) return Intent.HELP;
        if (word(w, "oi", "ola", "hello", "hi")) return Intent.GREETING;
        return Intent.UNKNOWN;
    }

    /** Tira emojis e setas, que seriam soletrados ou quebrariam a biblioteca nativa. */
    static String readable(String text) {
        StringBuilder b = new StringBuilder();
        for (char ch : text.toCharArray()) b.append(ch < 0x2190 && ch != 0x200D ? ch : ' ');
        return b.toString().trim();
    }

    private static boolean starts(String w, String... prefixes) {
        for (String p : prefixes) if (w.contains(" " + p)) return true;
        return false;
    }

    private static boolean word(String w, String... words) {
        for (String p : words) if (w.contains(" " + p + " ")) return true;
        return false;
    }
}
