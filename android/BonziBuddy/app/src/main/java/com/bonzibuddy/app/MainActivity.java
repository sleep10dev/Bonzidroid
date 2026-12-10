package com.bonzibuddy.app;

import static com.bonzibuddy.app.Ui.MATCH;
import static com.bonzibuddy.app.Ui.WRAP;
import static com.bonzibuddy.app.Ui.dp;
import static com.bonzibuddy.app.Ui.lp;
import static com.bonzibuddy.app.Ui.pick;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.bonzibuddy.app.browser.BrowserActivity;
import com.bonzibuddy.app.games.CheckersActivity;
import com.bonzibuddy.app.games.JigsawActivity;
import com.bonzibuddy.app.games.SolitaireActivity;

import com.bonzibuddy.app.mail.MailActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Área de trabalho com o Bonzi e a janela BonziWORLD. */
public class MainActivity extends Activity implements TextView.OnEditorActionListener {

    private static final String STATE_BUBBLE = "state_bubble";
    private static final String STATE_GREETED = "state_greeted";
    private static final Locale PT = new Locale("pt", "BR");
    private static final int PANEL_INTERACT = 0, PANEL_SURF = 1, PANEL_SHARE = 2, PANEL_GAMES = 3;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean hasGreeted = false, sleeping = false, hidden = false, windowOpen = true;
    private int panel = PANEL_INTERACT;
    private String bubbleText = "", draft = "";
    private String appliedLook = "";

    private static final int REQ_MIC = 1, REQ_NOTIFY = 2;
    private BonziEars ears;
    private boolean checkingUpdate;
    private Skin skin;
    private TextView speechBubble;
    private BonziSprite bonziImage;
    private EditText inputText;
    private LinearLayout window;
    private FrameLayout panelHost;
    private Button hideButton, sleepButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            bubbleText = savedInstanceState.getString(STATE_BUBBLE, "");
            hasGreeted = savedInstanceState.getBoolean(STATE_GREETED, false);
        } else {
            bubbleText = getString(R.string.greeting);
        }
        build();
        if (!hasGreeted) {
            speechBubble.setVisibility(View.INVISIBLE);
            bonziImage.play("Show");
        }
        Runnable first = savedInstanceState == null ? incoming(getIntent()) : null;
        if (first != null) hasGreeted = true;
        BonziVoice.init(this, () -> handler.postDelayed(first != null ? first : this::doInitialGreeting, first != null ? 1200 : 3000));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Runnable r = incoming(intent);
        if (r != null) handler.postDelayed(r, 800);
    }

    /** Texto mandado por outro app ou atalho do ícone; null se for uma abertura normal. */
    private Runnable incoming(Intent i) {
        String action = String.valueOf(i.getAction());
        CharSequence text = action.equals(Intent.ACTION_SEND) ? i.getCharSequenceExtra(Intent.EXTRA_TEXT)
                : action.equals(Intent.ACTION_PROCESS_TEXT) ? i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT) : null;
        if (text != null && text.toString().trim().length() > 0) {
            String all = text.toString().trim(), read = all.length() > 3000 ? all.substring(0, 3000) : all;
            return () -> repeat(read, "Read", "ReadReturn");
        }
        String shortcut = i.getStringExtra("comando");
        if (shortcut == null) return null;
        switch (shortcut) {
            case "JOKE": return this::tellJoke;
            case "SONG": return this::sing;
            case "FACT": return () -> say(pick(Phrases.FACTS), "Explain2", "Explain");
            default: return null;
        }
    }

    // ---- Montagem da tela -----------------------------------------------------------------

    private String look() {
        return Skin.character(this) + "/" + Skin.skin(this) + "/" + Skin.scene(this);
    }

    private void build() {
        appliedLook = look();
        skin = Skin.current(this);
        if (inputText != null) draft = inputText.getText().toString();
        Configuration cfg = getResources().getConfiguration();
        boolean land = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(land ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setBackground(Art.of(Art.scene(Skin.scene(this))));

        // Área de trabalho: balão em cima, personagem embaixo
        LinearLayout desk = Ui.column(this);
        desk.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        desk.setPadding(dp(16), dp(8), dp(16), 0);
        desk.setClipChildren(false);
        desk.setClipToPadding(false);
        FrameLayout balloonBox = new FrameLayout(this);
        speechBubble = Ui.text(this, bubbleText, 16, 0xFF000000, Typeface.NORMAL);
        speechBubble.setGravity(Gravity.CENTER);
        speechBubble.setMaxWidth(dp(340));
        speechBubble.setBackground(new BalloonDrawable(BalloonDrawable.DOWN));
        speechBubble.setMovementMethod(new ScrollingMovementMethod());
        balloonBox.addView(speechBubble, new FrameLayout.LayoutParams(WRAP, WRAP,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        desk.addView(balloonBox, lp(MATCH, 0, 1));
        bonziImage = BonziBar.character(this, Skin.character(this));
        bonziImage.setOnClickListener(v -> onBonziTapped());
        int h = land ? cfg.screenHeightDp * 45 / 100 : (cfg.screenHeightDp - 400) / 2;
        desk.addView(bonziImage, lp(MATCH, dp(Math.max(100, Math.min(220, h))), 0));
        root.addView(desk, land ? lp(0, MATCH, 1) : lp(MATCH, 0, 1));

        window = buildWindow(land, cfg.screenHeightDp);
        LinearLayout.LayoutParams wp = land ? lp(0, MATCH, 1.25f) : lp(MATCH, WRAP, 0);
        wp.setMargins(dp(4), dp(4), dp(4), dp(4));
        root.addView(window, wp);
        setContentView(root);
        window.setVisibility(windowOpen ? View.VISIBLE : View.GONE);
        showHidden();
        if (sleeping) bonziImage.setAsleep(true);
    }

    private LinearLayout buildWindow(boolean land, int screenH) {
        LinearLayout w = Ui.column(this);
        w.setBackground(Art.of(Art.bevel(skin.frame)));
        w.setPadding(dp(3), dp(3), dp(3), dp(3));
        w.addView(Ui.titleBar(this, "Bem-vindo ao BonziWORLD!", skin.titleFrom, skin.titleTo, this::closeWindow),
                lp(MATCH, dp(30), 0));

        TextView slogan = Ui.text(this, "Porque lá fora é uma selva!", 14, skin.slogan, Typeface.BOLD_ITALIC);
        slogan.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        slogan.setPadding(0, 0, dp(12), 0);
        slogan.setBackground(Art.of(skin.header));
        w.addView(slogan, lp(MATCH, dp(34), 0));

        LinearLayout body = Ui.row(this);
        body.setGravity(Gravity.TOP);
        ScrollView side = new ScrollView(this);
        side.setBackgroundColor(Art.shade(skin.frame, .8f));
        LinearLayout planks = Ui.column(this);
        plank(planks, "Início", () -> openBrowser(null));
        plank(planks, "Entretenimento", () -> openBrowser("entretenimento"));
        plank(planks, "Esportes", () -> openBrowser("notícias de esportes"));
        plank(planks, "Viagens", () -> openBrowser("viagens"));
        plank(planks, "Compras", () -> openBrowser("compras"));
        plank(planks, "Jogos", () -> showPanel(PANEL_GAMES));
        plank(planks, "Finanças", () -> openBrowser("notícias de finanças"));
        side.addView(planks);
        body.addView(side, lp(dp(116), MATCH, 0));

        LinearLayout right = Ui.column(this);
        LinearLayout tabs = Ui.row(this);
        tab(tabs, "Buscar e\nNavegar", PANEL_SURF);
        tab(tabs, "Interaja\nComigo", PANEL_INTERACT);
        tab(tabs, "Compartilhe-me", PANEL_SHARE);
        right.addView(tabs, lp(MATCH, dp(38), 0));
        panelHost = new FrameLayout(this);
        panelHost.setBackground(Art.of(Art.sunken(skin.panel)));
        panelHost.setPadding(dp(3), dp(3), dp(3), dp(3));
        right.addView(panelHost, lp(MATCH, 0, 1));
        body.addView(right, lp(0, MATCH, 1));
        int bodyH = Math.max(130, Math.min(246, screenH - 400));
        w.addView(body, land ? lp(MATCH, 0, 1) : lp(MATCH, dp(bodyH), 0));
        showPanel(panel);

        LinearLayout in = Ui.row(this);
        inputText = new EditText(this);
        inputText.setId(R.id.inputText);
        inputText.setHint(R.string.hint_input);
        inputText.setText(draft);
        inputText.setTextSize(15);
        inputText.setTextColor(0xFF000000);
        inputText.setHintTextColor(0xFF777777);
        inputText.setSingleLine();
        inputText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        inputText.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        inputText.setBackground(Art.of(Art.sunken(0xFFFFFFFF)));
        inputText.setPadding(dp(8), 0, dp(8), 0);
        inputText.setOnEditorActionListener(this);
        in.addView(inputText, lp(0, dp(42), 1));
        in.addView(Ui.button(this, getString(R.string.btn_say), 15, skin.plankText,
                Art.pressable(skin.plank), this::handleUserInput), lp(dp(84), dp(42), 0));
        Button mic = Ui.button(this, "🎤", 18, skin.plankText, Art.pressable(skin.plank), this::listen);
        mic.setContentDescription("Falar com o Bonzi");
        in.addView(mic, lp(dp(48), dp(42), 0));
        w.addView(in, lp(MATCH, WRAP, 0));

        LinearLayout bar = Ui.row(this);
        bar.setBackground(Art.of(skin.bar));
        barButton(bar, "Ajuda", () -> say(pick(Phrases.TIPS)));
        barButton(bar, "Opções", this::openOptions);
        sleepButton = barButton(bar, sleeping ? "Acordar" : "Dormir", this::toggleSleep);
        hideButton = barButton(bar, "Esconder", this::toggleHidden);
        barButton(bar, "Tchau", this::sayGoodbye);
        w.addView(bar, lp(MATCH, dp(44), 0));
        return w;
    }

    private void plank(LinearLayout box, String label, Runnable action) {
        LinearLayout.LayoutParams p = lp(MATCH, dp(34), 0);
        p.bottomMargin = dp(1);
        box.addView(Ui.button(this, label, 13, skin.plankText, Art.pressable(skin.plank), action), p);
    }

    private void tab(LinearLayout box, String label, int which) {
        Button b = Ui.button(this, label, 11, 0xFF000000, Art.pressable(Art.bevel(skin.frame)), () -> showPanel(which));
        b.setSingleLine(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(b, lp(0, MATCH, 1));
    }

    private Button barButton(LinearLayout box, String label, Runnable action) {
        Button b = Ui.button(this, label, 13, skin.barText, Art.pressable((c, w, h) -> {}), action);
        b.setShadowLayer(skin.barText == 0xFF000000 ? 0 : 4, 0, 1, 0xFF000000);
        if (skin.barText == 0xFF6B4A14) b.setShadowLayer(0, 0, 0, 0);
        box.addView(b, lp(0, MATCH, 1));
        return b;
    }

    private void showPanel(int which) {
        panel = which;
        panelHost.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = Ui.column(this);
        scroll.addView(box);
        panelHost.addView(scroll, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (which == PANEL_INTERACT) {
            grid(box, new String[]{"Cantar", "Contar piada", "Curiosidade", "Contar história",
                            "Sorte", "Dançar", "Conversar", "E-mail", "Memória", "Speedup", "Atualizar", "Sobre"},
                    new Runnable[]{this::sing, this::tellJoke,
                            () -> say(pick(Phrases.FACTS), "Explain2", "Explain"), this::tellStory,
                            this::tellFortune, this::doDance, this::talk, () -> openGame(MailActivity.class),
                            this::showMemory, () -> openGame(SpeedupActivity.class), this::checkUpdate, this::showAbout});
        } else if (which == PANEL_GAMES) {
            TextView t = Ui.text(this, "Vamos jogar! Qual vai ser?", 14, skin.label, Typeface.BOLD);
            t.setPadding(dp(8), dp(6), dp(8), dp(6));
            box.addView(t);
            panelButton(box, "Damas na Praia", () -> openGame(CheckersActivity.class));
            panelButton(box, "Paciência do Bonzi", () -> openGame(SolitaireActivity.class));
            panelButton(box, "Quebra-cabeça", () -> openGame(JigsawActivity.class));
        } else if (which == PANEL_SURF) {
            TextView t = Ui.text(this, "O que você quer procurar na selva da Internet?", 14, skin.label, Typeface.BOLD);
            t.setPadding(dp(8), dp(6), dp(8), dp(6));
            box.addView(t);
            EditText q = new EditText(this);
            q.setSingleLine();
            q.setTextSize(15);
            q.setTextColor(0xFF000000);
            q.setHint("Busca ou endereço");
            q.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            q.setOnEditorActionListener((v, a, e) -> {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                openBrowser(q.getText().toString());
                return true;
            });
            box.addView(q, lp(MATCH, dp(46), 0));
            panelButton(box, "Buscar e navegar", () -> openBrowser(q.getText().toString()));
        } else {
            TextView t = Ui.text(this, "Conte para os seus amigos que eu moro no seu celular!", 14, skin.label, Typeface.BOLD);
            t.setPadding(dp(8), dp(6), dp(8), dp(6));
            box.addView(t);
            panelButton(box, "Compartilhar", this::shareApp);
        }
    }

    private void panelButton(LinearLayout box, String label, Runnable action) {
        LinearLayout.LayoutParams p = lp(MATCH, dp(42), 0);
        p.setMargins(dp(8), dp(3), dp(8), dp(3));
        box.addView(Ui.button(this, label, 15, skin.plankText, Art.pressable(skin.plank), action), p);
    }

    private void grid(LinearLayout box, String[] labels, Runnable[] actions) {
        for (int i = 0; i < labels.length; i += 2) {
            LinearLayout r = Ui.row(this);
            for (int k = i; k < Math.min(i + 2, labels.length); k++) {
                Button b = Ui.button(this, labels[k], 12, skin.label, Art.pressable((c, w, h) -> {}), actions[k]);
                b.setTypeface(Typeface.DEFAULT_BOLD);
                b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                android.graphics.drawable.Drawable d = BonziSprite.portrait(this, Skin.character(this));
                d.setBounds(0, 0, dp(38) * d.getIntrinsicWidth() / d.getIntrinsicHeight(), dp(38));
                b.setCompoundDrawables(d, null, null, null);
                b.setCompoundDrawablePadding(dp(4));
                r.addView(b, lp(0, dp(48), 1));
            }
            box.addView(r);
        }
    }

    // ---- Janela, opções, dormir e esconder ------------------------------------------------

    private void closeWindow() {
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(inputText.getWindowToken(), 0);
        windowOpen = false;
        window.setVisibility(View.GONE);
        say("Toque na minha barriga quando quiser o menu de volta!");
    }

    private void onBonziTapped() {
        if (sleeping) {
            toggleSleep();
            return;
        }
        if (!windowOpen) {
            windowOpen = true;
            window.setVisibility(View.VISIBLE);
        }
        say(pick("Hehe! Isso faz cosquinha!",
                "Oi! Toque nos botões abaixo para eu fazer algo divertido!",
                "Sou o Bonzi, seu amigo! Quer uma piada ou curiosidade?",
                "Boing! Foi legal, toque de novo!",
                "Você achou o ponto secreto das cosquinhas!"), pick("Giggle", "Pleased", "Surprised", "Wink"));
    }

    private void openOptions() { startActivity(new Intent(this, OptionsActivity.class)); }

    private void checkUpdate() {
        if (checkingUpdate) return;
        checkingUpdate = true;
        say("Deixa eu ver se tem versão nova...");
        new Thread(() -> {
            Updates found = null;
            String mine = "0";
            boolean ok = false;
            try {
                mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                found = Updates.latest();
                ok = true;
            } catch (Exception e) {
                android.util.Log.w("Bonzi", "atualização", e);
            }
            Updates u = found;
            String current = mine;
            boolean answered = ok;
            runOnUiThread(() -> {
                checkingUpdate = false;
                if (isFinishing() || isDestroyed()) return;
                if (!answered) say("Não consegui olhar agora. Confira a Internet e tente de novo.");
                else if (u == null || Updates.compare(u.version, current) <= 0) say("Você já tem a versão mais nova!");
                else {
                    say("Tem versão nova!");
                    Ui.confirm(this, "Versão " + u.version, "Você tem a " + current + ". Abrir a página para baixar?", () -> {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(u.page)));
                        } catch (android.content.ActivityNotFoundException e) {
                            openBrowser(u.page);
                        }
                    });
                }
            });
        }).start();
    }

    private void openGame(Class<?> game) { startActivity(new Intent(this, game)); }

    private void openBrowser(String query) {
        startActivity(new Intent(this, BrowserActivity.class).putExtra(BrowserActivity.EXTRA_QUERY, query));
    }

    private void toggleSleep() {
        if (sleeping) {
            wake();
            say("Uaaah! Que soneca boa! Sentiu minha falta?");
        } else {
            BonziVoice.stop();
            sleeping = true;
            sleepButton.setText("Acordar");
            bonziImage.setAsleep(true);
            bubble(Persona.voiced(this, "Zzz... zzz... bananas... zzz..."));
        }
    }

    private void wake() {
        sleeping = false;
        sleepButton.setText("Dormir");
        bonziImage.setAsleep(false);
    }

    private void toggleHidden() {
        hidden = !hidden;
        handler.removeCallbacks(vanish);
        showHidden();
        if (hidden) {
            BonziVoice.stop();
            bonziImage.setVisibility(View.VISIBLE);
            bonziImage.play("Hide");
            handler.postDelayed(vanish, 2600);
        } else {
            say("Achou! Eu estava escondido atrás da sua tela!", "Show");
        }
    }

    private final Runnable vanish = () -> {
        if (hidden) bonziImage.setVisibility(View.INVISIBLE);
    };

    private void showHidden() {
        bonziImage.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        speechBubble.setVisibility(hidden || bubbleText.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        hideButton.setText(hidden ? "Mostrar" : "Esconder");
    }

    // ---- Conversa -------------------------------------------------------------------------

    @Override
    public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        // Um Enter de teclado físico chega duas vezes (apertar e soltar).
        if (event != null && event.getAction() != KeyEvent.ACTION_DOWN) return true;
        if (actionId == EditorInfo.IME_ACTION_SEND
                || actionId == EditorInfo.IME_ACTION_DONE
                || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
            handleUserInput();
            return true;
        }
        return false;
    }

    private String greetingByTime() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String name = Memory.of(this).name();
        if (!name.isEmpty()) {
            String hi = (hour < 12 ? "Bom dia, " : hour < 18 ? "Boa tarde, " : "Boa noite, ") + name + "! ";
            int love = Memory.of(this).affection();
            if (love < -1) return hi + "Ainda estou um pouco magoado, mas vim assim mesmo.";
            java.util.List<String> likes = Memory.of(this).list("gosto", 20);
            if (!likes.isEmpty() && love >= 0 && Math.random() < .4) return hi + "Lembrei que você gosta de " + pick(likes.toArray(new String[0])) + "!";
            return hi + (love > 2 ? "Que saudade, meu melhor amigo! O que vamos fazer?" : "Quer uma piada, um fato ou uma música?");
        }
        if (hour < 12) return "Bom dia! Eu sou o BonziBuddy. Quer uma piada, um fato ou uma música?";
        if (hour < 18) return "Boa tarde! Eu sou o BonziBuddy. Como posso te animar agora?";
        return "Boa noite! Eu sou o BonziBuddy. Vamos conversar um pouco?";
    }

    private void doInitialGreeting() {
        if (!hasGreeted && !isFinishing()) {
            hasGreeted = true;
            say(greetingByTime(), "Greet");
        }
    }

    private void handleUserInput() {
        String text = inputText.getText().toString().trim();
        if (text.isEmpty()) {
            say("Digite algo primeiro e depois toque em Falar!");
            return;
        }
        inputText.setText("");
        draft = "";
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(inputText.getWindowToken(), 0);
        answer(text);
    }

    private void answer(String text) {
        Memory.of(this).log("Você", text);
        if (think(Brain.read(text))) return;
        switch (Chat.intent(text)) {
            case JOKE: tellJoke(); break;
            case FACT: say(pick(Phrases.FACTS), "Explain2", "Explain"); break;
            case SONG: sing(); break;
            case STORY: tellStory(); break;
            case FORTUNE: tellFortune(); break;
            case TIME:
                say("Agora são " + new SimpleDateFormat("HH:mm", PT).format(new Date()) + ". Hora de fazer algo legal!");
                break;
            case GREETING: say(pick(Persona.greetings(this)), "Wave"); break;
            case SHARE: shareApp(); break;
            case DANCE: doDance(); break;
            case GOODBYE: sayGoodbye(); break;
            case ABOUT: showAbout(); break;
            case HELP: say(pick(Phrases.TIPS)); break;
            case CHECKERS: openGame(CheckersActivity.class); break;
            case SOLITAIRE: openGame(SolitaireActivity.class); break;
            case JIGSAW: openGame(JigsawActivity.class); break;
            case BROWSER: openBrowser(null); break;
            case SPEEDUP: openGame(SpeedupActivity.class); break;
            case UPDATE: checkUpdate(); break;
            case MAIL: openGame(MailActivity.class); break;
            case OPTIONS: openOptions(); break;
            default:
                repeat("Você disse: " + text + ". Interessante! Quer uma piada, curiosidade, música ou história?", pick("Confused", "Uncertain", "Suggest", "Acknowledge"), "Explain");
        }
    }

    /** Memória, lembretes, contas e perguntas; false se não for nada disso. */
    private boolean think(Brain b) {
        Memory m = Memory.of(this);
        switch (b.type) {
            case SET_NAME:
                m.set("nome", b.arg);
                m.feel(1);
                repeat("Prazer, " + b.arg + "! Nunca mais esqueço o seu nome.", "Greet");
                break;
            case GET_NAME:
                if (m.name().isEmpty()) say("Você ainda não me contou! Diga: meu nome é, e o seu nome.", "Confused");
                else repeat("Você é " + m.name() + "! Achou que eu ia esquecer?", "Pleased");
                break;
            case LIKE:
                if (!m.list("gosto", 100).contains(b.arg)) m.add("gosto", b.arg);
                repeat("Você gosta de " + b.arg + "! Anotei aqui na minha memória.", "Pleased");
                break;
            case LIKES: repeat(listing("Você gosta de: ", m.list("gosto", 20), "Ainda não sei do que você gosta. Me conta!"), "Think"); break;
            case NOTE:
                m.add("nota", b.arg);
                repeat("Anotado: " + b.arg, "Write", "WriteReturn");
                break;
            case NOTES: repeat(listing("Suas anotações: ", m.list("nota", 20), "Você não tem nenhuma anotação."), "Read", "ReadReturn"); break;
            case CLEAR_NOTES:
                Ui.confirm(this, "Anotações", "Apagar todas as anotações?", () -> {
                    m.clear("nota");
                    say("Pronto, apaguei as anotações!");
                });
                break;
            case FORGET: forget(); break;
            case REMIND:
                long at = b.when(System.currentTimeMillis());
                Reminders.add(this, at, b.arg);
                notifications("Combinado! Vou te lembrar " + when(at) + ": " + b.arg);
                break;
            case REMIND_HELP: say("Me diga quando! Por exemplo: me lembra de beber água em 10 minutos, ou me lembra de estudar às 15:30.", "Confused"); break;
            case REMINDERS: {
                java.util.List<String> all = new java.util.ArrayList<>();
                for (Memory.Reminder r : m.reminders()) all.add(when(r.at) + ", " + r.text);
                repeat(listing("Seus lembretes: ", all, "Você não tem nenhum lembrete."), "Read", "ReadReturn");
                break;
            }
            case CLEAR_REMINDERS:
                Reminders.clear(this);
                say("Pronto, apaguei os lembretes!");
                break;
            case DAILY_ON:
                m.set("diario", "" + b.clock);
                Reminders.daily(this);
                notifications("Todo dia, às " + String.format(PT, "%02d:%02d", b.clock / 60, b.clock % 60) + ", eu te chamo!");
                break;
            case DAILY_OFF:
                Reminders.dailyOff(this);
                say("Tá bom, não te chamo mais todo dia.", "Sad");
                break;
            case MATH: say("Dá " + Brain.math(b.arg) + "!", "Think"); break;
            case DATE: say("Hoje é " + new SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", PT).format(new Date()) + "."); break;
            case WIKI: lookUp(b.arg); break;
            case SEARCH: openBrowser(b.arg); break;
            case PRAISE:
                m.feel(1);
                say(pick("Assim eu fico roxo de vergonha!", "Você é demais! Também gosto de você!", "Obrigado! Ganhei o dia!"), pick("Pleased", "BlowKiss", "Hug"));
                break;
            case INSULT:
                m.feel(-1);
                say(pick("Poxa, assim você me magoa.", "Eu só queria ser seu amigo.", "Ei! Gorila também tem sentimentos!"), "Sad");
                break;
            default: return false;
        }
        return true;
    }

    private static String listing(String title, java.util.List<String> all, String none) {
        return all.isEmpty() ? none : title + String.join("; ", all) + ".";
    }

    private static String when(long at) {
        boolean today = android.text.format.DateUtils.isToday(at);
        return new SimpleDateFormat(today ? "'hoje às' HH:mm" : "'dia' d/M 'às' HH:mm", PT).format(new Date(at));
    }

    /** Fala e, se o aparelho ainda não deixa, pede para mostrar notificações. */
    private void notifications(String text) {
        repeat(text, "Acknowledge");
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        } else if (!((android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE)).areNotificationsEnabled()) {
            say("Guardei, mas as minhas notificações estão desligadas no Android. Ligue para eu te avisar!", "Sad");
        }
    }

    private void lookUp(String subject) {
        bubble("Deixa eu procurar...");
        bonziImage.play("Search", "Think");
        new Thread(() -> {
            String found = null;
            boolean ok = true;
            try {
                found = Wiki.about(subject);
            } catch (Exception e) {
                ok = false;
                android.util.Log.w("Bonzi", "wikipédia", e);
            }
            String text = !ok ? "Não consegui procurar agora. Confira a Internet e tente de novo."
                    : found == null ? "Não achei nada sobre isso na Wikipédia." : "Segundo a Wikipédia: " + found;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) repeat(text, "Explain", "Explain2");
            });
        }).start();
    }

    private void showMemory() {
        Memory m = Memory.of(this);
        StringBuilder s = new StringBuilder("Nome: " + (m.name().isEmpty() ? "ainda não sei" : m.name()));
        s.append("\nHumor: ").append(m.affection() > 2 ? "seu melhor amigo" : m.affection() < -1 ? "magoado" : "tranquilo");
        section(s, "Você gosta de", m.list("gosto", 50));
        section(s, "Anotações", m.list("nota", 50));
        java.util.List<String> all = new java.util.ArrayList<>();
        String daily = m.get("diario");
        if (!daily.isEmpty()) all.add(String.format(PT, "todo dia às %02d:%02d", Integer.parseInt(daily) / 60, Integer.parseInt(daily) % 60));
        for (Memory.Reminder r : m.reminders()) all.add(when(r.at) + ": " + r.text);
        section(s, "Lembretes", all);
        section(s, "Últimas conversas", m.list("conversa", 10));
        new AlertDialog.Builder(this).setTitle("Memória do Bonzi").setMessage(s)
                .setPositiveButton("OK", null).setNegativeButton("Esquecer tudo", (d, w) -> forget()).show();
    }

    private static void section(StringBuilder s, String title, java.util.List<String> all) {
        if (all.isEmpty()) return;
        s.append("\n\n").append(title).append(':');
        for (String x : all) s.append("\n• ").append(x);
    }

    private void forget() {
        Ui.confirm(this, "Esquecer tudo", "Apagar seu nome, gostos, anotações, lembretes e conversas?", () -> {
            Reminders.clear(this);
            Reminders.dailyOff(this);
            Memory.of(this).forget();
            say("Pronto! Minha memória está novinha. Oi, quem é você?", "Confused");
        });
    }

    // ---- Ouvir -----------------------------------------------------------------------------

    private void listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (ears == null) {
            ears = new BonziEars(this, text -> {
                bonziImage.play("StopListening");
                answer(text);
            }, problem -> say(problem, "DontRecognize"));
        }
        BonziVoice.stop();
        if (sleeping) wake();
        hidden = false;
        bubble("Pode falar, estou ouvindo...");
        bonziImage.play("StartListening");
        ears.listen();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQ_NOTIFY && results.length > 0 && results[0] != PackageManager.PERMISSION_GRANTED) {
            say("Guardei, mas sem as notificações eu não consigo te avisar.", "Sad");
        }
        if (code != REQ_MIC || results.length == 0) return;
        if (results[0] == PackageManager.PERMISSION_GRANTED) listen();
        else say("Sem o microfone eu não consigo te ouvir. Mas você pode digitar!");
    }

    private void talk() {
        say(pick(Persona.greetings(this)));
        inputText.requestFocus();
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                .showSoftInput(inputText, InputMethodManager.SHOW_IMPLICIT);
    }

    private void tellFortune() { say("Sua sorte: " + pick(Persona.fortunes(this)), "Think"); }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_msg)
                .setPositiveButton("OK", null)
                .show();
    }

    private void shareApp() {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "BonziBuddy Android");
            send.putExtra(Intent.EXTRA_TEXT, "Estou usando o BonziBuddy no Android! Ele conta piadas, canta músicas e compartilha curiosidades.");
            startActivity(Intent.createChooser(send, "Compartilhar BonziBuddy"));
            say("Escolha um app para compartilhar minha mensagem.");
        } catch (Exception e) {
            say("Não consegui abrir o menu de compartilhamento neste aparelho.");
        }
    }

    private void bubble(String text) {
        bubbleText = text;
        speechBubble.setText(text);
        speechBubble.scrollTo(0, 0);
        showHidden();
    }

    private void say(String text, String... anims) {
        String mine = Persona.voiced(this, text);
        Memory.of(this).log(Persona.voiced(this, "Bonzi"), mine);
        repeat(mine, anims);
    }

    /** Como say, mas sem mexer nas palavras, que podem ser do usuário. */
    private void repeat(String text, String... anims) {
        if (text == null || text.trim().isEmpty()) return;
        if (sleeping) wake();
        hidden = false;
        bubble(text);
        BonziVoice.speak(text);
        if (anims.length == 0) bonziImage.gesture();
        else bonziImage.play(anims);
    }

    /** O Bonzi canta as músicas originais, nota por nota; os outros recitam as deles. */
    private void sing() {
        if (Skin.character(this) == 0) {
            java.util.List<Song> all = Song.all(this);
            if (!all.isEmpty()) {
                Song s = all.get(new java.util.Random().nextInt(all.size()));
                if (sleeping) wake();
                hidden = false;
                bubble("♪ " + s.title + " ♪");
                BonziVoice.sing(s);
                bonziImage.play("HeadphonesContinued", "Congratulate");
                return;
            }
        }
        recite();
    }

    private void recite() { say(pick(Persona.songs(this)), "HeadphonesContinued", "Congratulate"); }

    private void tellJoke() { say(pick(Persona.jokes(this)), pick("Explain2", "Explain3", "Explain4"), pick("Giggle", "PleasedHard", "Unbelievable")); }

    private void tellStory() { say(pick(Persona.stories(this)), "Read", "ReadReturn"); }

    /** O original não tinha dança: aqui ele faz malabarismo com cocos, e o Peedy comemora. */
    private void doDance() {
        say(pick(Persona.songs(this)), "Juggle", "DoMagic1", "DoMagic2", "Congratulate");
    }

    private void sayGoodbye() {
        say("Tchau! Eu sou o BonziBuddy. Volte sempre!", "Wave", "BlowKiss");
        handler.postDelayed(() -> leave(6), 1500);
    }

    /** Espera a despedida terminar, sai de cena e fecha. */
    private void leave(int patience) {
        if (patience > 0 && BonziVoice.isSpeaking()) {
            handler.postDelayed(() -> leave(patience - 1), 500);
            return;
        }
        bonziImage.play("Hide");
        handler.postDelayed(this::finish, 2600);
    }

    // ---- Ciclo de vida --------------------------------------------------------------------

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        BonziVoice.init(this, null);
        if (!appliedLook.equals(look())) {
            build();
            say(pick("Uau! Olha só como a gente ficou bonito!", "Visual novo! Gostei!", "Mudar de casa dá trabalho, mas ficou ótimo!"));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_BUBBLE, bubbleText);
        outState.putBoolean(STATE_GREETED, hasGreeted);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (ears != null) ears.cancel();
        BonziVoice.stop();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (ears != null) ears.close();
        if (isFinishing()) BonziVoice.shutdown();
        super.onDestroy();
    }
}
