package com.bonzibuddy.app.mail;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import com.bonzibuddy.app.Skin;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.GCMParameterSpec;

/** Guarda a conta de e-mail; a senha fica cifrada com uma chave que não sai do Android Keystore. */
final class Vault {
    private static final String KEY = "bonzi_mail", CIPHER = "AES/GCM/NoPadding";

    private Vault() {}

    private static java.security.Key key() throws GeneralSecurityException, java.io.IOException {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEY)) return ks.getKey(KEY, null);
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }

    static boolean save(Context c, Mail.Account a) {
        try {
            Cipher e = Cipher.getInstance(CIPHER);
            e.init(Cipher.ENCRYPT_MODE, key());
            byte[] secret = e.doFinal(a.password.getBytes(StandardCharsets.UTF_8));
            Skin.prefs(c).edit().putString("mail_user", a.user).putString("mail_pop", a.pop).putString("mail_smtp", a.smtp)
                    .putInt("mail_pop_port", a.popPort).putInt("mail_smtp_port", a.smtpPort)
                    .putString("mail_secret", Mail.encode(e.getIV()) + ":" + Mail.encode(secret)).apply();
            return true;
        } catch (GeneralSecurityException | java.io.IOException e) {
            return false;
        }
    }

    /** Conta salva, ou null se não houver (ou se a chave não existir mais, como depois de trocar de aparelho). */
    static Mail.Account load(Context c) {
        SharedPreferences p = Skin.prefs(c);
        String[] secret = p.getString("mail_secret", "").split(":");
        if (secret.length != 2) return null;
        try {
            Cipher d = Cipher.getInstance(CIPHER);
            d.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Mail.decode(secret[0])));
            Mail.Account a = new Mail.Account();
            a.password = new String(d.doFinal(Mail.decode(secret[1])), StandardCharsets.UTF_8);
            a.user = p.getString("mail_user", "");
            a.pop = p.getString("mail_pop", "");
            a.smtp = p.getString("mail_smtp", "");
            a.popPort = p.getInt("mail_pop_port", 995);
            a.smtpPort = p.getInt("mail_smtp_port", 465);
            return a;
        } catch (GeneralSecurityException | java.io.IOException e) {
            return null;
        }
    }

    static void forget(Context c) { Skin.prefs(c).edit().remove("mail_secret").remove("mail_user").apply(); }
}
