package com.bonzibuddy.app.browser;

/** Página inicial "da selva", local e sem JavaScript. Servida no endereço reservado BASE. */
final class HomePage {
    /** .invalid é reservado (RFC 2606): nunca existe na Internet de verdade. */
    static final String BASE = "https://bonzi.invalid/";
    static final String SEARCH = BASE + "search?q=";

    private HomePage() {}

    static String html(PageList favorites, String engine) {
        StringBuilder s = new StringBuilder();
        s.append("<!doctype html><html lang=pt-BR><meta charset=utf-8>")
                .append("<meta name=viewport content='width=device-width,initial-scale=1'><title>BonziWORLD</title><style>")
                .append("body{margin:0;font-family:Verdana,sans-serif;color:#143d10;background:#fff linear-gradient(#9ad6ff,#fff 190px) no-repeat}")
                .append(".top{height:44px;background:linear-gradient(#1f5a1a,#3e9a35);border-bottom:4px dashed #2c7a26}")
                .append("h1{margin:14px 0 2px;text-align:center;font:italic bold 30px Verdana,sans-serif;color:#7b2fb0;text-shadow:1px 1px 0 #fff,2px 2px 2px #555}")
                .append("p.s{margin:0 0 14px;text-align:center;font-style:italic;font-weight:bold;font-size:14px}")
                .append("form{margin:0 12px;padding:12px;background:#ffc;border:3px outset #a8672c;text-align:center}")
                .append("input[type=search]{width:62%;font-size:16px;padding:7px;border:2px inset #888;background:#fff;color:#000}")
                .append("input[type=submit]{font:italic bold 15px Verdana;padding:8px 14px;color:#ffe92e;background:#8a5220;border:2px outset #c98a4a}")
                .append("ul{list-style:none;margin:12px;padding:0;display:flex;flex-wrap:wrap;gap:4px}li{flex:1 1 40%}")
                .append("li a{display:block;padding:10px;text-align:center;font-style:italic;font-weight:bold;color:#ffe92e;text-decoration:none;")
                .append("background:linear-gradient(#c07a38,#8a5220);border:2px outset #c98a4a;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}")
                .append("h2{margin:16px 12px 0;font-size:15px}small{display:block;text-align:center;padding:8px 12px 24px}</style>")
                .append("<div class=top></div><h1>BonziWORLD</h1><p class=s>Porque lá fora é uma selva!</p>")
                .append("<form action='").append(BASE).append("search' method=get>")
                .append("<input type=search name=q placeholder='Procurar com o Bonzi' aria-label='Procurar'> <input type=submit value='Ir!'></form><ul>");
        String[] topics = {"Entretenimento", "Esportes", "Viagens", "Compras", "Finanças", "Notícias"};
        for (String t : topics) {
            s.append("<li><a href='").append(Address.search(t, SEARCH)).append("'>").append(t).append("</a>");
        }
        s.append("</ul><h2>★ Favoritos</h2>");
        if (favorites.pages.isEmpty()) {
            s.append("<small>Toque na estrela para guardar uma página aqui.</small>");
        } else {
            s.append("<ul>");
            for (PageList.Page p : favorites.pages) {
                s.append("<li><a href='").append(escape(p.url)).append("'>").append(escape(p.title)).append("</a>");
            }
            s.append("</ul>");
        }
        return s.append("<small>Busca: ").append(escape(engine)).append("</small></html>").toString();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;");
    }
}
