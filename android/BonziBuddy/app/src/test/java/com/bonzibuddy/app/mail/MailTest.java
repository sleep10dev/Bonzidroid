package com.bonzibuddy.app.mail;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class MailTest {
    private static Mail.Account account() {
        Mail.Account a = new Mail.Account();
        a.user = "bonzi@selva.test";
        a.password = "banana";
        return a;
    }

    @Test public void base64() {
        for (String s : new String[]{"", "a", "ab", "abc", "ação"}) {
            byte[] b = s.getBytes(StandardCharsets.UTF_8);
            assertEquals(java.util.Base64.getEncoder().encodeToString(b), Mail.encode(b));
            assertArrayEquals(b, Mail.decode(Mail.encode(b)));
        }
    }

    @Test public void popReadsNewestFirstAndNeverDeletes() throws IOException {
        StringWriter out = new StringWriter();
        String in = "+OK oi\r\n+OK\r\n+OK\r\n+OK 2 300\r\n"
                + "+OK\r\nFrom: =?UTF-8?Q?Jos=C3=A9_Silva?= <jose@x.test>\r\nSubject: =?UTF-8?B?T2zDoQ==?=\r\n\r\nlinha\r\n..ponto\r\n.\r\n"
                + "-ERR nao sei TOP\r\n+OK\r\nFrom: b@x.test\r\nSubject: B\r\n\r\noi\r\n.\r\n";
        List<Mail.Message> all = new Mail.Session(new StringReader(in), out).pop(account(), 15);
        assertEquals(2, all.size());
        Mail.Message m = all.get(0);
        assertEquals("José Silva", m.name());
        assertEquals("jose@x.test", m.address());
        assertEquals("Olá", m.subject);
        assertEquals("linha\n.ponto", m.body);
        assertEquals("oi", all.get(1).body);
        assertTrue(out.toString().contains("TOP 2 "));
        assertFalse(out.toString().contains("DELE"));
    }

    @Test public void wrongPassword() {
        try {
            new Mail.Session(new StringReader("+OK\r\n+OK\r\n-ERR senha errada\r\n"), new StringWriter()).pop(account(), 5);
            fail();
        } catch (IOException e) {
            assertEquals("senha errada", e.getMessage());
        }
    }

    @Test public void multipartPrefersPlainAndSkipsAttachments() {
        Mail.Message m = Mail.parse("Subject: x\nContent-Type: multipart/mixed;\n boundary=\"B\"\n\npre\n--B\n"
                + "Content-Type: text/plain\nContent-Disposition: attachment\n\nanexo\n--B\n"
                + "Content-Type: multipart/alternative; boundary=C\n\n--C\nContent-Type: text/html\n\n<b>html</b>\n--C\n"
                + "Content-Type: text/plain; charset=iso-8859-1\nContent-Transfer-Encoding: quoted-printable\n\na=E7=E3=\no\n--C--\n--B--\n");
        assertEquals("ação", m.body);
    }

    @Test public void htmlOnly() {
        assertEquals("Oi & tchau\nfim", Mail.parse("Content-Type: text/html\n\n<style>p{}</style><p>Oi &amp; tchau</p>\n<p>fim</p>").body);
    }

    @Test public void smtpBlocksHeaderInjection() throws IOException {
        StringWriter out = new StringWriter();
        new Mail.Session(new StringReader("220 x\r\n250-a\r\n250 b\r\n235 ok\r\n250 ok\r\n250 ok\r\n354 vai\r\n250 ok\r\n"), out)
                .smtp(account(), "a@x.test", "oi\r\nBcc: z@x.test", ".\n.", true);
        assertTrue(out.toString().endsWith("\r\n.\r\nQUIT\r\n"));
        assertFalse(out.toString().contains("Bcc"));
    }
}
