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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity implements View.OnClickListener, TextToSpeech.OnInitListener, TextView.OnEditorActionListener, Runnable {

    private static final String STATE_BUBBLE = "state_bubble";
    private static final String STATE_GREETED = "state_greeted";

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean hasGreeted = false;
    private TextView speechBubble;
    private EditText inputText;
    private ImageView bonziImage;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private final String[] jokes = {
        "Why did the computer go to the doctor? Because it had a virus!",
        "What do you call a gorilla that plays piano? A Key Kong!",
        "Why don't scientists trust atoms? Because they make up everything!",
        "I told my computer I needed a break, and it said: No problem, I'll go to sleep.",
        "Why was the math book sad? Because it had too many problems.",
        "What did one ocean say to the other? Nothing, they just waved!",
        "Why do programmers prefer dark mode? Because light attracts bugs!",
        "Why did the gorilla bring a ladder? He heard the jokes were on another level!",
        "What do you call a fake noodle? An impasta!",
        "Why did the smartphone go to school? It wanted to be a little smarter!",
        "I would tell you a UDP joke, but you might not get it.",
        "What do you call a monkey in a minefield? A baboom!"
    };

    private final String[] facts = {
        "BonziBuddy was originally a desktop assistant from the year 1999.",
        "Gorillas can learn sign language and communicate with humans!",
        "The first computer bug was an actual moth found in a computer in 1947.",
        "Bananas are berries, but strawberries are not!",
        "A group of gorillas is called a troop.",
        "Honey never spoils. Archaeologists found 3000-year-old honey still edible!",
        "The original BonziBuddy used Microsoft Agent technology for speech and animation.",
        "Purple is historically associated with royalty and creativity.",
        "An octopus has three hearts and blue blood.",
        "Gorillas share about 98% of their DNA with humans.",
        "The first Android phone was the HTC Dream (T-Mobile G1), released in 2008."
    };

    private final String[] songs = {
        "Banana phone ring ring ring, banana phone ring ring ring!",
        "I'm a little purple buddy, short and strong, here to help you all day long!",
        "Ooh ee ooh ah ah, ting tang walla walla bing bang!",
        "If you're happy and you know it, clap your hands! Clap clap!",
        "Bonzi is my name, being helpful is my game! La la la!",
        "La la la, eu sou o Bonzi, seu amigo virtual! Sempre aqui para ajudar, cantar e conversar!"
    };

    private final String[] stories = {
        "Once upon a time, a little purple gorilla lived inside a computer. He loved telling jokes and making people smile. One day, he learned how to travel to phones and tablets. And that is how I got here! The end.",
        "There was a curious user who tapped every button. Bonzi told jokes, sang songs, and shared fun facts. The user laughed so hard that even the phone's battery felt happier. The end.",
        "In a digital jungle, Bonzi found a lost file named happiness.txt. He opened it and found a message: 'Share a smile today.' So Bonzi did exactly that. The end.",
        "One rainy afternoon, Bonzi learned a new word: 'friendship'. He practiced by helping everyone who asked. From that day on, no question felt too small. The end."
    };

    private final String[] fortunes = {
        "Today is a great day to learn something new.",
        "A pleasant surprise is waiting for you soon.",
        "You will solve a problem faster than you expect.",
        "Someone appreciates your kindness more than you know.",
        "A good joke will make your day brighter.",
        "Your curiosity will lead you to a cool discovery.",
        "Be like Bonzi: friendly, helpful, and a little bit silly.",
        "An old idea will become useful again."
    };

    private final String[] greetings = {
        "Hi! I'm BonziBuddy! What can I do for you today?",
        "Hello friend! Bonzi is here and ready to help!",
        "Hey there! Need a joke, a fact, or a song?",
        "Welcome back! I missed you!",
        "E ai! Eu sou o BonziBuddy! Bora conversar?"
    };

    private final String[] tips = {
        "Tip: tap my face for a surprise line!",
        "Tip: type 'joke', 'fact', 'sing', 'story', 'fortune', or 'time'.",
        "Tip: I work offline. No servers, no tracking.",
        "Tip: type anything and I'll say it out loud.",
        "Tip: say 'share' and I'll open the share sheet."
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

        if (savedInstanceState != null) {
            String savedBubble = savedInstanceState.getString(STATE_BUBBLE);
            hasGreeted = savedInstanceState.getBoolean(STATE_GREETED, false);
            if (savedBubble != null && !savedBubble.trim().isEmpty()) {
                speechBubble.setText(savedBubble);
            }
        }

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
                    "Boing! That was fun. Do it again!",
                    "You found the secret tickle spot!"
            }));
        }
    }

    @Override
    public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        if (actionId == EditorInfo.IME_ACTION_SEND
                || actionId == EditorInfo.IME_ACTION_DONE
                || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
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
            if (!hasGreeted) {
                say(greetingByTime());
                hasGreeted = true;
            }
        }
    }

    private String greetingByTime() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Bom dia! Eu sou o BonziBuddy. Quer uma piada, um fato ou uma musica?";
        if (hour < 18) return "Boa tarde! Eu sou o BonziBuddy. Como posso te animar agora?";
        return "Boa noite! Eu sou o BonziBuddy. Vamos conversar um pouco?";
    }

    private void handleUserInput() {
        String text = inputText.getText().toString().trim();
        if (text.isEmpty()) {
            say("Type something first, then tap Say!");
            return;
        }
        inputText.setText("");
        String lower = text.toLowerCase(Locale.getDefault());

        if (lower.contains("joke") || lower.contains("piada")) {
            say(pick(jokes));
        } else if (lower.contains("fact") || lower.contains("fato") || lower.contains("curios")) {
            say(pick(facts));
        } else if (lower.contains("sing") || lower.contains("song") || lower.contains("cant") || lower.contains("musica")) {
            say(pick(songs));
        } else if (lower.contains("story") || lower.contains("historia") || lower.contains("histor")) {
            say(pick(stories));
        } else if (lower.contains("fortune") || lower.contains("sorte")) {
            say("Your fortune: " + pick(fortunes));
        } else if (lower.contains("time") || lower.contains("hora")) {
            String now = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            say("Agora sao " + now + ". Hora de fazer algo legal!");
        } else if (lower.contains("hello") || lower.contains("hi") || lower.contains("oi") || lower.contains("ola")) {
            say(pick(greetings));
        } else if (lower.equals("share") || lower.contains("compart")) {
            shareApp();
        } else if (lower.contains("dance") || lower.contains("danc")) {
            doDance();
        } else if (lower.contains("bye") || lower.contains("tchau") || lower.contains("exit") || lower.contains("quit")) {
            sayGoodbye();
        } else if (lower.contains("about") || lower.contains("sobre")) {
            showAbout();
        } else if (lower.contains("help") || lower.contains("ajuda")) {
            say(pick(tips));
        } else {
            say("You said: " + text + ". That's interesting! Want a joke, fact, song, or story?");
        }
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_msg)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void shareApp() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "BonziBuddy Android");
            send.putExtra(Intent.EXTRA_TEXT, "I'm hanging out with BonziBuddy on Android! He tells jokes, sings songs, and shares fun facts.");
            startActivity(Intent.createChooser(send, "Share BonziBuddy"));
            say("Sure! Pick an app to share my message.");
        } catch (Exception e) {
            say("I couldn't open the share menu on this device.");
        }
    }

    private void say(String text) {
        if (text == null || text.trim().isEmpty()) return;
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
        bonziImage.animate().rotationBy(12).setDuration(900).start();
    }

    private void doDance() {
        bonziImage.animate().cancel();
        new Thread(() -> {
            for (int i = 0; i < 5; i++) {
                handler.post(() -> bonziImage.animate().rotationBy(12).setDuration(200).start());
                handler.postDelayed(() -> bonziImage.animate().rotationBy(-12).setDuration(200).start(), 100);
            }
        }).start();
        say(pick(songs));
    }

    private void sayGoodbye() {
        say("Tchau! Eu sou o BonziBuddy. Volte sempre!");
        handler.postDelayed(this::finish, 1500);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_BUBBLE, speechBubble.getText().toString());
        outState.putBoolean(STATE_GREETED, hasGreeted);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tts != null) {
            tts.stop();
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}