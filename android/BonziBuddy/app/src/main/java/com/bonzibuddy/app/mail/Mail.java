package com.bonzibuddy.app.mail;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** POP3 e SMTP sobre TLS, sem bibliotecas. Só lê: nunca apaga mensagens do servidor. */
final class Mail {
    private static final int TIMEOUT_MS = 20000, MAX_CHARS = 400_000, BODY_LINES = 400;
    private static final String B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    private static final String NL = "\r\n";

    static final class Account {
        String user = "", password = "", pop = "", smtp = "";
        int popPort = 995, smtpPort = 465;
    }

    static final class Message {
        String from = "", subject = "", date = "", body = "";

        /** Só o endereço, para responder. */
        String address() {
            Matcher m = Pattern.compile("<([^<>]+)>").matcher(from);
            return m.find() ? m.group(1).trim() : from.trim();
        }

        /** Só o nome de quem mandou. */
        String name() {
            String n = from.replaceAll("<[^<>]*>", "").replace("\"", "").trim();
            return n.isEmpty() ? address() : n;
        }
    }

    private Mail() {}

    // ---- Conexão --------------------------------------------------------------------------

    private static SSLSocket secure(Socket plain, String host, int port) throws IOException {
        SSLSocket s = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(plain, host, port, true);
        SSLParameters p = s.getSSLParameters();
        p.setEndpointIdentificationAlgorithm("HTTPS"); // confere se o certificado é mesmo desse servidor
        s.setSSLParameters(p);
        s.startHandshake();
        return s;
    }

    private static Socket connect(String host, int port) throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
        s.setSoTimeout(TIMEOUT_MS);
        return s;
    }

    private static Reader reader(Socket s) throws IOException {
        return new InputStreamReader(s.getInputStream(), StandardCharsets.ISO_8859_1);
    }

    private static Writer writer(Socket s) throws IOException {
        return new OutputStreamWriter(s.getOutputStream(), StandardCharsets.ISO_8859_1);
    }

    static List<Message> fetch(Account a, int count) throws IOException {
        try (Socket plain = connect(a.pop, a.popPort); SSLSocket s = secure(plain, a.pop, a.popPort)) {
            return new Session(reader(s), writer(s)).pop(a, count);
        }
    }

    static void send(Account a, String to, String subject, String body) throws IOException {
        boolean startTls = a.smtpPort == 587 || a.smtpPort == 25;
        try (Socket plain = connect(a.smtp, a.smtpPort)) {
            if (startTls) new Session(reader(plain), writer(plain)).startTls();
            try (SSLSocket s = secure(plain, a.smtp, a.smtpPort)) {
                new Session(reader(s), writer(s)).smtp(a, to, subject, body, !startTls);
            }
        }
    }

    /** Uma conversa de linhas com o servidor. */
    static final class Session {
        private final BufferedReader in;
        private final BufferedWriter out;

        Session(Reader in, Writer out) {
            this.in = new BufferedReader(in);
            this.out = new BufferedWriter(out);
        }

        private String line() throws IOException {
            String l = in.readLine();
            if (l == null) throw new IOException("O servidor encerrou a conexão.");
            return l;
        }

        private void put(String l) throws IOException {
            out.write(l + NL);
            out.flush();
        }

        // POP3
        private String ok(String command) throws IOException {
            if (command != null) put(command);
            String l = line();
            if (!l.startsWith("+OK")) throw new IOException(l.replaceFirst("^-ERR ?", ""));
            return l;
        }

        private String text() throws IOException {
            StringBuilder b = new StringBuilder();
            for (String l; !(l = line()).equals("."); ) {
                if (b.length() < MAX_CHARS) b.append(l.startsWith(".") ? l.substring(1) : l).append('\n');
            }
            return b.toString();
        }

        List<Message> pop(Account a, int count) throws IOException {
            ok(null);
            ok("USER " + oneLine(a.user));
            ok("PASS " + oneLine(a.password));
            String[] stat = ok("STAT").split(" ");
            int total;
            try {
                total = Integer.parseInt(stat[1]);
            } catch (RuntimeException e) {
                throw new IOException("Resposta estranha do servidor.");
            }
            List<Message> all = new ArrayList<>();
            for (int i = total; i > 0 && i > total - count; i--) {
                try {
                    ok("TOP " + i + " " + BODY_LINES);
                } catch (IOException e) {
                    ok("RETR " + i); // TOP é opcional no POP3
                }
                all.add(parse(text()));
            }
            put("QUIT");
            return all;
        }

        // SMTP
        private void code(String command, char expected) throws IOException {
            if (command != null) put(command);
            String l;
            do l = line(); while (l.length() > 3 && l.charAt(3) == '-');
            if (l.isEmpty() || l.charAt(0) != expected) throw new IOException(l);
        }

        void startTls() throws IOException {
            code(null, '2');
            code("EHLO bonzi", '2');
            code("STARTTLS", '2');
        }

        void smtp(Account a, String to, String subject, String body, boolean greeting) throws IOException {
            if (greeting) code(null, '2');
            code("EHLO bonzi", '2');
            code("AUTH PLAIN " + encode(("\0" + a.user + "\0" + a.password).getBytes(StandardCharsets.UTF_8)), '2');
            code("MAIL FROM:<" + oneLine(a.user) + ">", '2');
            code("RCPT TO:<" + oneLine(to) + ">", '2');
            code("DATA", '3');
            put("From: <" + oneLine(a.user) + ">");
            put("To: <" + oneLine(to) + ">");
            put("Subject: =?UTF-8?B?" + encode(oneLine(subject).getBytes(StandardCharsets.UTF_8)) + "?=");
            put("Date: " + new java.text.SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss Z", Locale.US).format(new java.util.Date()));
            put("MIME-Version: 1.0");
            put("Content-Type: text/plain; charset=UTF-8");
            put("Content-Transfer-Encoding: base64");
            put("");
            // Em base64 nenhuma linha começa com ponto, que encerraria a mensagem antes da hora.
            String b = encode(body.getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < b.length(); i += 76) put(b.substring(i, Math.min(b.length(), i + 76)));
            code(".", '2');
            put("QUIT");
        }
    }

    /** Sem quebras de linha: quem escreve o assunto não pode inventar cabeçalhos ou comandos. */
    private static String oneLine(String s) { return s.replaceAll("[\\r\\n]+", " ").trim(); }

    // ---- Leitura da mensagem --------------------------------------------------------------

    static Message parse(String raw) {
        String[] p = split(raw);
        Message m = new Message();
        m.from = words(header(p[0], "From"));
        m.subject = words(header(p[0], "Subject"));
        m.date = header(p[0], "Date");
        m.body = body(p[0], p[1], 0).trim();
        return m;
    }

    private static String[] split(String raw) {
        int i = raw.startsWith("\n") ? 0 : raw.indexOf("\n\n");
        if (i < 0) return new String[]{raw, ""};
        return new String[]{raw.substring(0, i), raw.substring(Math.min(raw.length(), i + (i == 0 ? 1 : 2)))};
    }

    private static String header(String head, String name) {
        Matcher m = Pattern.compile("(?im)^" + name + ":[ \\t]*(.*(?:\\n[ \\t].*)*)").matcher(head);
        return m.find() ? m.group(1).replaceAll("\\n[ \\t]+", " ").trim() : "";
    }

    private static String param(String value, String name) {
        Matcher m = Pattern.compile("(?i)\\b" + name + "=(?:\"([^\"]*)\"|([^;\\s]+))").matcher(value);
        return !m.find() ? "" : m.group(1) != null ? m.group(1) : m.group(2);
    }

    private static String body(String head, String raw, int depth) {
        String type = header(head, "Content-Type"), low = type.toLowerCase(Locale.ROOT);
        String boundary = param(type, "boundary");
        if (low.startsWith("multipart/") && !boundary.isEmpty() && depth < 6) {
            String html = "";
            String[] parts = ("\n" + raw).split(Pattern.quote("\n--" + boundary));
            for (int i = 1; i < parts.length; i++) {
                if (parts[i].startsWith("--")) break;
                String[] p = split(parts[i].replaceFirst("^[^\\n]*\\n", ""));
                if (header(p[0], "Content-Disposition").toLowerCase(Locale.ROOT).startsWith("attachment")) continue;
                String t = body(p[0], p[1], depth + 1);
                if (t.trim().isEmpty()) continue;
                if (!header(p[0], "Content-Type").toLowerCase(Locale.ROOT).startsWith("text/html")) return t;
                if (html.isEmpty()) html = t;
            }
            return html;
        }
        if (!low.isEmpty() && !low.startsWith("text/")) return "";
        String enc = header(head, "Content-Transfer-Encoding").toLowerCase(Locale.ROOT);
        byte[] b = enc.equals("base64") ? decode(raw)
                : enc.equals("quoted-printable") ? quoted(raw, false)
                : raw.getBytes(StandardCharsets.ISO_8859_1);
        String s = new String(b, charset(param(type, "charset")));
        return low.startsWith("text/html") ? plain(s) : s;
    }

    static String plain(String html) {
        return html.replaceAll("(?is)<(style|script|head)\\b.*?</\\1>", " ").replaceAll("\\s+", " ")
                .replaceAll("(?i)<(br|/p|/div|/tr|/h\\d|/li)\\b[^>]*>", "\n").replaceAll("<[^>]*>", "")
                .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&amp;", "&").replaceAll(" *\\n[ \\n]*", "\n").trim();
    }

    /** Cabeçalhos com acento: =?UTF-8?B?...?= */
    private static String words(String s) {
        s = s.replaceAll("\\?=\\s+=\\?", "?==?");
        Matcher m = Pattern.compile("=\\?([^?]+)\\?([bBqQ])\\?([^?]*)\\?=").matcher(s);
        StringBuilder out = new StringBuilder();
        int end = 0;
        while (m.find()) {
            byte[] b = m.group(2).equalsIgnoreCase("b") ? decode(m.group(3)) : quoted(m.group(3), true);
            out.append(s, end, m.start()).append(new String(b, charset(m.group(1))));
            end = m.end();
        }
        return out.append(s.substring(end)).toString().trim();
    }

    private static Charset charset(String name) {
        try {
            return name.isEmpty() ? StandardCharsets.UTF_8 : Charset.forName(name);
        } catch (IllegalArgumentException e) {
            return StandardCharsets.ISO_8859_1;
        }
    }

    private static byte[] quoted(String s, boolean inHeader) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '=' && i + 1 < s.length() && s.charAt(i + 1) == '\n') {
                i++;
            } else if (c == '=' && i + 2 < s.length() && Character.digit(s.charAt(i + 1), 16) >= 0
                    && Character.digit(s.charAt(i + 2), 16) >= 0) {
                o.write(Integer.parseInt(s.substring(i + 1, i + 3), 16));
                i += 2;
            } else {
                o.write(inHeader && c == '_' ? ' ' : c);
            }
        }
        return o.toByteArray();
    }

    // java.util.Base64 só existe a partir do Android 8.
    static byte[] decode(String s) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        int acc = 0, bits = 0;
        for (char c : s.toCharArray()) {
            int v = B64.indexOf(c);
            if (v < 0) continue;
            acc = acc << 6 | v;
            if ((bits += 6) >= 8) o.write(acc >> (bits -= 8));
        }
        return o.toByteArray();
    }

    static String encode(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < b.length; i += 3) {
            int v = (b[i] & 255) << 16 | (i + 1 < b.length ? (b[i + 1] & 255) << 8 : 0) | (i + 2 < b.length ? b[i + 2] & 255 : 0);
            s.append(B64.charAt(v >> 18)).append(B64.charAt(v >> 12 & 63))
                    .append(i + 1 < b.length ? B64.charAt(v >> 6 & 63) : '=').append(i + 2 < b.length ? B64.charAt(v & 63) : '=');
        }
        return s.toString();
    }
}
