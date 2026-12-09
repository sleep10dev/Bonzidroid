package com.bonzibuddy.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ChatTest {
    private static void check(Chat.Intent expected, String... texts) {
        for (String t : texts) assertEquals(t, expected, Chat.intent(t));
    }

    @Test public void everyCommandStillWorks() {
        check(Chat.Intent.JOKE, "conta uma piada", "Piadas!");
        check(Chat.Intent.FACT, "curiosidade", "um fato");
        check(Chat.Intent.SONG, "canta aí", "música", "sing a song");
        check(Chat.Intent.STORY, "historia", "HISTÓRIA");
        check(Chat.Intent.FORTUNE, "sorte", "fortune");
        check(Chat.Intent.TIME, "que horas são?", "time");
        check(Chat.Intent.GREETING, "oi", "Olá, Bonzi", "hello", "hi");
        check(Chat.Intent.SHARE, "compartilhar");
        check(Chat.Intent.DANCE, "dança", "dance");
        check(Chat.Intent.GOODBYE, "tchau", "bye", "quero sair");
        check(Chat.Intent.ABOUT, "sobre");
        check(Chat.Intent.HELP, "ajuda", "help");
    }

    @Test public void newCommands() {
        check(Chat.Intent.CHECKERS, "vamos jogar damas");
        check(Chat.Intent.SOLITAIRE, "paciência");
        check(Chat.Intent.JIGSAW, "quebra-cabeça");
        check(Chat.Intent.BROWSER, "abrir a internet");
        check(Chat.Intent.OPTIONS, "opções");
        check(Chat.Intent.SPEEDUP, "acelera meu celular", "speedup");
        check(Chat.Intent.UPDATE, "tem atualização?", "procurar nova versão");
    }

    /** Antes "oi", "ola" e "hi" casavam no meio de outras palavras. */
    @Test public void noFalseGreetings() {
        check(Chat.Intent.UNKNOWN, "coisa", "escola", "chiclete", "banana");
    }
}
