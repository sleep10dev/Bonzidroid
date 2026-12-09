package com.bonzibuddy.app.mail;

import static com.bonzibuddy.app.Ui.MATCH;
import static com.bonzibuddy.app.Ui.WRAP;
import static com.bonzibuddy.app.Ui.dp;
import static com.bonzibuddy.app.Ui.lp;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.bonzibuddy.app.Art;
import com.bonzibuddy.app.BonziBar;
import com.bonzibuddy.app.BonziVoice;
import com.bonzibuddy.app.Skin;
import com.bonzibuddy.app.Ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Correio do Bonzi: ele busca, lê em voz alta e envia os e-mails do usuário. */
public class MailActivity extends Activity {
    private static final int COUNT = 15, READ_ALOUD = 1500;
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private List<Mail.Message> messages = new ArrayList<>();
    private Skin skin;
    private BonziBar bonzi;
    private LinearLayout list;

    private interface Job { void run() throws IOException; }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        skin = Skin.current(this);
        BonziVoice.init(this, null);
        LinearLayout win = Ui.column(this);
        win.setBackground(Art.of(Art.bevel(skin.frame)));
        win.setPadding(dp(3), dp(3), dp(3), dp(3));
        win.addView(Ui.titleBar(this, "Correio do Bonzi", skin.titleFrom, skin.titleTo, this::finish), lp(MATCH, dp(30), 0));
        LinearLayout bar = Ui.row(this);
        button(bar, "Buscar", this::fetch);
        button(bar, "Escrever", () -> write("", ""));
        button(bar, "Conta", this::account);
        win.addView(bar, lp(MATCH, dp(44), 0));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Art.of(Art.sunken(skin.panel)));
        scroll.setPadding(dp(3), dp(3), dp(3), dp(3));
        list = Ui.column(this);
        scroll.addView(list);
        win.addView(scroll, lp(MATCH, 0, 1));
        bonzi = new BonziBar(this);
        win.addView(bonzi, lp(MATCH, dp(96), 0));
        setContentView(win);
        if (Vault.load(this) == null) bonzi.say("Toque em Conta para me contar qual é o seu e-mail.", true);
        else fetch();
    }

    private void button(LinearLayout box, String label, Runnable action) {
        box.addView(Ui.button(this, label, 14, skin.plankText, Art.pressable(skin.plank), action), lp(0, MATCH, 1));
    }

    // ---- Rede -----------------------------------------------------------------------------

    private void background(Job job, Runnable done) {
        work.execute(() -> {
            String problem = null;
            try {
                job.run();
            } catch (IOException | RuntimeException e) {
                problem = e instanceof java.net.UnknownHostException ? "não achei esse servidor."
                        : e.getMessage() == null ? "sem resposta do servidor." : e.getMessage();
            }
            String p = problem;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (p == null) {
                    done.run();
                } else {
                    bonzi.say("Não deu certo: " + p, false);
                    BonziVoice.speak("Ih, não deu certo.");
                    bonzi.face.play("Sad");
                }
            });
        });
    }

    private void fetch() {
        Mail.Account a = Vault.load(this);
        if (a == null) {
            account();
            return;
        }
        bonzi.say("Vou olhar a caixa de correio...", true);
        bonzi.face.play("MailCheck", "Search");
        List<Mail.Message> found = new ArrayList<>();
        background(() -> found.addAll(Mail.fetch(a, COUNT)), () -> {
            messages = found;
            show();
            bonzi.say(found.isEmpty() ? "Nenhum e-mail por aqui." : "Aqui estão seus e-mails mais recentes!", true);
            bonzi.face.play(found.isEmpty() ? "MailCheckEmpty" : "MailCheckFull", "MailReturn");
        });
    }

    private void show() {
        list.removeAllViews();
        for (Mail.Message m : messages) {
            TextView t = Ui.text(this, m.name() + "\n" + (m.subject.isEmpty() ? "(sem assunto)" : m.subject),
                    14, skin.label, Typeface.BOLD);
            t.setPadding(dp(10), dp(8), dp(10), dp(8));
            t.setMaxLines(3);
            t.setBackground(Art.pressable(Art.bevel(skin.frame)));
            t.setOnClickListener(v -> open(m));
            list.addView(t, lp(MATCH, WRAP, 0));
        }
    }

    private void open(Mail.Message m) {
        new AlertDialog.Builder(this)
                .setTitle(m.subject.isEmpty() ? "(sem assunto)" : m.subject)
                .setMessage("De: " + m.from + "\n" + m.date + "\n\n" + (m.body.isEmpty() ? "(sem texto)" : m.body))
                .setPositiveButton("Bonzi, leia", (d, w) -> {
                    String all = "E-mail de " + m.name() + ". Assunto: " + m.subject + ". "
                            + m.body.replaceAll("https?://\\S+", "link");
                    bonzi.say("Escuta só!", false);
                    BonziVoice.speak(all.substring(0, Math.min(all.length(), READ_ALOUD)));
                    bonzi.face.play("MailRead");
                })
                .setNeutralButton("Responder", (d, w) -> write(m.address(), m.subject.matches("(?i)re:.*") ? m.subject : "Re: " + m.subject))
                .setNegativeButton("Fechar", null).show();
    }

    // ---- Formulários ----------------------------------------------------------------------

    private EditText field(LinearLayout box, String hint, String value, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setInputType(type);
        e.setSaveEnabled(false);
        box.addView(e, lp(MATCH, WRAP, 0));
        return e;
    }

    private LinearLayout form() {
        LinearLayout box = Ui.column(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        return box;
    }

    private void write(String to, String subject) {
        Mail.Account a = Vault.load(this);
        if (a == null) {
            account();
            return;
        }
        LinearLayout box = form();
        int text = InputType.TYPE_CLASS_TEXT;
        EditText who = field(box, "Para", to, text | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText what = field(box, "Assunto", subject, text | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText body = field(box, "Mensagem", "", text | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        body.setMinLines(4);
        AlertDialog d = new AlertDialog.Builder(this).setTitle("Escrever").setView(scrolled(box))
                .setPositiveButton("Enviar", null).setNegativeButton("Cancelar", null).setCancelable(false).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = who.getText().toString().trim();
            if (!address.matches("[^\\s<>@]+@[^\\s<>@]+")) {
                who.setError("Endereço inválido");
                return;
            }
            v.setEnabled(false);
            bonzi.say("Levando a carta...", true);
            bonzi.face.play("Write", "WriteReturn");
            background(() -> Mail.send(a, address, what.getText().toString(), body.getText().toString()), () -> {
                d.dismiss();
                bonzi.say("Carta entregue!", true);
                bonzi.face.play("Congratulate");
            });
            v.postDelayed(() -> v.setEnabled(true), 25000);
        });
    }

    private ScrollView scrolled(LinearLayout box) {
        ScrollView s = new ScrollView(this);
        s.addView(box);
        return s;
    }

    private void account() {
        Mail.Account old = Vault.load(this);
        Mail.Account a = old == null ? new Mail.Account() : old;
        LinearLayout box = form();
        int text = InputType.TYPE_CLASS_TEXT, uri = text | InputType.TYPE_TEXT_VARIATION_URI, num = InputType.TYPE_CLASS_NUMBER;
        EditText user = field(box, "Seu e-mail", a.user, text | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass = field(box, old == null ? "Senha" : "Senha (vazio mantém a atual)", "", text | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText pop = field(box, "Servidor POP3 (ex.: pop.gmail.com)", a.pop, uri);
        EditText popPort = field(box, "Porta POP3", String.valueOf(a.popPort), num);
        EditText smtp = field(box, "Servidor SMTP (ex.: smtp.gmail.com)", a.smtp, uri);
        EditText smtpPort = field(box, "Porta SMTP", String.valueOf(a.smtpPort), num);
        box.addView(Ui.text(this, "Gmail e Yahoo pedem uma senha de app. A senha fica cifrada só neste aparelho.",
                12, 0xFF808080, Typeface.NORMAL));
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle("Conta de e-mail").setView(scrolled(box))
                .setPositiveButton("Salvar", null).setNegativeButton("Cancelar", null);
        if (old != null) b.setNeutralButton("Esquecer", (d, w) -> {
            Vault.forget(this);
            messages.clear();
            show();
            bonzi.say("Pronto, esqueci tudo!", true);
        });
        AlertDialog d = b.show();
        d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Mail.Account n = new Mail.Account();
            n.user = user.getText().toString().trim();
            n.password = pass.length() > 0 ? pass.getText().toString() : a.password;
            n.pop = pop.getText().toString().trim();
            n.smtp = smtp.getText().toString().trim();
            n.popPort = port(popPort, 995);
            n.smtpPort = port(smtpPort, 465);
            if (n.user.isEmpty() || n.password.isEmpty() || n.pop.isEmpty() || n.smtp.isEmpty()) {
                user.setError("Preencha tudo");
                return;
            }
            if (!Vault.save(this, n)) {
                user.setError("Este aparelho não conseguiu guardar a senha");
                return;
            }
            d.dismiss();
            fetch();
        });
    }

    private static int port(EditText e, int normal) {
        try {
            int p = Integer.parseInt(e.getText().toString());
            return p > 0 && p < 65536 ? p : normal;
        } catch (NumberFormatException x) {
            return normal;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        BonziVoice.stop();
    }

    @Override
    protected void onDestroy() {
        work.shutdownNow();
        super.onDestroy();
    }
}
