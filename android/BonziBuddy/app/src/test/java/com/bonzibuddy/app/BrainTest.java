package com.bonzibuddy.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Calendar;

public class BrainTest {
    private static Brain is(Brain.Type type, String arg, String said) {
        Brain b = Brain.read(said);
        assertEquals(said, type, b.type);
        if (arg != null) assertEquals(said, arg, b.arg);
        return b;
    }

    @Test public void memoria() {
        is(Brain.Type.SET_NAME, "João", "Bonzi, meu nome é João!");
        is(Brain.Type.SET_NAME, "Zé", "me chama de Zé");
        is(Brain.Type.GET_NAME, null, "qual é o meu nome?");
        is(Brain.Type.GET_NAME, null, "qual meu nome");
        is(Brain.Type.LIKE, "pão de queijo", "eu gosto de pão de queijo");
        is(Brain.Type.PRAISE, null, "eu gosto de você");
        is(Brain.Type.LIKES, null, "do que eu gosto?");
        is(Brain.Type.NOTE, "comprar leite às 8", "anota: comprar leite às 8");
        is(Brain.Type.NOTES, null, "minhas anotações");
        is(Brain.Type.CLEAR_NOTES, null, "apaga minhas anotações");
        is(Brain.Type.FORGET, null, "esquece tudo");
    }

    @Test public void lembretes() {
        assertEquals(10, is(Brain.Type.REMIND, "beber água", "me lembra de beber água em 10 minutos").minutes);
        assertEquals(120, is(Brain.Type.REMIND, "ligar pro Zé", "me lembre daqui a 2 horas de ligar pro Zé").minutes);
        Brain b = is(Brain.Type.REMIND, "tomar remédio", "me lembra amanhã às 8h30 de tomar remédio");
        assertEquals(510, b.clock);
        assertEquals(true, b.tomorrow);
        assertEquals(935, is(Brain.Type.REMIND, "estudar", "me lembra de estudar às 15:35").clock);
        is(Brain.Type.REMIND_HELP, null, "me lembra de estudar");
        is(Brain.Type.REMIND_HELP, null, "me lembra às 99 de estudar");
        assertEquals(540, is(Brain.Type.DAILY_ON, null, "lembrete diário").clock);
        assertEquals(480, is(Brain.Type.DAILY_ON, null, "lembrete diário às 8").clock);
        is(Brain.Type.DAILY_OFF, null, "desliga o lembrete diário");
        is(Brain.Type.REMINDERS, null, "meus lembretes");
        is(Brain.Type.CLEAR_REMINDERS, null, "apaga os lembretes");
    }

    @Test public void horaPassadaVaiParaAmanha() {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.MARCH, 10, 15, 0, 0);
        long at = Brain.next(c.getTimeInMillis(), 8 * 60, false);
        c.setTimeInMillis(at);
        assertEquals(11, c.get(Calendar.DAY_OF_MONTH));
        assertEquals(8, c.get(Calendar.HOUR_OF_DAY));
    }

    @Test public void contas() {
        assertEquals("14", Brain.math("2 + 3 * 4"));
        assertEquals("20", Brain.math("(2+3)x4"));
        assertEquals("3,5", Brain.math("7 dividido por 2"));
        assertEquals("30", Brain.math("15% de 200"));
        assertEquals("1024", Brain.math("2 elevado a 10"));
        assertNull(Brain.math("5/0"));
        assertNull(Brain.math("2 + "));
        assertNull(Brain.math("bananas"));
        is(Brain.Type.MATH, null, "quanto é 2 mais 2?");
        is(Brain.Type.MATH, null, "12*12");
    }

    @Test public void perguntas() {
        is(Brain.Type.DATE, null, "que dia é hoje?");
        is(Brain.Type.WIKI, "gorila", "o que é um gorila?");
        is(Brain.Type.WIKI, "Santos Dumont", "quem foi Santos Dumont");
        is(Brain.Type.SEARCH, "bolo de banana", "pesquisa bolo de banana");
        is(Brain.Type.INSULT, null, "você é burro");
        is(Brain.Type.PRAISE, null, "valeu Bonzi");
        is(Brain.Type.PRAISE, null, "eu te amo");
    }

    /** O que o Chat já entendia continua com ele. */
    @Test public void naoRoubaComandos() {
        for (String s : new String[]{"conta uma piada", "oi", "procurar nova versão", "abrir e-mail", "quem é você?", "banana", "que horas são?", "sobre"}) {
            is(Brain.Type.NONE, null, s);
        }
    }

    @Test public void wikipedia() throws Exception {
        assertEquals("Gorila é um primata.", Wiki.first("{\"query\":{\"pages\":[{\"extract\":\"Gorila (do grego) é um primata.\"}]}}"));
        assertNull(Wiki.first("{\"batchcomplete\":true}"));
    }
}
