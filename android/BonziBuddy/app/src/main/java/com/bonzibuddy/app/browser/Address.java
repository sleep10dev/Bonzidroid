package com.bonzibuddy.app.browser;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Locale;

/** Transforma o que foi digitado na barra de endereço em URL ou em busca. */
public final class Address {
    public static final String HOME = "bonzi:home";

    private Address() {}

    /** Retorna null para texto vazio. */
    public static String resolve(String input, String searchPrefix) {
        String s = input == null ? "" : input.trim();
        if (s.isEmpty()) return null;
        String low = s.toLowerCase(Locale.ROOT);
        if (low.equals(HOME)) return HOME;
        if (low.matches("https?://\\S+")) return s;
        boolean host = low.matches(
                "([a-z0-9\\u00c0-\\u024f-]+\\.)+[a-z\\u00c0-\\u024f]{2,}(:\\d+)?([/?#]\\S*)?");
        boolean local = low.matches("(localhost|\\d{1,3}(\\.\\d{1,3}){3})(:\\d+)?([/?#]\\S*)?");
        if (local) return "http://" + s;
        if (host) return "https://" + s;
        return search(s, searchPrefix);
    }

    public static String search(String text, String searchPrefix) {
        try {
            return searchPrefix + URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    public static boolean isWeb(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }
}
