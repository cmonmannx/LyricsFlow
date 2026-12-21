package dev.lyricsflow.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Bıçak modelleri: her biçim kod ile üretilir (profil eğrileri arasına gerilen yüzeyler), dosyadan okunmaz.
 * Bu sınıf bilerek Minecraft'a bağlı değildir; menüdeki küçük resimler aynı modelden çizilir.
 *
 * Model uzayı: +x bıçağın ucu, +y sırt, -y keskin ağız, z kalınlık. Sap (0,0) çevresindedir.
 * Dörtgen biçimi: renk, normal (3), dört köşe (4x3) = 16 float.
 */
public final class KnifeMesh {
    public static final String[] SHAPES = {"karambit", "butterfly", "bowie", "dagger", "stiletto", "tanto", "kunai", "cleaver"};
    public static final String[] FINISHES = {"steel", "emerald", "ruby", "pearl", "amethyst", "sunset", "ocean", "gold", "obsidian", "sakura"};
    public static final int STRIDE = 16;
    /** Parça görevleri: sabit gövde, kelebeğin dönen bıçağı, kelebeğin ikinci sapı. */
    public static final int BODY = 0;
    public static final int SWING = 1;
    public static final int SWING2 = 2;
    /** Kelebek bıçağının mil noktaları ve karambit halkasının merkezi. */
    public static final float PIVOT_X = 0.17F;
    public static final float PIVOT_Y = 0.021F;
    public static final float RING_X = -0.235F;
    public static final float RING_Y = -0.012F;

    public record Part(float[] quads, int role) {
    }

    /** Renkler: bıçağın dipten uca üç tonu, ağız parlaklığı, sap, sapın ikinci tonu, vurgu (pim, balçak). */
    private record Pal(int a, int b, int c, int edge, int handle, int handle2, int accent) {
    }

    private static final Pal[] PALS = {
        new Pal(0x9AA3AD, 0xC3CAD2, 0xE6EAEE, 0xFFFFFF, 0x26282D, 0x3A3D44, 0x8E96A1),
        new Pal(0x0A5C33, 0x1DB65A, 0x7DFFA3, 0xDCFFE7, 0x14181A, 0x1D2B24, 0x2BE07A),
        new Pal(0x560912, 0xBE1529, 0xFF5E63, 0xFFD6D6, 0x17171A, 0x2C1519, 0xE2263B),
        new Pal(0xDEDCE8, 0xF2F0F8, 0xFFFFFF, 0xFFFFFF, 0xEFEDF5, 0xD6D2E2, 0xD9B96B),
        new Pal(0x36126B, 0x8A3CFF, 0xD4A8FF, 0xF2E0FF, 0x18141F, 0x2B2139, 0xA85EFF),
        new Pal(0xFFC93E, 0xFF5C8A, 0x7A4DFF, 0xFFF1D2, 0x1B1B22, 0x2C2C38, 0xFF8B5D),
        new Pal(0x0A2868, 0x1D76E4, 0x61E4FF, 0xDEF9FF, 0x10161F, 0x1A2637, 0x39B7FF),
        new Pal(0xA06C16, 0xE4B63A, 0xFFE98C, 0xFFF9D4, 0x1C1712, 0x2E251A, 0xF3CA4D),
        new Pal(0x0D0D11, 0x1A1A21, 0x2B2B37, 0xB27EFF, 0x101014, 0x1B1B22, 0x7D4EFF),
        new Pal(0xFF86BC, 0xFFB3D7, 0xFFE2EF, 0xFFFFFF, 0xFFF1F6, 0xFFD3E4, 0xFF5CA0)
    };
    private static final Part[][][] CACHE = new Part[SHAPES.length][FINISHES.length][];

    private KnifeMesh() {
    }

    /** İki uç renk (menüdeki renk düğmeleri için). */
    public static int[] swatch(int finish) {
        Pal p = PALS[Math.floorMod(finish, PALS.length)];
        return new int[]{p.a, p.b, p.c, p.accent};
    }

    public static synchronized Part[] get(int shape, int finish) {
        shape = Math.floorMod(shape, SHAPES.length);
        finish = Math.floorMod(finish, FINISHES.length);
        Part[] out = CACHE[shape][finish];
        if (out == null) {
            Pal p = PALS[finish];
            out = switch (shape) {
                case 0 -> karambit(p);
                case 1 -> butterfly(p);
                case 2 -> bowie(p);
                case 3 -> dagger(p, false);
                case 4 -> dagger(p, true);
                case 5 -> tanto(p);
                case 6 -> kunai(p);
                default -> cleaver(p);
            };
            CACHE[shape][finish] = out;
        }

        return out;
    }

    // ---- biçimler ----

    private static Part[] bowie(Pal p) {
        B b = new B();
        int n = 18;
        float x0 = 0.15F;
        float len = 0.5F;
        float[][] spine = new float[n][];
        float[][] edge = new float[n][];
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1.0F);
            float x = x0 + len * t;
            float sy;
            if (t < 0.58F) {
                sy = 0.056F;
            } else {
                float s = (t - 0.58F) / 0.42F;
                sy = lerp(0.056F, 0.006F, s) - 0.013F * (float)Math.sin(Math.PI * s);
            }

            float ey;
            if (t < 0.45F) {
                ey = -0.056F - 0.006F * (float)Math.sin(Math.PI * t / 0.45F);
            } else {
                float s = (t - 0.45F) / 0.55F;
                ey = lerp(-0.056F, 0.006F, (float)Math.pow(s, 2.3));
            }

            spine[i] = new float[]{x, sy};
            edge[i] = new float[]{x, ey};
        }

        blade(b, p, spine, edge, 0.015F, true);
        // balçak
        b.box(0.118F, -0.092F, 0.152F, 0.074F, 0.034F, p.accent, 0.012F);
        // sap: parmak oyuklu
        int hn = 14;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float t = i / (hn - 1.0F);
            float x = lerp(-0.215F, 0.118F, t);
            top[i] = new float[]{x, 0.04F + 0.012F * (float)Math.sin(Math.PI * t)};
            bot[i] = new float[]{x, -0.045F - 0.012F * (float)Math.sin(Math.PI * t) + 0.007F * (float)Math.cos(Math.PI * 6.0 * t)};
        }

        grip(b, top, bot, 0.031F, (k, i) -> k == 1 ? p.handle2 : p.handle);
        // kabza başı ve pimler
        b.box(-0.245F, -0.058F, -0.213F, 0.05F, 0.033F, p.accent, 0.01F);
        b.disc(-0.13F, 0.0F, 0.012F, 0.034F, p.accent);
        b.disc(-0.03F, 0.0F, 0.012F, 0.034F, p.accent);
        b.disc(0.06F, 0.0F, 0.012F, 0.034F, p.accent);
        return new Part[]{b.part(BODY)};
    }

    private static Part[] tanto(Pal p) {
        B b = new B();
        float x0 = 0.125F;
        float len = 0.5F;
        float[] ts = {0.0F, 0.12F, 0.25F, 0.4F, 0.55F, 0.68F, 0.78F, 0.84F, 0.9F, 0.95F, 1.0F};
        float[][] spine = new float[ts.length][];
        float[][] edge = new float[ts.length][];
        for (int i = 0; i < ts.length; i++) {
            float t = ts[i];
            float x = x0 + len * t;
            float sy = 0.043F - 0.012F * t * t;
            float ey = t <= 0.78F ? -0.043F + 0.004F * t : lerp(-0.04F, sy, (t - 0.78F) / 0.22F);
            spine[i] = new float[]{x, sy};
            edge[i] = new float[]{x, ey};
        }

        blade(b, p, spine, edge, 0.014F, true);
        b.box(0.1F, -0.066F, 0.125F, 0.066F, 0.04F, p.accent, 0.012F);
        // sargılı sap
        int hn = 13;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float t = i / (hn - 1.0F);
            float x = lerp(-0.25F, 0.1F, t);
            float w = 0.036F + 0.004F * (float)Math.sin(Math.PI * t);
            top[i] = new float[]{x, w + 0.006F * (1.0F - t)};
            bot[i] = new float[]{x, -w + 0.006F * (1.0F - t)};
        }

        grip(b, top, bot, 0.029F, (k, i) -> (i + k) % 2 == 0 ? p.handle : p.handle2);
        b.box(-0.272F, -0.036F, -0.25F, 0.048F, 0.031F, p.accent, 0.008F);
        return new Part[]{b.part(BODY)};
    }

    /** Çift ağızlı hançer; uzun olanı ince ve sivri. */
    private static Part[] dagger(Pal p, boolean slim) {
        B b = new B();
        int n = 16;
        float x0 = slim ? 0.105F : 0.12F;
        float len = slim ? 0.66F : 0.47F;
        float half = slim ? 0.031F : 0.054F;
        float[][] up = new float[n][];
        float[][] mid = new float[n][];
        float[][] dn = new float[n][];
        float[][] u2 = new float[n][];
        float[][] d2 = new float[n][];
        float[] thick = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1.0F);
            float x = x0 + len * t;
            float w = slim
                ? half * (float)Math.pow(1.0F - t, 0.75)
                : half * (float)Math.pow(1.0F - t, 0.6) * (0.86F + 0.14F * (float)Math.sin(Math.PI * Math.min(1.0F, t * 1.6F)));
            up[i] = new float[]{x, w};
            u2[i] = new float[]{x, w * 0.16F};
            mid[i] = new float[]{x, 0.0F};
            d2[i] = new float[]{x, -w * 0.16F};
            dn[i] = new float[]{x, -w};
            thick[i] = (slim ? 0.017F : 0.019F) * (1.0F - 0.55F * t * t);
        }

        float[][][] rails = {up, u2, mid, d2, dn};
        float[][] h = new float[5][n];
        for (int i = 0; i < n; i++) {
            h[1][i] = thick[i] * 0.86F;
            h[2][i] = thick[i];
            h[3][i] = thick[i] * 0.86F;
        }

        b.loft(rails, h, (k, i) -> {
            float t = i / (n - 2.0F);
            int base = grad(p, t);
            return k == 1 || k == 2 ? mix(base, p.accent, 0.35F) : k == 0 ? mix(base, p.edge, 0.22F) : mix(base, 0x000000, 0.12F);
        }, false);
        // balçak: uçları hafif öne kıvrık
        float gw = slim ? 0.07F : 0.105F;
        b.box(x0 - 0.03F, -gw, x0, gw, 0.03F, p.accent, 0.012F);
        b.box(x0 - 0.012F, gw - 0.022F, x0 + 0.02F, gw + 0.004F, 0.024F, p.accent, 0.008F);
        b.box(x0 - 0.012F, -gw - 0.004F, x0 + 0.02F, -gw + 0.022F, 0.024F, p.accent, 0.008F);
        // sap ve topuz
        int hn = 11;
        float hx0 = slim ? -0.2F : -0.19F;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float t = i / (hn - 1.0F);
            float x = lerp(hx0, x0 - 0.03F, t);
            float w = (slim ? 0.026F : 0.031F) + 0.008F * (float)Math.sin(Math.PI * t);
            top[i] = new float[]{x, w};
            bot[i] = new float[]{x, -w};
        }

        grip(b, top, bot, slim ? 0.026F : 0.03F, (k, i) -> i % 2 == 0 ? p.handle : p.handle2);
        b.disc(hx0 - 0.026F, 0.0F, slim ? 0.033F : 0.04F, 0.03F, p.accent);
        b.disc(hx0 - 0.026F, 0.0F, slim ? 0.014F : 0.018F, 0.035F, mix(p.b, p.c, 0.5F));
        return new Part[]{b.part(BODY)};
    }

    private static Part[] kunai(Pal p) {
        B b = new B();
        float x0 = 0.07F;
        float len = 0.47F;
        float[] ts = {0.0F, 0.08F, 0.18F, 0.3F, 0.42F, 0.55F, 0.68F, 0.8F, 0.9F, 1.0F};
        int n = ts.length;
        float[][] up = new float[n][];
        float[][] mid = new float[n][];
        float[][] dn = new float[n][];
        float[][] h = new float[3][n];
        for (int i = 0; i < n; i++) {
            float t = ts[i];
            float w = t < 0.3F ? lerp(0.022F, 0.074F, (float)Math.sin(Math.PI / 2.0 * t / 0.3F)) : 0.074F * (1.0F - (float)Math.pow((t - 0.3F) / 0.7F, 1.25));
            float x = x0 + len * t;
            up[i] = new float[]{x, w};
            mid[i] = new float[]{x, 0.0F};
            dn[i] = new float[]{x, -w};
            h[1][i] = 0.02F * (1.0F - 0.6F * t);
        }

        b.loft(new float[][][]{up, mid, dn}, h, (k, i) -> {
            int base = grad(p, i / (n - 2.0F));
            return k == 0 ? mix(base, p.edge, 0.18F) : mix(base, 0x000000, 0.14F);
        }, false);
        // sargılı ince sap
        int hn = 12;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float x = lerp(-0.2F, x0, i / (hn - 1.0F));
            top[i] = new float[]{x, 0.02F};
            bot[i] = new float[]{x, -0.02F};
        }

        grip(b, top, bot, 0.02F, (k, i) -> i % 2 == 0 ? p.handle : p.accent);
        b.ring(-0.262F, 0.0F, 0.064F, 0.038F, 0.016F, p.accent, 24);
        return new Part[]{b.part(BODY)};
    }

    private static Part[] cleaver(Pal p) {
        B b = new B();
        float x0 = 0.13F;
        float len = 0.44F;
        float[] ts = {0.0F, 0.05F, 0.2F, 0.4F, 0.6F, 0.8F, 0.92F, 0.97F, 1.0F};
        int n = ts.length;
        float[][] spine = new float[n][];
        float[][] edge = new float[n][];
        for (int i = 0; i < n; i++) {
            float t = ts[i];
            float x = x0 + len * t;
            float sy = t > 0.92F ? lerp(0.078F, 0.05F, (t - 0.92F) / 0.08F) : 0.078F;
            float ey = t < 0.05F ? lerp(-0.03F, -0.11F, t / 0.05F) : -0.11F - 0.012F * (float)Math.sin(Math.PI * (t - 0.05F) / 0.95F);
            if (t > 0.97F) {
                ey = lerp(ey, -0.095F, (t - 0.97F) / 0.03F);
            }

            spine[i] = new float[]{x, sy};
            edge[i] = new float[]{x, ey};
        }

        // geniş bıçak ucunda sivrilmez: düz biter
        blade(b, p, spine, edge, 0.016F, false);
        b.disc(x0 + len - 0.05F, 0.035F, 0.02F, 0.018F, p.handle);
        int hn = 10;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float t = i / (hn - 1.0F);
            float x = lerp(-0.24F, x0, t);
            top[i] = new float[]{x, 0.062F - 0.012F * (1.0F - t)};
            bot[i] = new float[]{x, -0.012F - 0.014F * (float)Math.sin(Math.PI * t) - 0.012F * (1.0F - t)};
        }

        grip(b, top, bot, 0.032F, (k, i) -> k == 1 ? p.handle2 : p.handle);
        b.disc(-0.16F, 0.02F, 0.012F, 0.035F, p.accent);
        b.disc(-0.04F, 0.022F, 0.012F, 0.035F, p.accent);
        b.disc(0.07F, 0.024F, 0.012F, 0.035F, p.accent);
        return new Part[]{b.part(BODY)};
    }

    private static Part[] karambit(Pal p) {
        B b = new B();
        // bıçak: aşağı doğru kıvrılan pençe; iç (içbükey) taraf keskin
        int n = 20;
        float bx = 0.1F;
        float by = 0.012F;
        float r = 0.245F;
        float sweep = (float)Math.toRadians(98.0);
        float[][] spine = new float[n][];
        float[][] edge = new float[n][];
        for (int i = 0; i < n; i++) {
            float s = i / (n - 1.0F);
            float a = sweep * s;
            float cx = bx + r * (float)Math.sin(a);
            float cy = by - r * (1.0F - (float)Math.cos(a));
            float nx = (float)Math.sin(a);
            float ny = (float)Math.cos(a);
            float w = 0.058F * (1.0F - (float)Math.pow(s, 1.7)) * (0.9F + 0.2F * (float)Math.sin(Math.PI * Math.min(1.0F, s * 2.2F)));
            spine[i] = new float[]{cx + nx * w, cy + ny * w};
            edge[i] = new float[]{cx - nx * w, cy - ny * w};
        }

        blade(b, p, spine, edge, 0.015F, true);
        // sap: hafif kavisli, parmak oyuklu
        int hn = 14;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float t = i / (hn - 1.0F);
            float x = lerp(-0.185F, bx + 0.012F, t);
            float arch = 0.03F * (float)Math.sin(Math.PI * t) - 0.012F * (1.0F - t);
            float w = lerp(0.04F, 0.057F, t);
            top[i] = new float[]{x, arch + w};
            bot[i] = new float[]{x, arch - w + 0.008F * (float)Math.cos(Math.PI * 5.0 * t)};
        }

        grip(b, top, bot, 0.03F, (k, i) -> k == 1 ? p.handle2 : p.handle);
        b.disc(-0.12F, 0.012F, 0.011F, 0.033F, p.accent);
        b.disc(-0.02F, 0.03F, 0.011F, 0.033F, p.accent);
        b.disc(0.065F, 0.02F, 0.011F, 0.033F, p.accent);
        // parmak halkası
        b.ring(RING_X, RING_Y, 0.07F, 0.042F, 0.024F, p.accent, 28);
        return new Part[]{b.part(BODY)};
    }

    private static Part[] butterfly(Pal p) {
        // tutulan sap (sabit)
        B a = new B();
        bar(a, p, PIVOT_Y);
        // bıçak: üst mil çevresinde döner
        B bl = new B();
        int n = 16;
        float x0 = PIVOT_X - 0.035F;
        float len = 0.5F;
        float[][] spine = new float[n][];
        float[][] edge = new float[n][];
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1.0F);
            float x = x0 + len * t;
            float sy = t < 0.62F ? 0.04F : lerp(0.04F, -0.004F, (float)Math.pow((t - 0.62F) / 0.38F, 1.5));
            float ey = t < 0.1F ? lerp(-0.03F, -0.04F, t / 0.1F) : t < 0.7F ? -0.04F : lerp(-0.04F, -0.004F, (float)Math.pow((t - 0.7F) / 0.3F, 2.0));
            spine[i] = new float[]{x, sy};
            edge[i] = new float[]{x, ey};
        }

        blade(bl, p, spine, edge, 0.0105F, true);
        bl.disc(PIVOT_X, PIVOT_Y, 0.013F, 0.03F, p.accent);
        bl.disc(PIVOT_X, -PIVOT_Y, 0.013F, 0.03F, p.accent);
        // ikinci sap: alt mil çevresinde döner
        B c = new B();
        bar(c, p, -PIVOT_Y);
        return new Part[]{a.part(BODY), bl.part(SWING), c.part(SWING2)};
    }

    /** Kelebek sapı: mil noktasından geriye uzanan delikli çubuk. */
    private static void bar(B b, Pal p, float cy) {
        int hn = 12;
        float[][] top = new float[hn][];
        float[][] bot = new float[hn][];
        for (int i = 0; i < hn; i++) {
            float t = i / (hn - 1.0F);
            float x = lerp(-0.345F, PIVOT_X + 0.022F, t);
            float w = 0.0195F - 0.0035F * (float)Math.sin(Math.PI * t);
            top[i] = new float[]{x, cy + w};
            bot[i] = new float[]{x, cy - w};
        }

        grip(b, top, bot, 0.026F, (k, i) -> k == 1 ? p.handle2 : p.handle);
        for (int i = 0; i < 5; i++) {
            b.disc(-0.27F + i * 0.085F, cy, 0.0095F, 0.0275F, mix(p.accent, 0x000000, i % 2 == 0 ? 0.0F : 0.55F));
        }
    }

    // ---- ortak parçalar ----

    /** Tek ağızlı bıçak: sırt pahı, düz yüzey, ince süs çizgisi, bileme yüzeyi. */
    private static void blade(B b, Pal p, float[][] spine, float[][] edge, float thick, boolean pointed) {
        int n = spine.length;
        float[] f = {0.0F, 0.09F, 0.3F, 0.37F, 0.6F, 1.0F};
        float[] hh = {0.5F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F};
        float[][][] rails = new float[f.length][n][];
        float[][] h = new float[f.length][n];
        for (int k = 0; k < f.length; k++) {
            for (int i = 0; i < n; i++) {
                float t = i / (n - 1.0F);
                rails[k][i] = new float[]{lerp(spine[i][0], edge[i][0], f[k]), lerp(spine[i][1], edge[i][1], f[k])};
                h[k][i] = thick * hh[k] * (pointed ? 1.0F - 0.6F * t * t * t : 1.0F);
            }
        }

        b.loft(rails, h, (k, i) -> {
            int base = grad(p, i / (n - 2.0F));
            return switch (k) {
                case 0 -> mix(base, 0xFFFFFF, 0.18F);
                case 2 -> mix(base, p.accent, 0.55F);
                case 4 -> mix(base, p.edge, 0.45F);
                default -> base;
            };
        }, false);
    }

    /** Sap: kenarları pahlı, üç şeritli gövde. */
    private static void grip(B b, float[][] top, float[][] bot, float thick, Col col) {
        int n = top.length;
        float[] f = {0.0F, 0.22F, 0.78F, 1.0F};
        float[] hh = {0.55F, 1.0F, 1.0F, 0.55F};
        float[][][] rails = new float[4][n][];
        float[][] h = new float[4][n];
        for (int k = 0; k < 4; k++) {
            for (int i = 0; i < n; i++) {
                rails[k][i] = new float[]{lerp(top[i][0], bot[i][0], f[k]), lerp(top[i][1], bot[i][1], f[k])};
                h[k][i] = thick * hh[k];
            }
        }

        b.loft(rails, h, col, false);
    }

    private static int grad(Pal p, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        return t < 0.5F ? mix(p.a, p.b, t * 2.0F) : mix(p.b, p.c, (t - 0.5F) * 2.0F);
    }

    static int mix(int a, int b, float t) {
        int r = Math.round(lerp(a >> 16 & 0xFF, b >> 16 & 0xFF, t));
        int g = Math.round(lerp(a >> 8 & 0xFF, b >> 8 & 0xFF, t));
        int bl = Math.round(lerp(a & 0xFF, b & 0xFF, t));
        return r << 16 | g << 8 | bl;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private interface Col {
        int at(int strip, int segment);
    }

    /** Dörtgen biriktirici. */
    private static final class B {
        private final List<float[]> quads = new ArrayList<>();

        Part part(int role) {
            float[] out = new float[this.quads.size() * STRIDE];
            for (int i = 0; i < this.quads.size(); i++) {
                System.arraycopy(this.quads.get(i), 0, out, i * STRIDE, STRIDE);
            }

            return new Part(out, role);
        }

        /** Köşeleri sırayla verilen dörtgen; normal, verilen dış yöne bakacak şekilde çevrilir. */
        void quad(float[] a, float[] b, float[] c, float[] d, int col, float hx, float hy, float hz) {
            float ux = c[0] - a[0];
            float uy = c[1] - a[1];
            float uz = c[2] - a[2];
            float vx = d[0] - b[0];
            float vy = d[1] - b[1];
            float vz = d[2] - b[2];
            float nx = uy * vz - uz * vy;
            float ny = uz * vx - ux * vz;
            float nz = ux * vy - uy * vx;
            float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1.0E-9F) {
                return;
            }

            nx /= len;
            ny /= len;
            nz /= len;
            if (nx * hx + ny * hy + nz * hz < 0.0F) {
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }

            float[] q = new float[STRIDE];
            q[0] = Float.intBitsToFloat(col & 0xFFFFFF);
            q[1] = nx;
            q[2] = ny;
            q[3] = nz;
            float[][] v = {a, b, c, d};
            for (int k = 0; k < 4; k++) {
                q[4 + k * 3] = v[k][0];
                q[5 + k * 3] = v[k][1];
                q[6 + k * 3] = v[k][2];
            }

            this.quads.add(q);
        }

        private static float[] p3(float[] xy, float z) {
            return new float[]{xy[0], xy[1], z};
        }

        /**
         * Raylar arasına yüzey gerer. rails[k][i] = {x, y}; half[k][i] o noktadaki yarı kalınlık.
         * Kapalı ise (halka) son nokta ilkine bağlanır; değilse iki uç kapatılır.
         */
        void loft(float[][][] rails, float[][] half, Col col, boolean closed) {
            int m = rails.length;
            int n = rails[0].length;
            int segs = closed ? n : n - 1;
            for (int k = 0; k < m - 1; k++) {
                for (int i = 0; i < segs; i++) {
                    int j = (i + 1) % n;
                    int c = col.at(k, i);
                    for (int side = 1; side >= -1; side -= 2) {
                        this.quad(
                            p3(rails[k][i], side * half[k][i]),
                            p3(rails[k][j], side * half[k][j]),
                            p3(rails[k + 1][j], side * half[k + 1][j]),
                            p3(rails[k + 1][i], side * half[k + 1][i]),
                            c,
                            0.0F,
                            0.0F,
                            side
                        );
                    }
                }
            }

            // kenar yüzleri (kalınlığı sıfır olmayan ilk ve son ray)
            for (int e = 0; e < 2; e++) {
                int k = e == 0 ? 0 : m - 1;
                int in = e == 0 ? 1 : m - 2;
                int ck = e == 0 ? 0 : m - 2;
                for (int i = 0; i < segs; i++) {
                    int j = (i + 1) % n;
                    if (half[k][i] > 1.0E-5F || half[k][j] > 1.0E-5F) {
                        this.quad(
                            p3(rails[k][i], half[k][i]),
                            p3(rails[k][j], half[k][j]),
                            p3(rails[k][j], -half[k][j]),
                            p3(rails[k][i], -half[k][i]),
                            col.at(ck, i),
                            rails[k][i][0] - rails[in][i][0] + rails[k][j][0] - rails[in][j][0],
                            rails[k][i][1] - rails[in][i][1] + rails[k][j][1] - rails[in][j][1],
                            0.0F
                        );
                    }
                }
            }

            if (!closed) {
                this.cap(rails, half, col, 0, 1);
                this.cap(rails, half, col, n - 1, n - 2);
            }
        }

        private void cap(float[][][] rails, float[][] half, Col col, int i, int inner) {
            int m = rails.length;
            float hx = 0.0F;
            float hy = 0.0F;
            for (int k = 0; k < m; k++) {
                hx += rails[k][i][0] - rails[k][inner][0];
                hy += rails[k][i][1] - rails[k][inner][1];
            }

            int seg = Math.max(0, Math.min(rails[0].length - 2, Math.min(i, inner)));
            for (int k = 0; k < m - 1; k++) {
                this.quad(
                    p3(rails[k][i], half[k][i]),
                    p3(rails[k + 1][i], half[k + 1][i]),
                    p3(rails[k + 1][i], -half[k + 1][i]),
                    p3(rails[k][i], -half[k][i]),
                    col.at(k, seg),
                    hx,
                    hy,
                    0.0F
                );
            }
        }

        /** Kenarları pahlı kutu (xy düzleminde dikdörtgen, z yönünde kalınlık). */
        void box(float x0, float y0, float x1, float y1, float halfZ, int col, float bevel) {
            float bv = Math.min(bevel, Math.min(x1 - x0, y1 - y0) * 0.45F);
            float[][] top = {{x0, y1}, {x1, y1}};
            float[][] t2 = {{x0, y1 - bv}, {x1, y1 - bv}};
            float[][] b2 = {{x0, y0 + bv}, {x1, y0 + bv}};
            float[][] bot = {{x0, y0}, {x1, y0}};
            float[][] h = {{halfZ * 0.6F, halfZ * 0.6F}, {halfZ, halfZ}, {halfZ, halfZ}, {halfZ * 0.6F, halfZ * 0.6F}};
            this.loft(new float[][][]{top, t2, b2, bot}, h, (k, i) -> k == 1 ? col : mix(col, 0xFFFFFF, 0.12F), false);
        }

        /** Yassı silindir (pim, topuz): z ekseni boyunca. */
        void disc(float cx, float cy, float r, float halfZ, int col) {
            this.ring(cx, cy, r, 0.0F, halfZ, col, 14);
        }

        /** Halka; iç yarıçap 0 ise dolu disk. */
        void ring(float cx, float cy, float outer, float inner, float halfZ, int col, int steps) {
            boolean solid = inner <= 1.0E-5F;
            float bevel = Math.min((outer - inner) * 0.3F, halfZ * 0.6F);
            float[] radii = solid ? new float[]{outer, outer - bevel, 0.0F} : new float[]{outer, outer - bevel, inner + bevel, inner};
            float[] hh = solid ? new float[]{0.6F, 1.0F, 1.0F} : new float[]{0.6F, 1.0F, 1.0F, 0.6F};
            float[][][] rails = new float[radii.length][steps][];
            float[][] h = new float[radii.length][steps];
            for (int k = 0; k < radii.length; k++) {
                for (int i = 0; i < steps; i++) {
                    double a = Math.PI * 2.0 * i / steps;
                    rails[k][i] = new float[]{cx + radii[k] * (float)Math.cos(a), cy + radii[k] * (float)Math.sin(a)};
                    h[k][i] = halfZ * hh[k];
                }
            }

            int light = mix(col, 0xFFFFFF, 0.16F);
            this.loft(rails, h, (k, i) -> k == 1 ? col : light, true);
        }
    }
}
