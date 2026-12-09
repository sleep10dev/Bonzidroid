package com.bonzibuddy.app.browser;

import static com.bonzibuddy.app.Ui.MATCH;
import static com.bonzibuddy.app.Ui.WRAP;
import static com.bonzibuddy.app.Ui.dp;
import static com.bonzibuddy.app.Ui.lp;
import static com.bonzibuddy.app.Ui.pick;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.Message;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.bonzibuddy.app.Art;
import com.bonzibuddy.app.BonziBar;
import com.bonzibuddy.app.BonziVoice;
import com.bonzibuddy.app.Skin;
import com.bonzibuddy.app.Ui;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Navegador do Bonzi: um WebView por aba, com cara de Internet Explorer da época. */
public class BrowserActivity extends Activity {
    /** Endereço ou busca para abrir; ausente = página inicial. */
    public static final String EXTRA_QUERY = "query";

    private static final int MAX_TABS = 6, MAX_HISTORY = 300, MAX_FAVORITES = 100;
    private static final int GRAY = 0xFFD4D0C8;
    private static final String[][] ENGINES = {
            {"DuckDuckGo", "https://duckduckgo.com/?q="},
            {"Google", "https://www.google.com/search?q="},
            {"Bing", "https://www.bing.com/search?q="},
            {"Startpage", "https://www.startpage.com/do/search?q="},
    };
    /** Opções de privacidade: chave, rótulo e padrão. */
    private static final String[] PRIVACY_KEYS = {"js", "cookies", "thirdParty", "keepHistory", "clearOnExit"};
    private static final String[] PRIVACY_LABELS = {"Permitir JavaScript", "Permitir cookies",
            "Permitir cookies de terceiros", "Guardar histórico", "Apagar tudo ao sair"};
    private static final boolean[] PRIVACY_DEFAULTS = {true, true, false, true, false};

    private final List<WebView> tabs = new ArrayList<>();
    private int current = -1;
    private SharedPreferences prefs;
    /** Lida também pela thread do WebView ao montar a página inicial. */
    private volatile String homeHtml = "";
    private PageList favorites, history;

    private FrameLayout host;
    private LinearLayout tabStrip;
    private EditText address;
    private TextView lock;
    private ProgressBar progress;
    private Button back, forward, star, reload;
    private BonziBar bonzi;
    private boolean loading, bonziClosed, leaving;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("browser", MODE_PRIVATE);
        favorites = PageList.fromJson(prefs.getString("favorites", null), MAX_FAVORITES);
        history = PageList.fromJson(prefs.getString("history", null), MAX_HISTORY);
        refreshHome();
        BonziVoice.init(this, null);
        buildChrome();

        ArrayList<String> saved = state == null ? null : state.getStringArrayList("tabs");
        if (saved != null && !saved.isEmpty()) {
            for (String u : saved) newTab(u);
            select(Math.min(state.getInt("current"), tabs.size() - 1));
        } else {
            String q = getIntent().getStringExtra(EXTRA_QUERY);
            String url = resolve(q);
            newTab(url == null ? home() : url);
            bonzi.say(pick("É uma selva lá fora! Segura na minha mão!",
                    "Vamos surfar na Internet! Eu levo a banana.",
                    "Digite aí em cima onde você quer ir!"), true);
        }
    }

    // ---- Tela -----------------------------------------------------------------------------

    private void buildChrome() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(GRAY);
        Skin skin = Skin.current(this);
        root.addView(Ui.titleBar(this, "Navegador do Bonzi", skin.titleFrom, skin.titleTo, this::finish), lp(MATCH, dp(30), 0));

        LinearLayout tools = Ui.row(this);
        tools.setBackground(Art.of(Art.bevel(GRAY)));
        tools.setPadding(dp(2), dp(2), dp(2), dp(2));
        back = tool(tools, "◄", "Voltar", () -> {
            if (web().canGoBack()) web().goBack();
        });
        forward = tool(tools, "►", "Avançar", () -> {
            if (web().canGoForward()) web().goForward();
        });
        reload = tool(tools, "↻", "Atualizar", () -> {
            if (loading) web().stopLoading();
            else web().reload();
        });
        tool(tools, "⌂", "Página inicial", () -> go(home()));
        star = tool(tools, "☆", "Adicionar aos favoritos", this::toggleFavorite);
        tool(tools, "★≡", "Favoritos", () -> showPages("Favoritos", favorites, "favorites"));
        tool(tools, "≡", "Menu", this::showMenu);
        root.addView(tools, lp(MATCH, dp(46), 0));

        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(4), dp(3), dp(4), dp(3));
        lock = Ui.text(this, "", 13, 0xFF000000, Typeface.NORMAL);
        bar.addView(lock, lp(WRAP, WRAP, 0));
        address = new EditText(this);
        address.setSingleLine();
        address.setTextSize(14);
        address.setTextColor(0xFF000000);
        address.setHintTextColor(0xFF777777);
        address.setHint("Endereço ou busca");
        address.setContentDescription("Endereço");
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        address.setSelectAllOnFocus(true);
        address.setBackground(Art.of(Art.sunken(0xFFFFFFFF)));
        address.setPadding(dp(8), 0, dp(8), 0);
        address.setOnEditorActionListener((v, a, e) -> {
            if (e != null && e.getAction() != android.view.KeyEvent.ACTION_DOWN) return true;
            goTyped();
            return true;
        });
        LinearLayout.LayoutParams ap = lp(0, dp(40), 1);
        ap.leftMargin = dp(4);
        bar.addView(address, ap);
        Button go = Ui.button(this, "Ir", 14, 0xFF000000, Art.pressable(Art.bevel(GRAY)), this::goTyped);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(go, lp(dp(48), dp(40), 0));
        root.addView(bar, lp(MATCH, WRAP, 0));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        tabStrip = Ui.row(this);
        hs.addView(tabStrip);
        root.addView(hs, lp(MATCH, dp(36), 0));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        root.addView(progress, lp(MATCH, dp(4), 0));

        host = new FrameLayout(this);
        host.setBackgroundColor(0xFFFFFFFF);
        root.addView(host, lp(MATCH, 0, 1));

        bonzi = new BonziBar(this);
        bonzi.setBackground(Art.of(skin.bar));
        bonzi.face.setOnClickListener(v -> bonzi.say(pick(
                "Quer que eu procure alguma coisa? É só digitar lá em cima!",
                "Eu adoro essa página! Tem banana?",
                "Cuidado com sites que prometem bananas grátis!",
                "Toque na estrelinha e eu guardo essa página pra você."), true));
        bonzi.face.setOnLongClickListener(v -> {
            bonziClosed = true;
            showBonzi();
            return true;
        });
        root.addView(bonzi, lp(MATCH, WRAP, 0));
        setContentView(root);
        showBonzi();
    }

    private Button tool(LinearLayout box, String glyph, String description, Runnable action) {
        Button b = Ui.button(this, glyph, 18, 0xFF1A1A1A, Art.pressable(Art.bevel(GRAY)), action);
        b.setTypeface(Typeface.DEFAULT);
        b.setContentDescription(description);
        box.addView(b, lp(0, MATCH, 1));
        return b;
    }

    private void showBonzi() {
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        bonzi.setVisibility(land || bonziClosed ? View.GONE : View.VISIBLE);
    }

    private void refreshChrome() {
        if (current < 0) return;
        WebView w = web();
        String url = w.getUrl();
        back.setEnabled(w.canGoBack());
        back.setAlpha(w.canGoBack() ? 1 : .35f);
        forward.setEnabled(w.canGoForward());
        forward.setAlpha(w.canGoForward() ? 1 : .35f);
        reload.setText(loading ? "✕" : "↻");
        reload.setContentDescription(loading ? "Parar" : "Atualizar");
        star.setText(url != null && favorites.has(url) ? "★" : "☆");
        if (!address.hasFocus()) address.setText(isHome(url) ? Address.HOME : url == null ? "" : url);
        lock.setText(isHome(url) ? "🍌" : url != null && url.startsWith("https://") ? "🔒" : "⚠");
        lock.setContentDescription(url != null && url.startsWith("https://") ? "Conexão segura" : "Conexão não segura");

        tabStrip.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            final int n = i;
            String t = isHome(tabs.get(i).getUrl()) ? "BonziWORLD" : tabs.get(i).getTitle();
            TextView label = Ui.text(this, t == null || t.isEmpty() ? "Nova aba" : t, 12, 0xFF000000,
                    i == current ? Typeface.BOLD : Typeface.NORMAL);
            label.setSingleLine();
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER_VERTICAL);
            label.setPadding(dp(8), 0, dp(4), 0);
            label.setBackground(Art.of(Art.bevel(i == current ? 0xFFFFFFFF : GRAY)));
            label.setOnClickListener(v -> select(n));
            tabStrip.addView(label, lp(dp(112), dp(36), 0));
            Button x = Ui.button(this, "✕", 12, 0xFF000000,
                    Art.pressable(Art.bevel(i == current ? 0xFFFFFFFF : GRAY)), () -> closeTab(n));
            x.setContentDescription("Fechar aba");
            tabStrip.addView(x, lp(dp(34), dp(36), 0));
            if (i == current) tabStrip.post(() -> label.requestRectangleOnScreen(
                    new android.graphics.Rect(0, 0, dp(146), dp(36)), true));
        }
        Button plus = Ui.button(this, "+", 18, 0xFF000000, Art.pressable(Art.bevel(GRAY)), () -> {
            if (newTab(home())) bonzi.say(pick("Mais uma aba? Só tenho duas mãos!", "Aba novinha em folha de bananeira!"), false);
        });
        plus.setContentDescription("Nova aba");
        tabStrip.addView(plus, lp(dp(44), dp(36), 0));
    }

    // ---- Abas e navegação -----------------------------------------------------------------

    private WebView web() { return tabs.get(current); }

    private boolean newTab(String url) {
        if (tabs.size() >= MAX_TABS) {
            bonzi.say("Ufa! " + MAX_TABS + " abas é o máximo que eu consigo segurar. Feche uma!", true);
            return false;
        }
        WebView w = createWebView();
        tabs.add(w);
        host.addView(w, new FrameLayout.LayoutParams(MATCH, MATCH));
        select(tabs.size() - 1);
        load(w, url);
        return true;
    }

    private void select(int n) {
        current = n;
        loading = false;
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).setVisibility(i == n ? View.VISIBLE : View.GONE);
        progress.setProgress(0);
        address.clearFocus();
        refreshChrome();
    }

    private void closeTab(int n) {
        if (tabs.size() == 1) {
            finish();
            return;
        }
        destroy(tabs.remove(n));
        select(n < current ? current - 1 : Math.min(current, tabs.size() - 1));
    }

    private void destroy(WebView w) {
        host.removeView(w);
        w.destroy();
    }

    private int engine() {
        int e = prefs.getInt("engine", 0);
        return e >= 0 && e < ENGINES.length ? e : 0;
    }

    private String resolve(String typed) { return Address.resolve(typed, ENGINES[engine()][1]); }

    private String home() { return prefs.getString("home", Address.HOME); }

    private static boolean isHome(String url) { return url != null && url.startsWith(HomePage.BASE); }

    private void refreshHome() { homeHtml = HomePage.html(favorites, ENGINES[engine()][0]); }

    private void load(WebView w, String url) {
        w.loadUrl(Address.HOME.equals(url) ? HomePage.BASE : url);
    }

    private void go(String url) {
        address.clearFocus();
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(address.getWindowToken(), 0);
        load(web(), url);
        web().requestFocus();
    }

    private void goTyped() {
        String url = resolve(address.getText().toString());
        if (url != null) go(url);
    }

    private boolean privacy(int i) { return prefs.getBoolean(PRIVACY_KEYS[i], PRIVACY_DEFAULTS[i]); }

    @SuppressLint("SetJavaScriptEnabled") // o usuário pode desligar em Privacidade
    private void applyPrivacy(WebView w) {
        w.getSettings().setJavaScriptEnabled(privacy(0));
        w.getSettings().setDomStorageEnabled(privacy(1));
        CookieManager.getInstance().setAcceptCookie(privacy(1));
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, privacy(1) && privacy(2));
    }

    private WebView createWebView() {
        WebView w = new WebView(this);
        WebSettings s = w.getSettings();
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        applyPrivacy(w);
        w.setWebViewClient(new Client());
        w.setWebChromeClient(new Chrome());
        w.setDownloadListener((url, agent, disposition, mime, size) ->
                bonzi.say("Eu ainda não sei baixar arquivos por aqui. Esse download ficou de fora!", true));
        return w;
    }

    private final class Client extends WebViewClient {
        private boolean failed;

        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            String url = u.toString();
            if (url.startsWith(HomePage.SEARCH)) {
                String q = resolve(u.getQueryParameter("q"));
                load(v, q == null ? Address.HOME : q);
                return true;
            }
            if (Address.isWeb(url)) return false;
            if (r.isForMainFrame() && r.hasGesture()) openOutside(u);
            return true;
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            if (!isHome(r.getUrl().toString())) return null;
            byte[] body = r.isForMainFrame() ? homeHtml.getBytes(StandardCharsets.UTF_8) : new byte[0];
            return new WebResourceResponse("text/html", "utf-8", new ByteArrayInputStream(body));
        }

        @Override public void onPageStarted(WebView v, String url, Bitmap icon) {
            failed = false;
            if (current >= 0 && v == web()) {
                loading = true;
                refreshChrome();
            }
        }

        @Override public void doUpdateVisitedHistory(WebView v, String url, boolean isReload) {
            if (current >= 0 && v == web()) refreshChrome();
        }

        @Override public void onPageFinished(WebView v, String url) {
            if (!failed && Address.isWeb(url) && !isHome(url) && privacy(3)) {
                history.add(v.getTitle(), url, System.currentTimeMillis());
                prefs.edit().putString("history", history.toJson()).apply();
            }
            if (current >= 0 && v == web()) {
                loading = false;
                progress.setProgress(0);
                refreshChrome();
            }
        }

        @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
            if (!r.isForMainFrame()) return;
            failed = true;
            bonzi.say("Ih, não consegui chegar lá! A Internet está ligada? O endereço está certo?", true);
        }

        @Override public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
            h.cancel();
            failed = true;
            v.stopLoading();
            loading = false;
            progress.setProgress(0);
            refreshChrome();
            bonzi.say("Opa! Esse site não provou que é quem diz ser. Melhor não entrar, amigo.", true);
        }

        @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
            int n = tabs.indexOf(v);
            if (n >= 0) {
                WebView fresh = createWebView();
                destroy(v);
                tabs.set(n, fresh);
                host.addView(fresh, new FrameLayout.LayoutParams(MATCH, MATCH));
                load(fresh, Address.HOME);
                select(Math.max(0, current));
                bonzi.say("Essa página era pesada demais e escorregou da minha mão!", true);
            }
            return true;
        }
    }

    private final class Chrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView v, int p) {
            if (current >= 0 && v == web()) progress.setProgress(p == 100 ? 0 : p);
        }
        @Override public void onReceivedTitle(WebView v, String title) { refreshChrome(); }
        @Override public void onPermissionRequest(PermissionRequest r) { r.deny(); }
        @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback c) {
            c.invoke(o, false, false);
        }
        @Override public boolean onCreateWindow(WebView v, boolean dialog, boolean gesture, Message m) { return false; }
    }

    /** Links de e-mail, telefone etc.: pergunta antes; esquemas perigosos são ignorados. */
    private void openOutside(Uri u) {
        String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(java.util.Locale.ROOT);
        if (!scheme.matches("mailto|tel|sms|geo|market|whatsapp")) {
            bonzi.say("Esse link quer sair da selva por um caminho estranho. Bloqueei!", false);
            return;
        }
        Ui.confirm(this, "Sair do navegador?", "Este link abre outro aplicativo:\n" + u, () -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, u));
            } catch (ActivityNotFoundException e) {
                bonzi.say("Não achei nenhum aplicativo para abrir isso.", false);
            }
        });
    }

    // ---- Favoritos, histórico e privacidade -----------------------------------------------

    private void toggleFavorite() {
        String url = web().getUrl();
        if (url == null || isHome(url)) {
            bonzi.say("Essa já é a nossa casa! Não precisa de estrelinha.", false);
            return;
        }
        if (favorites.remove(url)) bonzi.say("Tirei dos favoritos. Página passada não move macaco!", false);
        else {
            favorites.add(web().getTitle(), url, System.currentTimeMillis());
            bonzi.say("Guardei nos favoritos, junto com as minhas bananas!", false);
        }
        saveFavorites();
    }

    private void saveFavorites() {
        prefs.edit().putString("favorites", favorites.toJson()).apply();
        refreshHome();
        refreshChrome();
    }

    private void showPages(String title, PageList list, String key) {
        if (list.pages.isEmpty()) {
            Ui.info(this, title, key.equals("favorites")
                    ? "Nada por aqui ainda. Toque na estrela ☆ para guardar uma página."
                    : "Nenhuma página visitada.");
            return;
        }
        String[] items = new String[list.pages.size()];
        for (int i = 0; i < items.length; i++) {
            items[i] = list.pages.get(i).title + "\n" + list.pages.get(i).url;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(title)
                .setItems(items, (d, i) -> go(list.pages.get(i).url))
                .setNegativeButton("Fechar", null)
                .setNeutralButton("Remover…", (d, w) -> removePages(title, list, key, items));
        b.show();
    }

    private void removePages(String title, PageList list, String key, String[] items) {
        boolean[] on = new boolean[items.length];
        List<PageList.Page> snapshot = new ArrayList<>(list.pages);
        new AlertDialog.Builder(this).setTitle("Remover de " + title)
                .setMultiChoiceItems(items, on, (d, i, c) -> on[i] = c)
                .setPositiveButton("Remover", (d, w) -> {
                    for (int i = 0; i < on.length; i++) if (on[i]) list.remove(snapshot.get(i).url);
                    prefs.edit().putString(key, list.toJson()).apply();
                    refreshHome();
                    refreshChrome();
                })
                .setNegativeButton("Cancelar", null).show();
    }

    private void showMenu() {
        Ui.menu(this, "Ferramentas", new String[]{"Histórico", "Privacidade…", "Apagar dados de navegação…",
                "Mecanismo de busca…", "Usar esta página como inicial", "Restaurar página inicial do Bonzi",
                bonziClosed ? "Mostrar o Bonzi" : "Esconder o Bonzi"}, i -> {
            if (i == 0) showPages("Histórico", history, "history");
            else if (i == 1) showPrivacy();
            else if (i == 2) Ui.confirm(this, "Apagar dados de navegação?",
                    "Histórico, cookies, cache e dados de sites serão apagados. Os favoritos ficam.", () -> {
                        clearData();
                        bonzi.say("Pronto! Ninguém vai saber das bananas que você andou pesquisando.", true);
                    });
            else if (i == 3) {
                String[] names = new String[ENGINES.length];
                for (int k = 0; k < names.length; k++) names[k] = ENGINES[k][0];
                Ui.choose(this, "Mecanismo de busca", names, engine(), k -> {
                    prefs.edit().putInt("engine", k).apply();
                    refreshHome();
                });
            } else if (i == 4 || i == 5) {
                String url = web().getUrl();
                String h = i == 5 || url == null || isHome(url) ? Address.HOME : url;
                prefs.edit().putString("home", h).apply();
                bonzi.say(h.equals(Address.HOME) ? "Lar, doce selva!" : "Combinado, essa é a nossa nova página inicial!", false);
            } else {
                bonziClosed = !bonziClosed;
                showBonzi();
            }
        });
    }

    private void showPrivacy() {
        boolean[] on = new boolean[PRIVACY_KEYS.length];
        for (int i = 0; i < on.length; i++) on[i] = privacy(i);
        new AlertDialog.Builder(this).setTitle("Privacidade")
                .setMultiChoiceItems(PRIVACY_LABELS, on, (d, i, c) -> on[i] = c)
                .setPositiveButton("OK", (d, w) -> {
                    SharedPreferences.Editor e = prefs.edit();
                    for (int i = 0; i < on.length; i++) e.putBoolean(PRIVACY_KEYS[i], on[i]);
                    e.apply();
                    for (WebView t : tabs) applyPrivacy(t);
                    web().reload();
                    bonzi.say("Seus segredos estão a salvo comigo!", false);
                })
                .setNegativeButton("Cancelar", null).show();
    }

    private void clearData() {
        history.pages.clear();
        prefs.edit().remove("history").apply();
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        for (WebView t : tabs) {
            t.clearCache(true);
            t.clearHistory();
            t.clearFormData();
        }
        refreshChrome();
    }

    // ---- Ciclo de vida --------------------------------------------------------------------

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        showBonzi();
    }

    @Override
    public void onBackPressed() {
        if (web().canGoBack()) web().goBack();
        else if (tabs.size() > 1) closeTab(current);
        else super.onBackPressed();
    }

    @Override
    public void finish() {
        if (!leaving) {
            leaving = true;
            if (privacy(4)) clearData();
        }
        super.finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        ArrayList<String> urls = new ArrayList<>();
        for (WebView t : tabs) urls.add(t.getUrl() == null || isHome(t.getUrl()) ? Address.HOME : t.getUrl());
        out.putStringArrayList("tabs", urls);
        out.putInt("current", current);
    }

    @Override
    protected void onPause() {
        super.onPause();
        BonziVoice.stop();
        for (WebView t : tabs) t.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        for (WebView t : tabs) t.onResume();
    }

    @Override
    protected void onDestroy() {
        for (WebView t : tabs) {
            ((ViewGroup) t.getParent()).removeView(t);
            t.destroy();
        }
        tabs.clear();
        super.onDestroy();
    }
}
