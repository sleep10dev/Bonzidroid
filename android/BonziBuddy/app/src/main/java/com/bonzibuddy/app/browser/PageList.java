package com.bonzibuddy.app.browser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Lista de páginas (favoritos ou histórico), mais recente primeiro, sem URLs repetidas. */
public final class PageList {
    public static final class Page {
        public final String title, url;
        public final long time;

        public Page(String title, String url, long time) {
            this.title = title == null || title.trim().isEmpty() ? url : title;
            this.url = url;
            this.time = time;
        }
    }

    public final List<Page> pages = new ArrayList<>();
    private final int max;

    public PageList(int max) { this.max = max; }

    public void add(String title, String url, long time) {
        remove(url);
        pages.add(0, new Page(title, url, time));
        while (pages.size() > max) pages.remove(pages.size() - 1);
    }

    public boolean remove(String url) { return pages.removeIf(p -> p.url.equals(url)); }

    public boolean has(String url) {
        for (Page p : pages) if (p.url.equals(url)) return true;
        return false;
    }

    public String toJson() {
        try {
            JSONArray a = new JSONArray();
            for (Page p : pages) a.put(new JSONObject().put("t", p.title).put("u", p.url).put("d", p.time));
            return a.toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public static PageList fromJson(String json, int max) {
        PageList l = new PageList(max);
        if (json == null) return l;
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length() && i < max; i++) {
                JSONObject o = a.getJSONObject(i);
                l.pages.add(new Page(o.optString("t"), o.getString("u"), o.optLong("d")));
            }
        } catch (JSONException e) {
            l.pages.clear(); // dados corrompidos: recomeça vazio
        }
        return l;
    }
}
