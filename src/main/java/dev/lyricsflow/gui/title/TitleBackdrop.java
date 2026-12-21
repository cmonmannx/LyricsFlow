package dev.lyricsflow.gui.title;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.util.Col;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Ana menünün arka planı: uzay. Renkli bulutsu, yıldızlar ve halkalı bir gezegen. Resim pencere boyutunda bir kez (arka planda) üretilir;
 * yıldız parıltısı ve kayan yıldızlar her karede üstüne çizilir.
 */
public final class TitleBackdrop {
    /** Ana menünün kendi arka planı. */
    static final TitleBackdrop TITLE = new TitleBackdrop("title_backdrop");
    /** Ana menüden açılan diğer ekranların (ayarlar, dünya seçimi...) arka planı. */
    public static final TitleBackdrop MENUS = new TitleBackdrop("menus_backdrop");
    private final Identifier[] ids = new Identifier[2];
    private final DynamicTexture[] textures = new DynamicTexture[2];
    private final int[] texW = new int[2];
    private final int[] texH = new int[2];
    private int slot;
    private long fadeAt;
    private String key = "";
    private CompletableFuture<int[]> pending;
    private String pendingKey = "";
    private int pendingW;
    private int pendingH;
    private final float[][] twinkle = new float[26][];

    private TitleBackdrop(String name) {
        this.ids[0] = LyricsFlow.id(name + "_a");
        this.ids[1] = LyricsFlow.id(name + "_b");
        Random r = new Random(7L);
        for (int i = 0; i < this.twinkle.length; i++) {
            this.twinkle[i] = new float[]{r.nextFloat(), r.nextFloat() * 0.8F, 0.6F + r.nextFloat() * 1.6F, r.nextFloat() * 6.28F, 0.5F + r.nextFloat() * 0.9F};
        }
    }

    public void render(GuiGraphics g, int width, int height, float horizonY, float sunX, float t, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        int pw = Math.max(64, Math.min(2560, mc.getWindow().getWidth()));
        int ph = Math.max(36, Math.round(pw * (float)height / Math.max(1, width)));
        BackdropTheme th = theme();
        String k = th.key() + ":" + pw + "x" + ph;
        if (!k.equals(this.key) && !k.equals(this.pendingKey)) {
            this.pendingKey = k;
            this.pendingW = pw;
            this.pendingH = ph;
            int fw = pw;
            int fh = ph;
            this.pending = CompletableFuture.supplyAsync(() -> paint(th, fw, fh));
        }

        if (this.pending != null && this.pending.isDone()) {
            try {
                int[] px = this.pending.join();
                this.upload(px, this.pendingW, this.pendingH);
                this.key = this.pendingKey;
            } catch (Throwable e) {
                LyricsFlow.LOG.warn("Ana menü arka planı üretilemedi", e);
                this.key = this.pendingKey;
            }

            this.pending = null;
        }

        float par = (mouseX / (float)Math.max(1, width) - 0.5F) * -6.0F;
        int cur = this.slot;
        int old = 1 - cur;
        float fade = TitleScene.clamp((System.nanoTime() - this.fadeAt) / 1.0E9F / 0.6F);
        if (this.textures[cur] != null) {
            if (fade < 1.0F && this.textures[old] != null) {
                Gfx.image(g, this.ids[old], this.texW[old], this.texH[old], -4.0F + par, 0.0F, width + 8.0F, height, 0xFFFFFFFF);
            }

            Gfx.image(g, this.ids[cur], this.texW[cur], this.texH[cur], -4.0F + par, 0.0F, width + 8.0F, height, Col.alpha(0xFFFFFFFF, fade));
        } else {
            Gfx.gradientV(g, 0.0F, 0.0F, width, height, 0xFF000000 | th.skyTop(), 0xFF000000 | th.space());
        }

        // parıldayan yıldızlar
        for (float[] s : this.twinkle) {
            float a = 0.5F + 0.5F * (float)Math.sin(t * s[4] * 2.0F + s[3]);
            float x = s[0] * width + par * 0.5F;
            float y = s[1] * height;
            Gfx.blob(g, x, y, s[2] * 2.2F, Col.alpha(0xFFE6DCFF, 0.35F * a * a));
            Gfx.circle(g, x, y, s[2] * 0.45F, Col.alpha(0xFFFFFFFF, 0.5F + 0.5F * a));
        }

        // kayan yıldız
        float cyc = t % 7.5F;
        if (cyc < 0.9F) {
            float p = cyc / 0.9F;
            int n = (int)(t / 7.5F);
            float x0 = width * (0.45F + (n * 0.37F % 0.45F));
            float y0 = height * (0.06F + (n * 0.23F % 0.3F));
            float x = x0 - p * width * 0.22F;
            float y = y0 + p * width * 0.09F;
            float a = (float)Math.sin(p * Math.PI);
            Gfx.streak(g, x + width * 0.07F, y - width * 0.029F, x, y, 1.2F, Col.alpha(0xFFFFFFFF, a));
            Gfx.blob(g, x, y, 5.0F, Col.alpha(0xFFFFE6FF, 0.6F * a));
        }

        // ufukta nefes alan ışık
        float pulse = 0.8F + 0.2F * (float)Math.sin(t * 1.6F);
        Gfx.blob(g, sunX, horizonY, width * 0.2F, Col.alpha(0xFF000000 | th.grid(), 0.16F * pulse));
    }

    /** Seçili tema (ayarlarda saklanır). */
    public static BackdropTheme theme() {
        try {
            return BackdropTheme.get(dev.lyricsflow.config.ConfigManager.get().titleTheme);
        } catch (Throwable e) {
            return BackdropTheme.ALL[0];
        }
    }

    public static void cycle(int d) {
        dev.lyricsflow.config.LFConfig c = dev.lyricsflow.config.ConfigManager.get();
        c.titleTheme = Math.floorMod(c.titleTheme + d, BackdropTheme.ALL.length);
        dev.lyricsflow.config.ConfigManager.save();
    }

    private void upload(int[] px, int w, int h) {
        NativeImage img = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                img.setPixel(x, y, px[row + x]);
            }
        }

        // ilk resim hemen görünür; sonrakiler eskisinin üstünde belirir
        boolean first = this.textures[this.slot] == null;
        int next = first ? this.slot : 1 - this.slot;
        if (this.textures[next] != null) {
            this.textures[next].close();
        }

        this.textures[next] = new DynamicTexture(() -> "lyricsflow title backdrop", img);
        Minecraft.getInstance().getTextureManager().register(this.ids[next], this.textures[next]);
        this.texW[next] = w;
        this.texH[next] = h;
        this.slot = next;
        this.fadeAt = first ? 0L : System.nanoTime();
    }

    // ------------------------------------------------------------------ resim

    private static float R(int c) {
        return (c >> 16 & 255) / 255.0F;
    }

    private static float G(int c) {
        return (c >> 8 & 255) / 255.0F;
    }

    private static float B(int c) {
        return (c & 255) / 255.0F;
    }

    // ------------------------------------------------------------------ uzay resmi

    private static float hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float)0xFFFFFF;
    }

    private static float noise(float x, float y, int seed) {
        int xi = (int)Math.floor(x);
        int yi = (int)Math.floor(y);
        float fx = x - xi;
        float fy = y - yi;
        float u = fx * fx * (3.0F - 2.0F * fx);
        float v = fy * fy * (3.0F - 2.0F * fy);
        float a = hash(xi, yi, seed);
        float b = hash(xi + 1, yi, seed);
        float c = hash(xi, yi + 1, seed);
        float d = hash(xi + 1, yi + 1, seed);
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
    }

    private static float fbm(float x, float y, int seed) {
        float sum = 0.0F;
        float amp = 0.5F;
        for (int i = 0; i < 5; i++) {
            sum += noise(x, y, seed + i * 17) * amp;
            x = x * 2.03F + 11.7F;
            y = y * 2.03F + 3.1F;
            amp *= 0.5F;
        }

        return sum / 0.97F;
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Math.max(0.0F, Math.min(1.0F, (x - e0) / (e1 - e0)));
        return t * t * (3.0F - 2.0F * t);
    }

    /** Gezegenin ekrandaki yeri: x, y, yarıçap (pikselin oranı olarak). */
    static float[] planet(int w, int h) {
        return new float[]{w * 0.87F, h * 0.25F, h * 0.13F};
    }

    private static int[] paint(BackdropTheme th, int w, int h) {
        float[] r = new float[w * h];
        float[] gr = new float[w * h];
        float[] b = new float[w * h];
        float aspect = (float)w / h;

        // bulutsu: yarım çözünürlükte hesaplanıp büyütülür (zaten yumuşak)
        int nw = Math.max(2, w / 2);
        int nh = Math.max(2, h / 2);
        float[] n1 = new float[nw * nh];
        float[] n2 = new float[nw * nh];
        float[] n3 = new float[nw * nh];
        float[] dust = new float[nw * nh];
        for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nw; x++) {
                float u = (float)x / nw * aspect * 2.2F;
                float v = (float)y / nh * 2.2F;
                float wx = fbm(u * 0.8F, v * 0.8F, 101) * 1.6F;
                float wy = fbm(u * 0.8F + 5.2F, v * 0.8F + 1.3F, 202) * 1.6F;
                float a = fbm(u + wx, v + wy, 7);
                float c = fbm(u * 1.3F - wy, v * 1.3F + wx, 33);
                float d = fbm(u * 2.2F + wx * 0.5F, v * 2.2F, 55);
                // panelin olduğu sol taraf daha sakin
                float side = 0.35F + 0.65F * smooth(0.05F, 0.65F, (float)x / nw);
                int i = y * nw + x;
                n1[i] = smooth(0.42F, 0.85F, a) * side;
                n2[i] = smooth(0.48F, 0.9F, c) * side;
                n3[i] = smooth(0.55F, 0.95F, a * 0.6F + c * 0.6F - 0.1F) * side;
                dust[i] = smooth(0.5F, 0.78F, d);
            }
        }

        float br0 = R(th.space());
        float bg0 = G(th.space());
        float bb0 = B(th.space());
        for (int y = 0; y < h; y++) {
            float sy = Math.min(nh - 1.001F, (float)y / h * nh);
            int y0 = (int)sy;
            float fy = sy - y0;
            for (int x = 0; x < w; x++) {
                float sx = Math.min(nw - 1.001F, (float)x / w * nw);
                int x0 = (int)sx;
                float fx = sx - x0;
                int i0 = y0 * nw + x0;
                float a = lerp2(n1, i0, nw, fx, fy);
                float c = lerp2(n2, i0, nw, fx, fy);
                float e = lerp2(n3, i0, nw, fx, fy);
                float d = lerp2(dust, i0, nw, fx, fy);
                float cr = br0 + R(th.neb1()) * a * 0.55F + R(th.neb2()) * c * 0.42F + R(th.neb3()) * e * 0.5F;
                float cg = bg0 + G(th.neb1()) * a * 0.55F + G(th.neb2()) * c * 0.42F + G(th.neb3()) * e * 0.5F;
                float cb = bb0 + B(th.neb1()) * a * 0.55F + B(th.neb2()) * c * 0.42F + B(th.neb3()) * e * 0.5F;
                float k = 1.0F - 0.55F * d * (a + c) * 0.8F;
                int i = y * w + x;
                r[i] = cr * k;
                gr[i] = cg * k;
                b[i] = cb * k;
            }
        }

        // yıldızlar
        Random rnd = new Random(42L);
        float unit = Math.max(1.0F, h / 900.0F);
        int count = (int)(w * h / 2600.0F);
        for (int s = 0; s < count; s++) {
            float x = rnd.nextFloat() * w;
            float y = rnd.nextFloat() * h;
            float pick = rnd.nextFloat();
            float br = 0.2F + rnd.nextFloat() * rnd.nextFloat() * 0.9F;
            float rad = (0.5F + rnd.nextFloat() * 0.9F) * unit;
            boolean big = pick > 0.988F;
            if (big) {
                br = 1.0F;
                rad = 1.6F * unit;
            }

            float tr = 0.85F + rnd.nextFloat() * 0.15F;
            float tb = 0.9F + rnd.nextFloat() * 0.1F;
            stamp(r, gr, b, w, h, x, y, rad, br, tr, 0.92F, tb);
            if (big) {
                float len = (10.0F + rnd.nextFloat() * 14.0F) * unit;
                for (int k = 1; k < (int)len; k++) {
                    float f = (1.0F - k / len);
                    f = f * f * 0.6F;
                    add(r, gr, b, w, h, (int)(x + k), (int)y, f, 0.9F, 0.92F, 1.0F);
                    add(r, gr, b, w, h, (int)(x - k), (int)y, f, 0.9F, 0.92F, 1.0F);
                    add(r, gr, b, w, h, (int)x, (int)(y + k), f, 0.9F, 0.92F, 1.0F);
                    add(r, gr, b, w, h, (int)x, (int)(y - k), f, 0.9F, 0.92F, 1.0F);
                }

                stamp(r, gr, b, w, h, x, y, rad * 5.0F, 0.25F, R(th.neb3()) * 0.5F + 0.5F, G(th.neb3()) * 0.5F + 0.5F, B(th.neb3()) * 0.5F + 0.5F);
            }
        }

        // gezegen ve halkası
        float[] pl = planet(w, h);
        float px = pl[0];
        float py = pl[1];
        float pr = pl[2];
        float tilt = (float)Math.toRadians(-18.0);
        float ct = (float)Math.cos(tilt);
        float st = (float)Math.sin(tilt);
        int bx0 = Math.max(0, (int)(px - pr * 3.2F));
        int bx1 = Math.min(w - 1, (int)(px + pr * 3.2F));
        int by0 = Math.max(0, (int)(py - pr * 3.2F));
        int by1 = Math.min(h - 1, (int)(py + pr * 3.2F));
        for (int y = by0; y <= by1; y++) {
            for (int x = bx0; x <= bx1; x++) {
                int i = y * w + x;
                float dx = (x + 0.5F - px) / pr;
                float dy = (y + 0.5F - py) / pr;
                float dd = dx * dx + dy * dy;
                float dist = (float)Math.sqrt(dd);
                // atmosfer halesi
                float halo = (float)Math.exp(-Math.max(0.0F, dist - 1.0F) * 3.2F) * 0.55F;
                if (dist > 1.0F) {
                    r[i] += R(th.planet1()) * halo;
                    gr[i] += G(th.planet1()) * halo;
                    b[i] += B(th.planet1()) * halo;
                }

                boolean inside = dist < 1.0F;
                if (inside || dist < 1.0F + 1.5F / pr) {
                    float cover = Math.min(1.0F, (1.0F - dist) * pr + 0.5F);
                    float nz = (float)Math.sqrt(Math.max(0.0F, 1.0F - dd));
                    // ışık sol üstten
                    float light = Math.max(0.0F, -0.55F * dx - 0.5F * dy + 0.67F * nz);
                    float band = 0.5F + 0.5F * (float)Math.sin((dy + 0.06F * (float)Math.sin(dx * 4.0F)) * 13.0F);
                    band = band * 0.6F + 0.4F * noise(dx * 3.0F + 20.0F, dy * 18.0F, 9);
                    float pr0 = mix(R(th.planet1()), R(th.planet0()), band);
                    float pg0 = mix(G(th.planet1()), G(th.planet0()), band);
                    float pb0 = mix(B(th.planet1()), B(th.planet0()), band);
                    float sh = 0.12F + 0.95F * light;
                    float cr = mix(R(th.planet2()), pr0, sh);
                    float cg = mix(G(th.planet2()), pg0, sh);
                    float cb = mix(B(th.planet2()), pb0, sh);
                    // kenarda ince parlak atmosfer
                    float rim = (float)Math.pow(Math.max(0.0F, dist), 6.0) * 0.5F;
                    cr += R(th.planet0()) * rim;
                    cg += G(th.planet0()) * rim;
                    cb += B(th.planet0()) * rim;
                    cover = Math.max(0.0F, cover);
                    r[i] = mix(r[i], cr, cover);
                    gr[i] = mix(gr[i], cg, cover);
                    b[i] = mix(b[i], cb, cover);
                }

                // halka: eğik bir elips; arka yarısı gezegenin arkasında kalır
                float rx = dx * ct + dy * st;
                float ry = -dx * st + dy * ct;
                float rho = (float)Math.sqrt(rx * rx + (ry / 0.24F) * (ry / 0.24F));
                if (rho > 1.35F && rho < 2.05F && (ry > 0.0F || !inside)) {
                    float q = (rho - 1.35F) / 0.7F;
                    float bands = 0.55F + 0.45F * (float)Math.sin(q * 38.0F) * (float)Math.sin(q * 9.0F + 1.0F);
                    float edge = smooth(0.0F, 0.08F, q) * smooth(1.0F, 0.85F, q);
                    float gap = q > 0.58F && q < 0.64F ? 0.15F : 1.0F;
                    float al = 0.62F * bands * edge * gap;
                    // gezegenin gölgesi halkanın arkasına düşer
                    if (ry < 0.0F && Math.abs(rx) < 1.0F) {
                        al *= 0.45F;
                    }

                    r[i] = mix(r[i], R(th.ring()), al);
                    gr[i] = mix(gr[i], G(th.ring()), al);
                    b[i] = mix(b[i], B(th.ring()), al);
                }
            }
        }

        // hafif kenar karartması
        for (int y = 0; y < h; y++) {
            float vy = (float)y / h - 0.5F;
            for (int x = 0; x < w; x++) {
                float vx = (float)x / w - 0.5F;
                float vig = 1.0F - 0.55F * smooth(0.25F, 0.75F, (float)Math.sqrt(vx * vx + vy * vy));
                int i = y * w + x;
                r[i] *= vig;
                gr[i] *= vig;
                b[i] *= vig;
            }
        }

        int[] out = new int[w * h];
        for (int i = 0; i < out.length; i++) {
            int ri = Math.min(255, Math.max(0, (int)(tone(r[i]) * 255.0F)));
            int gi = Math.min(255, Math.max(0, (int)(tone(gr[i]) * 255.0F)));
            int bi = Math.min(255, Math.max(0, (int)(tone(b[i]) * 255.0F)));
            out[i] = 0xFF000000 | ri << 16 | gi << 8 | bi;
        }

        return out;
    }

    /** Parlak yerleri yumuşakça sıkıştırır, beyaza patlamaz. */
    private static float tone(float v) {
        return v < 0.8F ? v : 0.8F + 0.2F * (1.0F - (float)Math.exp(-(v - 0.8F) * 4.0F));
    }

    private static float lerp2(float[] a, int i, int nw, float fx, float fy) {
        float top = a[i] + (a[i + 1] - a[i]) * fx;
        float bot = a[i + nw] + (a[i + nw + 1] - a[i + nw]) * fx;
        return top + (bot - top) * fy;
    }

    private static void add(float[] r, float[] g, float[] b, int w, int h, int x, int y, float k, float tr, float tg, float tb) {
        if (x >= 0 && y >= 0 && x < w && y < h) {
            int i = y * w + x;
            r[i] += tr * k;
            g[i] += tg * k;
            b[i] += tb * k;
        }
    }

    private static void stamp(float[] r, float[] g, float[] b, int w, int h, float x, float y, float rad, float br, float tr, float tg, float tb) {
        int x0 = (int)(x - rad * 2.0F);
        int x1 = (int)(x + rad * 2.0F);
        int y0 = (int)(y - rad * 2.0F);
        int y1 = (int)(y + rad * 2.0F);
        for (int yy = Math.max(0, y0); yy <= Math.min(h - 1, y1); yy++) {
            for (int xx = Math.max(0, x0); xx <= Math.min(w - 1, x1); xx++) {
                float d = (float)Math.hypot(xx + 0.5F - x, yy + 0.5F - y) / rad;
                float k = (float)Math.exp(-d * d * 2.0F) * br;
                int i = yy * w + xx;
                r[i] += tr * k;
                g[i] += tg * k;
                b[i] += tb * k;
            }
        }
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * Math.max(0.0F, Math.min(1.0F, t));
    }
}
