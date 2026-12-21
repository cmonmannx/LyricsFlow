package dev.lyricsflow.gui.title;

import dev.lyricsflow.gui.Icons;
import dev.lyricsflow.gui.Ui;
import dev.lyricsflow.lyrics.Lyrics;
import dev.lyricsflow.media.MediaManager;
import dev.lyricsflow.media.Track;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.util.Col;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Ana menünün gökyüzündeki şarkı sözleri, takımyıldız gibi: her kelime bir yıldızın üstünde,
 * yıldızlar kesik çizgilerle bağlı. Söylenen kelimenin yıldızı parlar ve kelime soldan sağa dolar.
 * Altında sıradaki satır, arkasında satırın havasına göre uçuşan simgeler. Şarkı durunca kaybolur.
 */
final class SkyLyrics {
    /** Büyük boyda keskin duran yüksek çözünürlüklü font. */
    private static final String FONT = "outfit_display";

    private static final class Sym {
        String icon;
        int color;
        float x;
        float y;
        float vy;
        float sway;
        float phase;
        float size;
        float life;
        float age;
        float spin;
    }

    private final List<Sym> syms = new ArrayList<>();
    private final Random rnd = new Random();
    private Lyrics.Line cur;
    private Lyrics.Line old;
    private long changedAt;
    private float spawnT;
    private float visible;

    /** Takımyıldızdaki bir kelime: yıldızın yeri ve söylendiği zaman aralığı. */
    private static final class Star {
        String word;
        long start;
        long end;
        float x;
        float y;
    }

    /**
     * left..right: sözlerin yayılabileceği alan; top: üst sınır; headY: karakterin başının üstü
     * (bu yükseklikten aşağıdaki satırlar charLeft'te biter, karakterin üstüne binmez).
     */
    void render(GuiGraphics g, float left, float right, float top, float headY, float charLeft, float vh, float dt, float intro, int accent) {
        MediaManager mm = MediaManager.get();
        Track tr = mm.track();
        Lyrics ly = mm.lyrics();
        long pos = mm.position();
        Lyrics.Line l = null;
        Lyrics.Line next = null;
        if (tr != null && ly != null && ly.lines != null && !ly.lines.isEmpty()) {
            l = ly.lineAt(pos);
            if (l != null && l.index + 1 >= 0 && l.index + 1 < ly.lines.size()) {
                next = ly.lines.get(l.index + 1);
            }
        }

        float cx = (left + right) / 2.0F;
        float maxW = right - left;
        boolean playing = tr != null && mm.isPlaying();
        if (playing && l != this.cur) {
            this.old = this.cur;
            this.oldStars = this.curStars;
            this.cur = l;
            this.curStars = null;
            this.changedAt = System.nanoTime();
            if (l != null && !blank(l.text)) {
                this.burst(cx, top, maxW, l.text, 6);
            }
        }

        // şarkı durunca ya da kapanınca sözler ve simgeler kaybolur
        float target = playing && this.cur != null ? 1.0F : 0.0F;
        this.visible += (target - this.visible) * Math.min(1.0F, dt * (target > this.visible ? 4.0F : 3.0F));
        if (!playing && this.visible < 0.01F) {
            this.cur = null;
            this.old = null;
            this.curStars = null;
            this.oldStars = null;
        }

        if (playing && this.cur != null) {
            this.spawnT += dt;
            while (this.spawnT > 0.7F) {
                this.spawnT -= 0.7F;
                this.burst(cx, top, maxW, this.cur.text, 1);
            }
        }

        this.drawSyms(g, dt, intro * this.visible);
        float a = intro * this.visible;
        if (a < 0.01F || this.cur == null) {
            return;
        }

        float size = Math.max(12.0F, Math.min(22.0F, vh * 0.047F));
        float age = (System.nanoTime() - this.changedAt) / 1.0E9F;
        float p = TitleScene.ease(TitleScene.clamp(age / 0.5F));
        if (this.oldStars != null && p < 1.0F) {
            // eski takımyıldız yukarı süzülüp söner
            float oa = TitleScene.clamp(1.0F - p * 1.8F);
            this.drawStars(g, this.oldStars, Long.MAX_VALUE, -p * 22.0F, 99.0F, oa * oa * a, accent);
        }

        if (blank(this.cur.text)) {
            return;
        }

        if (this.curStars == null || this.layoutKey != this.key(left, right, top, headY, charLeft, size)) {
            this.curStars = this.layout(this.cur, left, right, top, headY, charLeft, size);
            this.layoutKey = this.key(left, right, top, headY, charLeft, size);
        }

        float appear = TitleScene.clamp((age - 0.12F) / 0.05F);
        float bottom = this.drawStars(g, this.curStars, pos, 0.0F, Math.max(0.0F, age - 0.15F), a * appear, accent);
        if (next != null && !blank(next.text) && !next.text.equals(this.cur.text)) {
            float x0 = Float.MAX_VALUE;
            float x1 = -Float.MAX_VALUE;
            for (Star st : this.curStars) {
                x0 = Math.min(x0, st.x);
                x1 = Math.max(x1, st.x);
            }

            String s = Lyrics.show(next.text.trim());
            float ns = this.starSize * 0.5F;
            float nw = Math.max(maxW * 0.5F, x1 - x0 + this.starSize * 2.0F);
            List<String> rows = Ui.wrap(s, FONT, ns, nw);
            float ncx = Math.max(left + nw / 2.0F, Math.min(right - nw / 2.0F, (x0 + x1) / 2.0F));
            for (int i = 0; i < Math.min(2, rows.size()); i++) {
                float y = bottom + 14.0F + i * ns * 1.25F;
                Gfx.textCentered(g, rows.get(i), FONT, ncx + 0.6F, y + 0.9F, ns, Col.alpha(0xFF12061E, 0.35F * p * a));
                Gfx.textCentered(g, rows.get(i), FONT, ncx, y, ns, Col.alpha(0xFFE6DCFF, 0.5F * p * a));
            }
        }
    }

    private List<Star> curStars;
    private List<Star> oldStars;
    private int layoutKey;
    private float starSize = 20.0F;

    private int key(float left, float right, float top, float headY, float charLeft, float size) {
        return java.util.Objects.hash(Math.round(left), Math.round(right), Math.round(top), Math.round(headY), Math.round(charLeft), Math.round(size * 4.0F));
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    /** Satırın kelimelerini yıldızlara yerleştirir: zikzak çizen, gerekirse alt alta inen sıralar. */
    private List<Star> layout(Lyrics.Line line, float left, float right, float top, float headY, float charLeft, float size) {
        List<String> words = new ArrayList<>();
        List<long[]> times = new ArrayList<>();
        if (line.words != null) {
            for (Lyrics.Word w : line.words) {
                String s = w.text == null ? "" : w.text.trim();
                if (!s.isEmpty()) {
                    words.add(Lyrics.show(s));
                    times.add(new long[]{w.start, w.end});
                }
            }
        }

        if (words.isEmpty()) {
            // kelime zamanı yoksa satırın süresi kelimelere eşit bölünür
            String[] parts = Lyrics.show(line.text.trim()).split("\\s+");
            long st = line.start;
            long en = line.end > line.start ? line.end : line.start + 3000L;
            int total = 0;
            for (String w : parts) {
                total += w.length() + 1;
            }

            long t = st;
            for (String w : parts) {
                long d = (en - st) * (w.length() + 1) / Math.max(1, total);
                words.add(w);
                times.add(new long[]{t, t + d});
                t += d;
            }
        }

        float sz = size;
        List<Star> out = new ArrayList<>();
        for (int attempt = 0; attempt < 6; attempt++) {
            out.clear();
            float gap = sz * 1.25F;
            float amp = sz * 0.8F;
            float rowH = sz * 2.7F;
            int i = 0;
            int row = 0;
            while (i < words.size() && row < 4) {
                float rowY = top + sz * 1.6F + row * rowH;
                float r = right;
                if (rowY + amp > headY - sz * 0.6F && charLeft - left > sz * 5.0F) {
                    r = Math.min(right, charLeft - 12.0F);
                }

                float avail = r - left;
                List<Integer> idx = new ArrayList<>();
                float rw = 0.0F;
                while (i < words.size()) {
                    float ww = Gfx.textWidth(words.get(i), FONT, sz * 1.12F);
                    float add = (idx.isEmpty() ? 0.0F : gap) + ww;
                    if (!idx.isEmpty() && rw + add > avail) {
                        break;
                    }

                    idx.add(i);
                    rw += add;
                    i++;
                }

                float x = left + (avail - rw) / 2.0F;
                for (int k : idx) {
                    float ww = Gfx.textWidth(words.get(k), FONT, sz * 1.12F);
                    Star s = new Star();
                    s.word = words.get(k);
                    s.start = times.get(k)[0];
                    s.end = times.get(k)[1];
                    s.x = x + ww / 2.0F;
                    float jit = (hash(line.index * 31 + k) - 0.5F) * amp * 0.5F;
                    s.y = rowY + (k % 2 == 0 ? amp * 0.5F : -amp * 0.5F) + jit;
                    out.add(s);
                    x += ww + gap;
                }

                row++;
            }

            if (i >= words.size()) {
                break;
            }

            sz *= 0.85F;
        }

        this.starSize = sz;
        return out;
    }

    private static float hash(int n) {
        int h = n * 374761393 + 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535.0F;
    }

    /** Yıldızları, aralarındaki kesik çizgileri ve kelimeleri çizer. En alttaki yıldızın y'sini döner. */
    private float drawStars(GuiGraphics g, List<Star> stars, long pos, float dy, float age, float a, int accent) {
        float sz = this.starSize;
        float bottom = 0.0F;
        int n = stars.size();
        float[] prog = new float[n];
        float[] ap = new float[n];
        for (int i = 0; i < n; i++) {
            Star s = stars.get(i);
            prog[i] = pos == Long.MAX_VALUE ? 1.0F : TitleScene.clamp((float)(pos - s.start) / Math.max(1L, s.end - s.start));
            ap[i] = TitleScene.ease(TitleScene.clamp((age - i * 0.06F) / 0.35F));
            bottom = Math.max(bottom, s.y + dy);
        }

        if (a < 0.01F) {
            return bottom;
        }

        int pink = Col.lerp(0xFF000000 | accent, 0xFFFF8FD8, 0.5F);
        int fill = Col.lerp(pink, 0xFFFFFFFF, 0.45F);
        float t = System.nanoTime() / 1.0E9F;
        // çizgiler
        for (int i = 0; i + 1 < n; i++) {
            Star s0 = stars.get(i);
            Star s1 = stars.get(i + 1);
            float la = Math.min(ap[i], ap[i + 1]) * a;
            float lit = prog[i + 1] >= 1.0F ? 1.0F : (prog[i + 1] > 0.0F ? Math.min(1.0F, prog[i + 1] * 2.5F) : 0.0F);
            dashed(g, s0.x, s0.y + dy, s1.x, s1.y + dy, 1.0F, Col.alpha(0xFFFFFFFF, 0.18F * la));
            if (lit > 0.0F) {
                float ex = s0.x + (s1.x - s0.x) * lit;
                float ey = s0.y + (s1.y - s0.y) * lit;
                dashed(g, s0.x, s0.y + dy, ex, ey + dy, 1.0F, Col.alpha(0xFFFFFFFF, 0.6F * la));
            }
        }

        // yıldızlar ve kelimeler
        for (int i = 0; i < n; i++) {
            Star s = stars.get(i);
            float sa = ap[i] * a;
            if (sa < 0.01F) {
                continue;
            }

            float x = s.x;
            float y = s.y + dy + (1.0F - ap[i]) * 6.0F;
            boolean done = prog[i] >= 1.0F;
            boolean active = prog[i] > 0.0F && !done;
            float pulse = 0.5F + 0.5F * (float)Math.sin(t * 6.0F + i);
            if (active) {
                float fl = sz * (0.5F + 0.12F * pulse);
                Gfx.blob(g, x, y, sz * 1.1F, Col.alpha(pink, 0.6F * sa));
                Gfx.line(g, x - fl, y, x + fl, y, 1.0F, Col.alpha(0xFFFFFFFF, 0.85F * sa));
                Gfx.line(g, x, y - fl, x, y + fl, 1.0F, Col.alpha(0xFFFFFFFF, 0.85F * sa));
                Gfx.circle(g, x, y, 2.6F + pulse * 0.6F, Col.alpha(0xFFFFFFFF, sa));
            } else if (done) {
                Gfx.blob(g, x, y, sz * 0.5F, Col.alpha(0xFFFFFFFF, 0.3F * sa));
                Gfx.circle(g, x, y, 2.0F, Col.alpha(0xFFFFFFFF, sa));
            } else {
                Gfx.circle(g, x, y, 1.5F, Col.alpha(0xFFFFFFFF, 0.4F * sa));
            }

            float ws = active ? sz * 1.12F : sz;
            float ty = y - ws - 6.0F - (active ? (float)Math.sin(prog[i] * Math.PI) * 2.0F : 0.0F);
            float tw = Gfx.textWidth(s.word, FONT, ws);
            float tx = x - tw / 2.0F;
            Gfx.text(g, s.word, FONT, tx + ws * 0.035F, ty + ws * 0.075F, ws, Col.alpha(0xFF12061E, 0.55F * sa));
            Gfx.text(g, s.word, FONT, tx - ws * 0.02F, ty, ws, Col.alpha(0xFF12061E, 0.25F * sa));
            Gfx.text(g, s.word, FONT, tx + ws * 0.02F, ty, ws, Col.alpha(0xFF12061E, 0.25F * sa));
            if (done) {
                Gfx.text(g, s.word, FONT, tx, ty, ws, Col.alpha(0xFFFFFFFF, sa));
            } else {
                Gfx.text(g, s.word, FONT, tx, ty, ws, Col.alpha(0xFFFFFFFF, 0.4F * sa));
                if (active) {
                    g.enableScissor((int)Math.floor(tx - 2.0F), (int)Math.floor(ty - ws * 0.4F), (int)Math.ceil(tx + tw * prog[i]), (int)Math.ceil(ty + ws * 1.4F));
                    Gfx.text(g, s.word, FONT, tx, ty, ws, Col.alpha(fill, sa));
                    g.disableScissor();
                }
            }
        }

        return bottom;
    }

    private static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, float th, int color) {
        float len = (float)Math.hypot(x1 - x0, y1 - y0);
        if (len < 1.0F) {
            return;
        }

        float ux = (x1 - x0) / len;
        float uy = (y1 - y0) / len;
        for (float d = 4.0F; d < len - 4.0F; d += 6.0F) {
            float e = Math.min(len - 4.0F, d + 2.5F);
            Gfx.line(g, x0 + ux * d, y0 + uy * d, x0 + ux * e, y0 + uy * e, th, color);
        }
    }

    // ------------------------------------------------------------------ simgeler

    private void burst(float cx, float top, float maxW, String text, int count) {
        String low = text == null ? "" : " " + text.toLowerCase(Locale.ROOT) + " ";
        String[] icons;
        int[] cols;
        if (has(low, "love", "like you", "heart", "kiss", "baby", "darling", "aşk", "sev", "kalp", "öp", "amor", "coraz")) {
            icons = new String[]{"heart", "heart", "heart", "sparkle"};
            cols = new int[]{0xFFFF5F9E, 0xFFFF8FC8, 0xFFFFB3D9};
        } else if (has(low, "night", "moon", "dark", "dream", "sleep", "gece", " ay ", "rüya", "karanlık", "uyu")) {
            icons = new String[]{"moon", "star", "sparkle", "sparkle"};
            cols = new int[]{0xFFFFE08A, 0xFFC9B8FF, 0xFF9FB0FF};
        } else if (has(low, "star", "sky", "fly", "high", "heaven", "shine", "light", "yıldız", "gök", "uç", "ışık", "parla")) {
            icons = new String[]{"star", "sparkle", "sparkle"};
            cols = new int[]{0xFFFFE08A, 0xFFFFFFFF, 0xFFB8C8FF};
        } else if (has(low, "fire", "burn", "hot", "destroy", "fight", "war", "ateş", " yan", "savaş", "yak")) {
            icons = new String[]{"flame", "flame", "sparkle"};
            cols = new int[]{0xFFFF9A3C, 0xFFFF5F5F, 0xFFFFD36E};
        } else if (has(low, "cry", "tear", "sad", "rain", "alone", "ağla", "gözyaş", "yalnız", "yağmur", "hüzün")) {
            icons = new String[]{"drop", "drop", "sparkle"};
            cols = new int[]{0xFF9FC8FF, 0xFFC9D8FF, 0xFF8FA8FF};
        } else {
            icons = new String[]{"note", "notes", "note", "sparkle"};
            cols = new int[]{0xFFC59BFF, 0xFFFF8FD8, 0xFF8FDCFF, 0xFFFFFFFF};
        }

        for (int i = 0; i < count && this.syms.size() < 36; i++) {
            Sym s = new Sym();
            s.icon = icons[this.rnd.nextInt(icons.length)];
            s.color = cols[this.rnd.nextInt(cols.length)];
            s.x = cx + (this.rnd.nextFloat() - 0.5F) * maxW * 1.2F;
            s.y = top + 40.0F + this.rnd.nextFloat() * 60.0F;
            s.vy = -(8.0F + this.rnd.nextFloat() * 12.0F);
            s.sway = 4.0F + this.rnd.nextFloat() * 9.0F;
            s.phase = this.rnd.nextFloat() * 6.28F;
            s.size = 6.0F + this.rnd.nextFloat() * 8.0F;
            s.life = 3.2F + this.rnd.nextFloat() * 2.2F;
            s.spin = (this.rnd.nextFloat() - 0.5F) * 0.7F;
            this.syms.add(s);
        }
    }

    private void drawSyms(GuiGraphics g, float dt, float a) {
        for (int i = this.syms.size() - 1; i >= 0; i--) {
            Sym s = this.syms.get(i);
            s.age += dt;
            if (s.age >= s.life) {
                this.syms.remove(i);
                continue;
            }

            if (a < 0.01F) {
                continue;
            }

            float k = s.age / s.life;
            float fade = Math.min(1.0F, s.age / 0.5F) * Math.min(1.0F, (s.life - s.age) / 1.2F);
            float x = s.x + (float)Math.sin(s.age * 1.6F + s.phase) * s.sway;
            float y = s.y + s.vy * s.age;
            float sz = s.size * (0.75F + 0.25F * (float)Math.sin(Math.min(1.0F, k * 2.0F) * Math.PI / 2.0));
            if (s.icon.equals("sparkle")) {
                sz *= 0.8F + 0.25F * (float)Math.sin(s.age * 6.0F + s.phase);
            }

            Gfx.blob(g, x, y, sz * 1.5F, Col.alpha(s.color, 0.3F * fade * a));
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().rotate((float)Math.sin(s.age * 1.2F + s.phase) * s.spin);
            Icons.draw(g, s.icon, 0.0F, 0.0F, sz, Col.alpha(s.color, 0.8F * fade * a));
            g.pose().popMatrix();
        }
    }

    private static boolean has(String s, String... keys) {
        for (String k : keys) {
            if (s.contains(k)) {
                return true;
            }
        }

        return false;
    }
}
