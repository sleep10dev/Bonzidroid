package com.bonzibuddy.app;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Aparência escolhida pelo usuário: personagem, skin da janela e fundo.
 * O original usava ActiveSkin.ocx com skins embutidas (não recuperáveis) e três fundos (Bg1..Bg3);
 * aqui as skins são desenhadas por código a partir destas cores.
 */
public final class Skin {
    public static final String[] CHARACTERS = {"Bonzi", "Peedy", "Merlin"};
    public static final String[] NAMES = {"Selva (BonziWORLD)", "Praia", "Ruínas", "Windows clássico"};
    public static final String[] SCENES = {"Selva", "Praia", "Ruínas", "Área de trabalho"};

    public static final Skin[] ALL = {
            // moldura, título de/até, placa, texto da placa, barra, texto da barra, painel, rótulo
            new Skin(Art.wood(0xFFA8672C), Art.foliage(0xFF3F9A35), Art.canopy(0xFF3E9A35, 0xFF9AD6FF, 0xFFFFFFFF),
                    0xFFD4D0C8, 0xFF0A246A, 0xFFA6CAF0, 0xFFFFE92E, 0xFFFFE92E, 0xFFFFFFCC, 0xFF1E6B1A, 0xFF1A4A16),
            new Skin(Art.wood(0xFFC99A5B), Art.sand(), Art.canopy(0xFF58A848, 0xFF57C3E0, 0xFFE9FBFF),
                    0xFFF0E2BC, 0xFF0B7A8C, 0xFF7FDCE0, 0xFFFFF7C8, 0xFF6B4A14, 0xFFFFF8E0, 0xFF0B6B78, 0xFF0B4A55),
            new Skin(Art.stone(0xFF8E8A7C), Art.foliage(0xFF6B7F3A), Art.canopy(0xFF6E8F3C, 0xFFF3C98A, 0xFFFFF3D6),
                    0xFFC8C2B0, 0xFF4A4436, 0xFFA89F84, 0xFFFFF2B8, 0xFFFFF2B8, 0xFFF3EDD8, 0xFF5A4A1E, 0xFF4A3A14),
            new Skin(Art.bevel(0xFFC0C0C0), Art.bevel(0xFFC0C0C0), Art.bevel(0xFFC0C0C0),
                    0xFFC0C0C0, 0xFF000080, 0xFF1084D0, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF000080, 0xFF000080),
    };

    public final Art.Painter plank, bar, header;
    public final int frame, titleFrom, titleTo, plankText, barText, panel, label, slogan;

    private Skin(Art.Painter plank, Art.Painter bar, Art.Painter header, int frame, int titleFrom, int titleTo,
                 int plankText, int barText, int panel, int label, int slogan) {
        this.plank = plank;
        this.bar = bar;
        this.header = header;
        this.frame = frame;
        this.titleFrom = titleFrom;
        this.titleTo = titleTo;
        this.plankText = plankText;
        this.barText = barText;
        this.panel = panel;
        this.label = label;
        this.slogan = slogan;
    }

    // ---- Persistência ---------------------------------------------------------------------

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("bonzi", Context.MODE_PRIVATE);
    }

    private static int get(Context c, String key, int count) {
        int v = prefs(c).getInt(key, 0);
        return v >= 0 && v < count ? v : 0;
    }

    public static int character(Context c) { return get(c, "character", CHARACTERS.length); }
    public static int skin(Context c) { return get(c, "skin", ALL.length); }
    public static int scene(Context c) { return get(c, "scene", SCENES.length); }
    public static Skin current(Context c) { return ALL[skin(c)]; }

    public static void save(Context c, int character, int skin, int scene) {
        prefs(c).edit().putInt("character", character).putInt("skin", skin).putInt("scene", scene).apply();
    }
}
