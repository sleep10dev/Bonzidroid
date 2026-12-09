package com.bonzibuddy.app;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Leitor do personagem original do Microsoft Agent (.acs): quadros, animações, bocas e sons. */
public final class AcsFile {
    public static final class Layer {
        public int image, x, y;
    }

    /** Boca da fala: tipo 0 (fechada) a 6; replace troca a camada de cima do quadro. */
    public static final class Mouth {
        public int type, image, x, y;
        public boolean replace;
    }

    public static final class Frame {
        public Layer[] layers;
        public Mouth[] mouths;
        public int sound, millis, exit;
        public int[] branchTo, branchChance;
    }

    public static final class Anim {
        public String back;
        public Frame[] frames;
    }

    public final int width, height;
    public final Map<String, Anim> anims = new LinkedHashMap<>();
    private final byte[] data;
    private final int transparent;
    private final int[] palette, images, soundAt, soundSize;
    private int pos;

    public AcsFile(byte[] data) {
        this.data = data;
        if (u32() != 0xABCDABC3) throw new IllegalArgumentException("não é um personagem .acs");
        int charAt = u32();
        u32();
        int animAt = u32();
        u32();
        int imageAt = u32();
        u32();
        int soundTable = u32();

        pos = charAt + 4 + 8 + 16;
        width = u16();
        height = u16();
        transparent = u8();
        int flags = u32();
        pos += 4;
        if ((flags & 0x20) != 0) {
            pos += 32 + 6;
            if (u8() != 0) {
                u16();
                str();
                pos += 4;
                str();
            }
        }
        if ((flags & 0x200) != 0) {
            pos += 2 + 12;
            str();
            pos += 10;
        }
        palette = new int[256];
        int colors = u32();
        for (int i = 0; i < colors && i < 256; i++) palette[i] = 0xFF000000 | (u32() & 0xFFFFFF);
        palette[transparent] = 0;

        pos = imageAt;
        images = new int[u32()];
        for (int i = 0; i < images.length; i++) {
            images[i] = u32();
            pos += 8;
        }
        pos = soundTable;
        int sounds = u32();
        soundAt = new int[sounds];
        soundSize = new int[sounds];
        for (int i = 0; i < sounds; i++) {
            soundAt[i] = u32();
            soundSize[i] = u32();
            pos += 4;
        }
        pos = animAt;
        int n = u32();
        for (int i = 0; i < n; i++) {
            String name = str();
            int at = u32();
            u32();
            int keep = pos;
            pos = at;
            anims.put(name, anim());
            pos = keep;
        }
    }

    private Anim anim() {
        Anim a = new Anim();
        str();
        u8();
        a.back = str();
        a.frames = new Frame[u16()];
        for (int i = 0; i < a.frames.length; i++) {
            Frame f = a.frames[i] = new Frame();
            f.layers = new Layer[u16()];
            for (int k = 0; k < f.layers.length; k++) {
                Layer l = f.layers[k] = new Layer();
                l.image = u32();
                l.x = (short) u16();
                l.y = (short) u16();
            }
            f.sound = (short) u16();
            f.millis = u16() * 10;
            f.exit = (short) u16();
            int b = u8();
            f.branchTo = new int[b];
            f.branchChance = new int[b];
            for (int k = 0; k < b; k++) {
                f.branchTo[k] = u16();
                f.branchChance[k] = u16();
            }
            f.mouths = new Mouth[u8()];
            for (int k = 0; k < f.mouths.length; k++) {
                Mouth m = f.mouths[k] = new Mouth();
                m.type = u8();
                m.replace = u8() != 0;
                m.image = u16();
                u8();
                boolean region = u8() != 0;
                m.x = (short) u16();
                m.y = (short) u16();
                pos += 4;
                if (region) pos += u32();
            }
        }
        return a;
    }

    /** Desenha o quadro (ARGB) em out, de width x height; mouth = -1 mostra a boca normal. */
    public void render(Frame f, int mouth, int[] out) {
        Arrays.fill(out, 0);
        Mouth m = null;
        if (mouth >= 0) for (Mouth x : f.mouths) if (x.type == mouth) m = x;
        for (int i = f.layers.length - 1; i >= 0; i--) {
            if (i == 0 && m != null && m.replace) continue;
            draw(f.layers[i].image, f.layers[i].x, f.layers[i].y, out);
        }
        if (m != null) draw(m.image, m.x, m.y, out);
    }

    private void draw(int image, int x0, int y0, int[] out) {
        if (image < 0 || image >= images.length) return;
        pos = images[image] + 1;
        int w = u16(), h = u16();
        boolean packed = u8() != 0;
        int size = u32(), stride = (w + 3) / 4 * 4;
        byte[] raw = packed ? unpack(data, pos, size, stride * h) : Arrays.copyOfRange(data, pos, pos + size);
        for (int y = Math.max(0, -y0); y < h && y + y0 < height; y++) {
            int from = (h - 1 - y) * stride, to = (y + y0) * width + x0;
            for (int x = Math.max(0, -x0); x < w && x + x0 < width; x++) {
                int c = palette[raw[from + x] & 255];
                if (c != 0) out[to + x] = c;
            }
        }
    }

    /** Som WAV do quadro, ou null. */
    public byte[] sound(int i) {
        if (i < 0 || i >= soundAt.length) return null;
        return Arrays.copyOfRange(data, soundAt[i], soundAt[i] + soundSize[i]);
    }

    static byte[] unpack(byte[] in, int at, int len, int size) {
        byte[] out = new byte[size];
        Bits b = new Bits(in, at + 1, at + len);
        int n = 0;
        while (n < size) {
            if (b.get(1) == 0) {
                out[n++] = (byte) b.get(8);
                continue;
            }
            int count = 2, back;
            if (b.get(1) == 0) back = b.get(6) + 1;
            else if (b.get(1) == 0) back = b.get(9) + 65;
            else if (b.get(1) == 0) back = b.get(12) + 577;
            else {
                back = b.get(20);
                if (back == 0xFFFFF) break;
                back += 4673;
                count = 3;
            }
            int run = 0;
            while (run < 12 && b.get(1) == 1) run++;
            count += (1 << run) - 1 + b.get(run);
            if (back > n) throw new IllegalArgumentException("imagem corrompida");
            for (int i = 0; i < count && n < size; i++, n++) out[n] = out[n - back];
        }
        return out;
    }

    private static final class Bits {
        private final byte[] d;
        private final int end;
        private int at, have;
        private long acc;

        Bits(byte[] d, int at, int end) {
            this.d = d;
            this.at = at;
            this.end = end;
        }

        int get(int n) {
            while (have < n) {
                acc |= (at < end ? d[at] & 255L : 255L) << have;
                at++;
                have += 8;
            }
            int v = (int) (acc & ((1L << n) - 1));
            acc >>>= n;
            have -= n;
            return v;
        }
    }

    private int u8() { return data[pos++] & 255; }

    private int u16() { return u8() | u8() << 8; }

    private int u32() {
        int v = ByteBuffer.wrap(data, pos, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
        pos += 4;
        return v;
    }

    private String str() {
        int n = u32();
        if (n == 0) return "";
        String s = new String(data, pos, n * 2, StandardCharsets.UTF_16LE);
        pos += n * 2 + 2;
        return s;
    }
}
