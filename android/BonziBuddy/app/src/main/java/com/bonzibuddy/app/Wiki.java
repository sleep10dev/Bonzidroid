package com.bonzibuddy.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;

/** Responde "o que é" e "quem foi" com o começo do artigo da Wikipédia. */
final class Wiki {
    private Wiki() {}

    /** Null se não houver artigo. Bloqueia: chamar fora da tela. */
    static String about(String subject) throws IOException {
        try {
            return first(Updates.get("https://pt.wikipedia.org/w/api.php?action=query&format=json&formatversion=2"
                    + "&prop=extracts&exintro=1&explaintext=1&exsentences=2&redirects=1&generator=search&gsrlimit=1&gsrsearch="
                    + URLEncoder.encode(subject, "UTF-8")));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    static String first(String json) throws JSONException {
        JSONObject q = new JSONObject(json).optJSONObject("query");
        JSONArray pages = q == null ? null : q.optJSONArray("pages");
        if (pages == null || pages.length() == 0) return null;
        // parênteses de pronúncia e datas atrapalham a leitura em voz alta
        String s = pages.getJSONObject(0).optString("extract").replaceAll("\\s*\\([^()]*\\)", "").replaceAll("\\s+", " ").trim();
        return s.isEmpty() ? null : s.length() > 600 ? s.substring(0, 600) + "..." : s;
    }
}
