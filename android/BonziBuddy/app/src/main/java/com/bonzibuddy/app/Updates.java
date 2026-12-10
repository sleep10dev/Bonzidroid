package com.bonzibuddy.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Procura versões novas nas releases do GitHub. Só avisa: quem baixa e instala é o usuário. */
final class Updates {
    private static final String REPO = "sleep10dev/Bonzidroid";
    private static final String PAGE = "https://github.com/" + REPO + "/releases";
    private static final Pattern VERSION = Pattern.compile("(?<![\\d.])\\d{1,6}(?:\\.\\d{1,6})+");

    final String version, page;

    private Updates(String version, String page) {
        this.version = version;
        this.page = page;
    }

    /** A versão mais nova publicada, ou null se não houver nenhuma. Bloqueia: chamar fora da tela. */
    static Updates latest() throws IOException {
        try {
            return newest(get("https://api.github.com/repos/" + REPO + "/releases"));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    /** Texto de uma API, com limite de tempo e de tamanho. */
    static String get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("User-Agent", "Bonzidroid");
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0 && out.size() < 2_000_000; ) out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }

    static Updates newest(String json) throws JSONException {
        Updates best = null;
        JSONArray all = new JSONArray(json);
        for (int i = 0; i < all.length(); i++) {
            JSONObject r = all.getJSONObject(i);
            if (r.optBoolean("draft") || r.optBoolean("prerelease")) continue;
            String v = version(r);
            if (v == null || best != null && compare(v, best.version) <= 0) continue;
            String page = r.optString("html_url");
            best = new Updates(v, page.startsWith(PAGE + "/") ? page : PAGE);
        }
        return best;
    }

    /** Nem toda release tem a versão na tag, então tenta também o nome e o arquivo. */
    private static String version(JSONObject r) {
        StringBuilder s = new StringBuilder(r.optString("tag_name") + " " + r.optString("name"));
        JSONArray files = r.optJSONArray("assets");
        for (int i = 0; files != null && i < files.length(); i++) s.append(' ').append(files.optJSONObject(i).optString("name"));
        Matcher m = VERSION.matcher(s);
        return m.find() ? m.group() : null;
    }

    static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            long p = i < x.length ? Long.parseLong(x[i]) : 0, q = i < y.length ? Long.parseLong(y[i]) : 0;
            if (p != q) return p < q ? -1 : 1;
        }
        return 0;
    }
}
