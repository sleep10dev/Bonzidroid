package com.bonzibuddy.app;

import android.content.Context;

/** O jeito de cada personagem: voz, falas próprias e como as falas comuns mudam na boca dele. */
final class Persona {
    /** Variante do eSpeak (em espeak.zip). */
    static final String[] VOICE = {"pt-br+bonzi", "pt-br+peedy", "pt-br+merlin"};
    /** Tom e velocidade, em relação ao Bonzi. */
    static final float[] TONE = {1f, 1.4f, .7f}, PACE = {1f, 1.1f, .88f};
    static final String[] PREVIEW = {"Que tal assim?", "Peedy na área!", "Abracadabra!"};

    private static final String[][] WORDS = {
            {}, // Bonzi: as falas já são dele
            {"Peedy", "bolachas", "bolacha", "papagaio", "papagaio verde"},
            {"Merlin", "poções", "poção", "mago", "mago de azul"},
    };

    private static final String[][] JOKES = {Phrases.JOKES, {
            "Por que o papagaio não usa celular? Porque ele já repete tudo de graça!",
            "O que o papagaio disse para o computador? Dá o pé, mouse!",
            "Por que o papagaio foi mal na prova? Porque só colou a resposta do vizinho!",
            "O que é um pontinho verde na tela? O Peedy procurando bolacha!",
            "Como se chama o papagaio que conta piada? Papa-graça!",
            "Por que o livro de matemática ficou triste? Porque tinha muitos problemas.",
            "O que o zero disse para o oito? Belo cinto!",
    }, {
            "Por que o mago não usa elevador? Porque ele prefere a escada mágica: sobe e some!",
            "O que o mago disse para a internet lenta? Abracadabra! E ela continuou lenta. Nem magia resolve.",
            "Qual é a matéria preferida do mago? Soletração!",
            "Por que a varinha foi ao médico? Porque estava sem condão!",
            "O que o dragão faz no churrasco? Acende o carvão!",
            "O que o zero disse para o oito? Belo cinto!",
            "Por que o celular não foi para a festa? Porque estava sem carga.",
    }};

    private static final String[][] SONGS = {Phrases.SONGS, {
            "Currupaco, papaco, eu sou o Peedy, e canto do meu cantinho!",
            "Verde é a minha cor, bolacha é o meu amor, la la la!",
            "Bato asa pra lá, bato asa pra cá, quem quer dançar comigo já!",
            "Dá o pé, louro, dá o pé, que o Peedy canta até de ré!",
    }, {
            "Abracadabra, la la la, com a varinha eu vou cantar!",
            "Um feitiço aqui, uma estrela ali, o Merlin canta só pra ti!",
            "Ferve o caldeirão, gira a poção, bate forte o coração!",
            "Sou velho, sou sábio, sou mago também, e canto mais alto do que ninguém!",
    }};

    private static final String[][] STORIES = {Phrases.STORIES, {
            "Era uma vez um papagaio verde que queria voar até a lua. Bateu asas a noite toda e pousou no monitor de alguém. A luz da tela era tão bonita que ele resolveu ficar. Esse papagaio sou eu! Fim.",
            "O Peedy perdeu a sua bolacha preferida. Procurou nas pastas, nos arquivos e até na lixeira. No fim, ela estava debaixo da asa dele. Fim.",
            "Dois papagaios conversavam. Um repetia tudo que o outro dizia, e o outro repetia tudo que o primeiro dizia. Eles estão conversando até hoje. Fim.",
    }, {
            "Há muitos séculos, um mago procurava o livro que sabia todas as respostas. Atravessou montanhas e enfrentou dragões. Quando o achou, só havia uma frase: tente desligar e ligar de novo. Fim.",
            "Um jovem rei pediu a Merlin um feitiço para ter amigos. O mago sorriu e lhe deu um pão para dividir. No dia seguinte, a mesa estava cheia. Fim.",
            "Um dragão não conseguia dormir, pois tinha medo do escuro. Merlin acendeu uma estrela na ponta da varinha e a deixou na caverna. Ela brilha lá até hoje. Fim.",
    }};

    private static final String[][] FORTUNES = {Phrases.FORTUNES, Phrases.FORTUNES, {
            "As estrelas dizem que uma surpresa boa está a caminho.",
            "Vejo na minha bola de cristal... um problema que some como mágica.",
            "Alguém valoriza sua gentileza mais do que você pensa.",
            "O cajado aponta: hoje é dia de aprender algo novo.",
            "Uma ideia antiga vai voltar com poderes novos.",
    }};

    private static final String[][] GREETINGS = {Phrases.GREETINGS, {
            "Currupaco! Eu sou o Peedy! O que vamos fazer hoje?",
            "Oi, oi, oi! Viu como eu repito bem?",
            "E aí! Quer uma piada, uma curiosidade ou uma música?",
            "Que bom te ver de novo! Trouxe bolacha?",
    }, {
            "Saudações! Eu sou o Merlin. Que magia deseja hoje?",
            "Ora, ora, o meu aprendiz favorito voltou!",
            "Salve! Uma piada, uma história ou a sua sorte?",
            "Eu já sabia que você viria. A bola de cristal me contou.",
    }};

    private Persona() {}

    static String[] jokes(Context c) { return JOKES[Skin.character(c)]; }
    static String[] songs(Context c) { return SONGS[Skin.character(c)]; }
    static String[] stories(Context c) { return STORIES[Skin.character(c)]; }
    static String[] fortunes(Context c) { return FORTUNES[Skin.character(c)]; }
    static String[] greetings(Context c) { return GREETINGS[Skin.character(c)]; }

    /** Uma fala do app dita pelo personagem escolhido. Não usar em texto do usuário. */
    static String voiced(Context c, String text) { return voiced(Skin.character(c), text); }

    static String voiced(int who, String text) {
        String[] w = WORDS[who];
        if (w.length == 0) return text;
        return text.replaceAll("\\bBonzi(?:Buddy)?\\b(?! original| Buddy original)", w[0])
                .replaceAll("\\bbananas\\b", w[1]).replaceAll("\\bbanana\\b", w[2])
                .replaceAll("\\bgorila roxo\\b", w[4]).replaceAll("\\b(?:macaco|gorila)\\b", w[3]);
    }
}
