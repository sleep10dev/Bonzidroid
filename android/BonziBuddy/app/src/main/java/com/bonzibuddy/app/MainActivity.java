package com.bonzibuddy.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener, View.OnClickListener, TextView.OnEditorActionListener, Runnable, android.content.DialogInterface.OnClickListener {

    private TextView speechBubble;
    private EditText inputText;
    private ImageView bonziImage;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean bounceUp = false;

    private final String[] jokes = {
        "Why don't scientists trust atoms? Because they make up everything!",
        "Why did the computer go to the doctor? Because it had a virus!",
        "I told my computer I needed a break, and it said: No problem — I'll go to sleep.",
        "Why was the math book sad? Because it had too many problems.",
        "What do you call a monkey that loves bananas and coding? A Bonzi developer!",
        "Why did the smartphone go to school? It wanted to be a little smarter!",
        "I would tell you a UDP joke, but you might not get it.",
        "Why do programmers prefer dark mode? Because light attracts bugs!",
        "Why did the gorilla bring a ladder? He heard the jokes were on another level!",
        "Por que o computador foi ao médico? Porque ele estava com um vírus!",
        "O que o zero disse para o oito? Belo cinto!",
        "Por que o livro de matemática ficou triste? Porque tinha muitos problemas."
    };

    private final String[] facts = {
        "Fun fact: Bananas are berries, but strawberries are not!",
        "Fun fact: Honey never spoils. Archaeologists found edible honey in ancient tombs.",
        "Fun fact: A group of gorillas is called a troop. I'm your troop leader!",
        "Fun fact: The first computer mouse was made of wood.",
        "Fun fact: Octopuses have three hearts.",
        "Fun fact: The Eiffel Tower can grow taller in summer due to heat expansion.",
        "Fun fact: Your brain uses about 20% of your body's energy.",
        "Fun fact: A day on Venus is longer than a year on Venus.",
        "Fun fact: Gorillas can learn sign language. I'm learning Android instead!",
        "Fun fact: The original BonziBuddy was a purple gorilla desktop assistant from the early 2000s.",
        "Curiosidade: Gorilas são herbívoros e muito inteligentes.",
        "Curiosidade: O Android foi lançado em 2008 e hoje roda em bilhões de aparelhos."
    };

    private final String[] songs = {
        "Banana phone ring ring ring, banana phone ring ring ring!",
        "I'm a little purple buddy, short and strong, here to help you all day long!",
        "Ooh ee ooh ah ah, ting tang walla walla bing bang!",
        "If you're happy and you know it, clap your hands! Clap clap!",
        "Bonzi is my name, being helpful is my game! La la la!",
        "La la la, eu sou o Bonzi, seu amigo virtual! La la la!"
    };

    private final String[] stories = {
        "Once upon a time, a friendly purple gorilla lived inside a computer. He loved telling jokes and helping people browse the internet. One day he learned Android and moved into phones everywhere. The end!",
        "One sunny day, Bonzi found a giant banana. It was so big he shared it with everyone in the jungle. Moral: sharing is caring!",
        "Bonzi once tried to learn to juggle. He dropped everything, laughed, and tried again. After a hundred tries, he could juggle three bananas! Never give up.",
        "There was a little monkey who wanted to see the world. With a map and a smile, he visited every screen in the house. Adventure is everywhere!",
        "Era uma vez um gorila roxo chamado Bonzi. Ele morava no computador, mas sonhava em conhecer o mundo. Um dia, virou um app Android e passou a viajar no bolso das pessoas. Fim!"
    };

    private final String[] fortunes = {
        "Today is a great day to learn something new!",
        "A pleasant surprise is waiting for you soon.",
        "Your kindness will come back to you in a big way.",
        "Good things happen when you smile. So smile!",
        "You will solve a problem that has been bugging you.",
        "An old friend will bring good news.",
        "Be like Bonzi: helpful, cheerful, and a little bit silly.",
        "Hoje é um ótimo dia para começar algo novo!",
        "Sua criatividade vai te ajudar muito hoje."
    };

    private final String[] tips = {
        "Tip: tap me and I'll react!",
        "Tip: type anything and press Say — I can read it aloud.",
        "Tip: ask for a joke, fact, song, story or fortune.",
        "Dica: digite 'piada', 'fato', 'cante' ou 'história' que eu respondo!",
        "Tip: I work offline. No servers, no tracking."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        speechBubble = (TextView) findViewById(R.id.speechBubble);
        inputText = (EditText) findViewById(R.id.inputText);
        bonziImage = (ImageView) findViewById(R.id.bonziImage);
        Button btnSay = (Button) findViewById(R.id.btnSay);
        Button btnJoke = (Button) findViewById(R.id.btnJoke);
        Button btnFact = (Button) findViewById(R.id.btnFact);
        Button btnSing = (Button) findViewById(R.id.btnSing);
        Button btnStory = (Button) findViewById(R.id.btnStory);
        Button btnFortune = (Button) findViewById(R.id.btnFortune);
        Button btnAbout = (Button) findViewById(R.id.btnAbout);

        tts = new TextToSpeech(this, this);

        btnSay.setOnClickListener(this);
        btnJoke.setOnClickListener(this);
        btnFact.setOnClickListener(this);
        btnSing.setOnClickListener(this);
        btnStory.setOnClickListener(this);
        btnFortune.setOnClickListener(this);
        btnAbout.setOnClickListener(this);
        bonziImage.setOnClickListener(this);
        inputText.setOnEditorActionListener(this);

        handler.postDelayed(this, 1200);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnSay) {
            handleUserInput();
        } else if (id == R.id.btnJoke) {
            say(pick(jokes));
        } else if (id == R.id.btnFact) {
            say(pick(facts));
        } else if (id == R.id.btnSing) {
            say(pick(songs));
        } else if (id == R.id.btnStory) {
            say(pick(stories));
        } else if (id == R.id.btnFortune) {
            say("Your fortune: " + pick(fortunes));
        } else if (id == R.id.btnAbout) {
            showAbout();
        } else if (id == R.id.bonziImage) {
            say(pick(new String[]{
                    "Hehe! That tickles!",
                    "Hi there! Click a button below and I'll do something fun!",
                    "I'm Bonzi, your buddy! Need a joke or a fun fact?",
                    "Ooh ooh ah ah! That's monkey for hello!",
                    "Você clicou em mim! Quer uma piada?"
            }));
        }
    }

    @Override
    public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        if (actionId == EditorInfo.IME_ACTION_SEND ||
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
            handleUserInput();
            return true;
        }
        return false;
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(new Locale("pt", "BR"));
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US);
            }
            tts.setSpeechRate(0.95f);
            tts.setPitch(1.1f);
            ttsReady = true;
            say(greetingByTime());
        }
    }

    private String greetingByTime() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning! I'm BonziBuddy. What can I do for you today?";
        if (hour < 18) return "Good afternoon! I'm BonziBuddy. Want a joke, a fact, or a song?";
        return "Good evening! I'm BonziBuddy. Let's have some fun!";
    }

    private void handleUserInput() {
        String text = inputText.getText().toString().trim();
        if (text.isEmpty()) {
            say("Type something and I'll say it out loud! " + pick(tips));
            return;
        }
        inputText.setText("");
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("joke") || lower.contains("piada")) {
            say(pick(jokes));
        } else if (lower.contains("fact") || lower.contains("fato") || lower.contains("curios")) {
            say(pick(facts));
        } else if (lower.contains("sing") || lower.contains("cant") || lower.contains("musica") || lower.contains("música")) {
            say(pick(songs));
        } else if (lower.contains("story") || lower.contains("histor")) {
            say(pick(stories));
        } else if (lower.contains("fortune") || lower.contains("sorte")) {
            say("Your fortune: " + pick(fortunes));
        } else if (lower.contains("tip") || lower.contains("dica")) {
            say(pick(tips));
        } else if (lower.contains("time") || lower.contains("hora")) {
            Calendar c = Calendar.getInstance();
            say(String.format(Locale.getDefault(), "Right now it's %02d:%02d.", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)));
        } else if (lower.contains("share") || lower.contains("compart")) {
            shareText(speechBubble.getText().toString());
        } else if (lower.contains("hello") || lower.contains("hi") || lower.contains("oi") || lower.contains("ola") || lower.contains("olá") || lower.contains("bom dia") || lower.contains("boa tarde") || lower.contains("boa noite")) {
            say("Hello there! I'm BonziBuddy, your purple friend. How can I help you?");
        } else if (lower.contains("how are you") || lower.contains("como vai") || lower.contains("tudo bem")) {
            say("I'm feeling purple and fantastic! Thanks for asking. And you?");
        } else if (lower.contains("your name") || lower.contains("seu nome") || lower.contains("quem")) {
            say("I'm BonziBuddy! I used to live on Windows desktops, and now I'm here on your Android!");
        } else if (lower.contains("bye") || lower.contains("tchau") || lower.contains("adeus")) {
            say("Goodbye! Come back soon, I'll miss you!");
        } else if (lower.contains("thank") || lower.contains("obrig")) {
            say("You're welcome! I'm always happy to help.");
        } else {
            say(text);
        }
    }

    private void shareText(String text) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, "Share Bonzi says..."));
            say("Sure! Pick an app to share my message.");
        } catch (Exception e) {
            say("I couldn't open the share menu on this device.");
        }
    }

    private void say(String text) {
        speechBubble.setText(text);
        animateTalk();
        if (ttsReady && tts != null) {
            tts.stop();
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bonzi-" + System.currentTimeMillis());
        }
    }

    private String pick(String[] arr) {
        return arr[random.nextInt(arr.length)];
    }

    private void animateTalk() {
        bonziImage.animate().cancel();
        bonziImage.setScaleX(1.06f);
        bonziImage.setScaleY(1.06f);
        bonziImage.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
    }

    @Override
    public void run() {
        if (tts == null) return;
        if (!tts.isSpeaking()) {
            bounceUp = !bounceUp;
            float y = bounceUp ? -10f : 0f;
            bonziImage.animate().translationY(y).setDuration(900).start();
        }
        handler.postDelayed(this, 1200);
    }

    private void showAbout() {
        String msg = getString(R.string.about_msg);
        speechBubble.setText("I'm BonziBuddy! I was rebuilt for Android from the original Windows version. Tap the buttons to have fun!");
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.about_title))
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .setNeutralButton("Share", this)
                .show();
    }

    @Override
    public void onClick(android.content.DialogInterface dialog, int which) {
        shareText(getString(R.string.about_msg));
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        super.onDestroy();
    }
}

