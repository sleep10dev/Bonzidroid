package com.bonzibuddy.app;

import java.text.Normalizer;
import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Entende pedidos com conteúdo: memória, lembretes, contas e perguntas. O resto fica com o Chat. */
final class Brain {
    enum Type {
        SET_NAME, GET_NAME, LIKE, LIKES, NOTE, NOTES, CLEAR_NOTES, FORGET,
        REMIND, REMIND_HELP, REMINDERS, CLEAR_REMINDERS, DAILY_ON, DAILY_OFF,
        MATH, DATE, WIKI, SEARCH, PRAISE, INSULT, NONE
    }

    final Type type;
    final String arg;
    /** Minutos a partir de agora (REMIND relativo), ou -1. */
    int minutes = -1;
    /** Hora do dia em minutos (REMIND e DAILY_ON), ou -1. */
    int clock = -1;
    boolean tomorrow;

    private Brain(Type type, String arg) {
        this.type = type;
        this.arg = arg;
    }

    private static final String UNIT = "(minutos?|min|horas?|h)", TIME = "(amanha )?as? (\\d{1,2})(?::(\\d{2})|h(\\d{2})?| horas?)?";
    private static final String LINK = "(?:de |do |da |para |pra |que )?";
    private static final Pattern IN_FIRST = p("me lembr\\w* (?:em|daqui a) (\\d{1,4}) ?" + UNIT + " " + LINK + "(.+)"),
            IN_LAST = p("me lembr\\w* " + LINK + "(.+?) (?:em|daqui a) (\\d{1,4}) ?" + UNIT),
            AT_FIRST = p("me lembr\\w* " + TIME + " " + LINK + "(.+)"),
            AT_LAST = p("me lembr\\w* " + LINK + "(.+?) " + TIME),
            DAILY = p("(?:lembrete diario|me lembr\\w* todos? (?:os )?dias?)(?: " + TIME + ")?"),
            NAME = p("(?:o )?meu nome e (.{1,40})|(?:pode )?me cham[ae]r? de (.{1,40})"),
            LIKE = p("eu (?:gosto|adoro|amo) (?:muito )?(?:de |da |do |das |dos )?(.{1,80})"),
            NOTE = p("(?:anot[ae]r?|guard[ae]r?|lembr[ea] que)(?: que| isso| ai)?:? (.+)"),
            WIKI = p("(?:o que (?:e|sao)|quem (?:e|foi|era)|(?:me )?fal[ae]r? (?:sobre|de)) (?:um |uma |o |a |os |as )?(.{2,80})"),
            SEARCH = p("(?:pesquis[ae]r?|procur[ae]r?|busc[ae]r?|googl[ae]r?)(?: na internet| no google)?(?: por| sobre)? (.{1,120})"),
            SUM = p("(?:quanto (?:e|da|sao|fica)|calcul[ae]r?) (.+)");

    private static Pattern p(String s) { return Pattern.compile(s); }

    /** Minúsculas sem acento, com o mesmo tamanho do texto, para recortar o original nas mesmas posições. */
    static String fold(String text) {
        StringBuilder b = new StringBuilder(text.length());
        for (char c : text.toCharArray()) b.append(Character.toLowerCase(Normalizer.normalize("" + c, Normalizer.Form.NFD).charAt(0)));
        return b.toString();
    }

    static Brain read(String said) {
        String t = Normalizer.normalize(said, Normalizer.Form.NFC).trim().replaceAll("\\s+", " ");
        t = t.replaceAll("[?!.]+$", "").replaceFirst("^(?i:bonzi|peedy|merlin)[, ]+", "").trim();
        String s = fold(t);
        Matcher m;

        if ((m = DAILY.matcher(s)).matches()) {
            int at = m.group(2) == null ? 9 * 60 : clock(m, 1);
            if (at < 0) return new Brain(Type.REMIND_HELP, "");
            Brain b = new Brain(Type.DAILY_ON, "");
            b.clock = at;
            return b;
        }
        if (s.matches("(?:deslig|cancel|desativ|apag|tir)\\w* (?:o )?lembrete diario")) return new Brain(Type.DAILY_OFF, "");
        if (s.startsWith("me lembr")) {
            if ((m = IN_FIRST.matcher(s)).matches()) return in(m.group(1), m.group(2), cut(t, m, 3));
            if ((m = IN_LAST.matcher(s)).matches()) return in(m.group(2), m.group(3), cut(t, m, 1));
            if ((m = AT_FIRST.matcher(s)).matches()) return at(m, 1, cut(t, m, 5));
            if ((m = AT_LAST.matcher(s)).matches()) return at(m, 2, cut(t, m, 1));
            return new Brain(Type.REMIND_HELP, "");
        }
        if (s.matches("(?:apag|cancel|limp)\\w* (?:todos )?(?:os )?(?:meus )?lembretes")) return new Brain(Type.CLEAR_REMINDERS, "");
        if (s.matches("(?:quais )?(?:sao )?(?:ver )?(?:os )?(?:meus )?lembretes")) return new Brain(Type.REMINDERS, "");

        if (s.matches("(?:apag|limp)\\w* (?:todas )?(?:as )?(?:minhas )?anotacoes")) return new Brain(Type.CLEAR_NOTES, "");
        if (s.matches("(?:quais )?(?:sao )?(?:ver |ler |leia )?(?:as )?(?:minhas )?anotacoes|o que eu anotei")) return new Brain(Type.NOTES, "");
        if (s.matches("esquec\\w* (?:de )?tudo(?: sobre mim)?")) return new Brain(Type.FORGET, "");
        if (s.matches("(?:qual |como )?e? ?(?:o )?meu nome|quem sou eu|(?:voce )?sabe (?:qual e )?(?:o )?meu nome|como eu me chamo")) return new Brain(Type.GET_NAME, "");
        if (s.matches("(?:voce sabe )?(?:do|de) que (?:e que )?eu gosto|o que eu gosto")) return new Brain(Type.LIKES, "");
        if ((m = NAME.matcher(s)).matches()) return new Brain(Type.SET_NAME, cut(t, m, m.group(1) != null ? 1 : 2));
        if ((m = LIKE.matcher(s)).matches()) {
            if (m.group(1).matches("(?:voce|ti|vc)(?: .*)?")) return new Brain(Type.PRAISE, "");
            return new Brain(Type.LIKE, cut(t, m, 1));
        }
        if ((m = NOTE.matcher(s)).matches()) return new Brain(Type.NOTE, cut(t, m, 1));

        if ((m = SUM.matcher(s)).matches() && math(m.group(1)) != null) return new Brain(Type.MATH, m.group(1));
        if (s.matches(".*\\d.*[-+*/x%^].*\\d.*") && math(s) != null) return new Brain(Type.MATH, s);
        if (s.matches("(?:que|qual) (?:dia|a data)(?: e| de)? ?(?:hoje|da semana.*)|que dia (?:e|da semana e) hoje|qual (?:e )?a data(?: de hoje)?|data(?: de hoje)?")) return new Brain(Type.DATE, "");

        if (Chat.intent(said) != Chat.Intent.UNKNOWN && Chat.intent(said) != Chat.Intent.ABOUT) return new Brain(Type.NONE, "");
        if ((m = SEARCH.matcher(s)).matches()) return new Brain(Type.SEARCH, cut(t, m, 1));
        if ((m = WIKI.matcher(s)).matches() && !m.group(1).matches("voce|vc|tu|bonzi|bonzibuddy|isso|isto")) return new Brain(Type.WIKI, cut(t, m, 1));
        String w = " " + s.replaceAll("[^a-z0-9]+", " ") + " ";
        if (has(w, "burro", "chato", "feio", "idiota", "odeio", "inutil", "horrivel", "estupido", "merda", "lixo")) return new Brain(Type.INSULT, "");
        if (has(w, "te amo", "lindo", "legal", "fofo", "obrigado", "obrigada", "valeu", "inteligente", "incrivel", "parabens", "esperto", "engracado")
                && !w.contains(" nao ")) return new Brain(Type.PRAISE, "");
        return new Brain(Type.NONE, "");
    }

    /** Instante do lembrete, sempre no futuro. */
    long when(long now) {
        if (minutes >= 0) return now + minutes * 60000L;
        return next(now, clock, tomorrow);
    }

    static long next(long now, int clock, boolean tomorrow) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, clock / 60);
        c.set(Calendar.MINUTE, clock % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (tomorrow || c.getTimeInMillis() <= now) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    private static Brain in(String n, String unit, String what) {
        int amount = Integer.parseInt(n);
        if (amount == 0) return new Brain(Type.REMIND_HELP, "");
        Brain b = new Brain(Type.REMIND, what);
        b.minutes = unit.startsWith("h") ? amount * 60 : amount;
        return b;
    }

    private static Brain at(Matcher m, int g, String what) {
        int clock = clock(m, g);
        if (clock < 0) return new Brain(Type.REMIND_HELP, "");
        Brain b = new Brain(Type.REMIND, what);
        b.clock = clock;
        b.tomorrow = m.group(g) != null;
        return b;
    }

    /** Os grupos de TIME a partir de g; -1 se a hora não existir. */
    private static int clock(Matcher m, int g) {
        int h = Integer.parseInt(m.group(g + 1));
        String min = m.group(g + 2) != null ? m.group(g + 2) : m.group(g + 3);
        int n = min == null ? 0 : Integer.parseInt(min);
        return h > 23 || n > 59 ? -1 : h * 60 + n;
    }

    private static String cut(String text, Matcher m, int group) { return text.substring(m.start(group), m.end(group)).trim(); }

    private static boolean has(String w, String... words) {
        for (String x : words) if (w.contains(" " + x + " ")) return true;
        return false;
    }

    // ---- Contas ---------------------------------------------------------------------------

    /** O resultado pronto para falar, ou null se não for uma conta. */
    static String math(String text) {
        String s = " " + fold(text) + " ";
        s = s.replace(" mais ", "+").replace(" menos ", "-").replace(" vezes ", "*")
                .replace(" dividido por ", "/").replace(" elevado a ", "^")
                .replace(" por cento de ", "%*").replaceAll("% de ", "%*")
                .replaceAll("(?<=[\\d)]) ?x ?(?=[\\d(])", "*").replace(" ", "").replace(',', '.');
        if (s.isEmpty() || s.length() > 100 || !s.matches("[-+*/^%().\\d]+") || !s.matches(".*\\d.*")) return null;
        Sum sum = new Sum(s);
        double v = sum.add();
        if (sum.at != s.length() || Double.isNaN(v) || Double.isInfinite(v)) return null;
        String r = String.format(Locale.ROOT, Math.abs(v) >= 1e15 ? "%.6e" : "%.6f", v);
        if (r.contains(".") && !r.contains("e")) r = r.replaceAll("0+$", "").replaceAll("\\.$", "");
        return (r.equals("-0") ? "0" : r).replace('.', ',');
    }

    private static final class Sum {
        final String s;
        int at;

        Sum(String s) { this.s = s; }

        private boolean eat(char c) {
            if (at >= s.length() || s.charAt(at) != c) return false;
            at++;
            return true;
        }

        double add() {
            double v = times();
            while (true) {
                if (eat('+')) v += times();
                else if (eat('-')) v -= times();
                else return v;
            }
        }

        double times() {
            double v = sign();
            while (true) {
                if (eat('*')) v *= sign();
                else if (eat('/')) {
                    double d = sign();
                    v = d == 0 ? Double.NaN : v / d;
                } else return v;
            }
        }

        double sign() {
            if (eat('-')) return -sign();
            double v = atom();
            while (eat('%')) v /= 100;
            return eat('^') ? Math.pow(v, sign()) : v;
        }

        double atom() {
            if (eat('(')) {
                double v = add();
                return eat(')') ? v : Double.NaN;
            }
            int from = at;
            while (at < s.length() && (Character.isDigit(s.charAt(at)) || s.charAt(at) == '.')) at++;
            try {
                return Double.parseDouble(s.substring(from, at));
            } catch (NumberFormatException e) {
                return Double.NaN;
            }
        }
    }
}
