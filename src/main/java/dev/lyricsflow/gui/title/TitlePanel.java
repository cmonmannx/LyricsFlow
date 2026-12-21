package dev.lyricsflow.gui.title;

import dev.lyricsflow.gui.CoverArt;
import dev.lyricsflow.gui.Icons;
import dev.lyricsflow.gui.Ui;
import dev.lyricsflow.gui.UiSounds;
import dev.lyricsflow.media.MediaManager;
import dev.lyricsflow.media.Track;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.util.Col;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Ana menünün solu: ince, cam bir ikon çubuğu. Seçili ikonun adı yanında küçük bir kartta açılır.
 * Çubuğun yanında üstte büyük LYRICSFLOW yazısı ve çalan şarkı; çubuğun altında Discord ve
 * çalan şarkının kapağı (tıklayınca durdurur/oynatır) durur.
 */
final class TitlePanel {
    record Item(String key, String icon, Runnable action) {}

    final List<Item> items = new ArrayList<>();
    private final float[] hover = new float[10];
    private final float[] slotY = new float[10];
    private final float[] ctlHover = new float[3];
    private final float[] ctlX = new float[3];
    private float ctlY;
    int selected;

    float ui = 1.0F;
    private float x = 12.0F;
    private float y = 12.0F;
    private float w = 30.0F;
    private float h = 300.0F;
    private static final float SLOT = 22.0F;

    // kart (seçili ikonun adı)
    private float label;
    private long movedAt;
    private boolean overRail;
    private float labelY;
    private int labelOf = -1;

    // alt düğmeler
    private float discordY;
    private float albumY;
    private float discordHover;
    private float albumHover;
    private Runnable onDiscord;

    void onDiscord(Runnable r) {
        this.onDiscord = r;
    }

    // çubuğun iç ölçüleri
    private static final float LOGO = 20.0F;
    private static final float DISC_R = 9.5F;
    private static final float ALBUM_R = 10.5F;
    private float step = 30.0F;

    /** vw, vh: sanal ekran ölçüsü. Çubuğun sağ kenarını sanal birimle döner. */
    float layout(float vw, float vh, float intro) {
        this.ui = Math.max(1.0F, Math.min(1.2F, vh / 380.0F));
        float pvh = vh / this.ui;
        this.x = 14.0F - (1.0F - intro) * 60.0F;
        // çubuk içindekiler kadar uzun, dikeyde ortalı
        int n = Math.max(1, this.items.size());
        float fixed = 7.0F + LOGO + 14.0F + 12.0F + DISC_R * 2.0F + 7.0F + ALBUM_R * 2.0F + 6.0F;
        this.step = Math.max(SLOT + 3.0F, Math.min(30.0F, (pvh - 28.0F - fixed) / n));
        this.h = fixed + this.step * n;
        this.y = Math.max(14.0F, (pvh - this.h) / 2.0F);
        return (14.0F + this.w) * this.ui;
    }

    /** Başlığın (LYRICSFLOW ve çalan şarkı) alt kenarı, sanal birimle. */
    float headerBottom() {
        return 80.0F * this.ui;
    }

    void render(GuiGraphics g, float t, float dt, float intro, double vmx, double vmy, String name, PlayerSkin skin) {
        g.pose().pushMatrix();
        g.pose().scale(this.ui, this.ui);
        double mx = vmx / this.ui;
        double my = vmy / this.ui;
        float a = intro;
        BackdropTheme th = TitleBackdrop.theme();
        int acc = 0xFF000000 | th.accent();
        float x = this.x;
        float y = this.y;
        float w = this.w;
        float h = this.h;
        float cx = x + w / 2.0F;

        // çubuğun gövdesi: ince, yarı saydam
        Gfx.shadow(g, x, y, w, h, w / 2.0F, 12.0F, Col.alpha(0xFF000000, 0.3F * a));
        Gfx.roundGradient(g, x, y, w, h, w / 2.0F, Col.alpha(Col.lerp(0xFF1C1240, 0xFF000000 | th.skyLow(), 0.25F), 0.6F * a), Col.alpha(Col.lerp(0xFF0C0720, 0xFF000000 | th.skyTop(), 0.4F), 0.66F * a));
        Gfx.roundOutline(g, x, y, w, h, w / 2.0F, 0.6F, Col.alpha(0xFFFFFFFF, 0.1F * a));

        // logo
        float ls = LOGO;
        float ly = y + 7.0F;
        float pulse = 0.5F + 0.5F * (float)Math.sin(t * 2.0F);
        Gfx.blob(g, cx, ly + ls / 2.0F, ls * 1.1F, Col.alpha(acc, (0.25F + 0.1F * pulse) * a));
        Gfx.roundGradient(g, cx - ls / 2.0F, ly, ls, ls, 6.5F, Col.alpha(Col.lerp(acc, 0xFFFFFFFF, 0.2F), a), Col.alpha(Col.lerp(acc, 0xFF3A2080, 0.45F), a));
        Icons.draw(g, "music", cx, ly + ls / 2.0F, 10.5F, Col.alpha(0xFFFFFFFF, a));

        // menü ikonları
        int n = this.items.size();
        float start = ly + ls + 14.0F + this.step / 2.0F;
        for (int i = 0; i < n; i++) {
            this.slotY[i] = start + i * this.step;
        }

        // logonun altında ve ikonların altında ince ayraç
        float sepY = ly + ls + 7.0F;
        Gfx.round(g, cx - 6.0F, sepY, 12.0F, 0.8F, 0.4F, Col.alpha(0xFFFFFFFF, 0.12F * a));
        float sep2 = start + (n - 1) * this.step + this.step / 2.0F + 4.0F;
        Gfx.round(g, cx - 6.0F, sep2, 12.0F, 0.8F, 0.4F, Col.alpha(0xFFFFFFFF, 0.12F * a));

        // alt düğmeler: Discord ve çalan şarkı
        this.discordY = sep2 + 8.0F + DISC_R;
        this.albumY = this.discordY + DISC_R + 7.0F + ALBUM_R;

        this.overRail = Ui.inside(mx, my, x, y, w, h);
        int hov = this.itemAt(mx, my);
        if (hov >= 0 && hov != this.selected) {
            this.selected = hov;
            this.movedAt = System.nanoTime();
            UiSounds.play(UiSounds.HOVER, 1.0F);
        }

        for (int i = 0; i < n; i++) {
            Item it = this.items.get(i);
            float ia = TitleScene.ease(TitleScene.clamp((t - 0.15F - i * 0.05F) / 0.45F)) * a;
            this.hover[i] += ((i == this.selected ? 1.0F : 0.0F) - this.hover[i]) * Math.min(1.0F, dt * 14.0F);
            float hv = this.hover[i];
            float sy = this.slotY[i];
            boolean quit = it.key().equals("quit");
            int accent = quit ? 0xFFFF6B8B : acc;
            if (hv > 0.01F) {
                // seçili: arkasında küçük yumuşak bir daire ve solda ince çizgi
                Gfx.blob(g, cx, sy, 14.0F, Col.alpha(accent, 0.22F * hv * ia));
                Gfx.circle(g, cx, sy, 10.0F * (0.85F + 0.15F * hv), Col.alpha(accent, 0.35F * hv * ia));
                Gfx.round(g, x + 1.5F, sy - 5.0F * hv, 2.0F, 10.0F * hv, 1.0F, Col.alpha(accent, ia));
            }

            Icons.draw(g, it.icon(), cx, sy, 10.0F, Col.alpha(0xFFFFFFFF, (0.5F + 0.5F * hv) * ia));
        }

        this.renderBottom(g, t, dt, a, mx, my, cx);
        this.renderHeader(g, t, dt, a, mx, my, acc);
        this.renderLabel(g, dt, a, acc);
        g.pose().popMatrix();
    }

    // ------------------------------------------------------------------ seçili ikonun kartı

    private void renderLabel(GuiGraphics g, float dt, float a, int acc) {
        boolean recent = (System.nanoTime() - this.movedAt) / 1.0E9F < 2.2F;
        boolean show = (this.overRail || recent) && this.selected >= 0 && this.selected < this.items.size();
        this.label += ((show ? 1.0F : 0.0F) - this.label) * Math.min(1.0F, dt * 12.0F);
        if (this.label < 0.02F || this.selected >= this.items.size()) {
            return;
        }

        float target = this.slotY[this.selected];
        if (this.labelOf < 0 || this.label < 0.05F) {
            this.labelY = target;
        }

        this.labelOf = this.selected;
        this.labelY += (target - this.labelY) * Math.min(1.0F, dt * 18.0F);
        Item it = this.items.get(this.selected);
        String title = Ui.tr("lyricsflow.title." + it.key());
        String sub = Ui.tr("lyricsflow.title." + it.key() + ".sub");
        float tw = Math.max(Gfx.textWidth(title, Ui.FB, 9.5F), Gfx.textWidth(sub, Ui.F, 7.0F));
        float la = this.label * a;
        float bw = tw + 20.0F;
        float bh = 30.0F;
        float bx = this.x + this.w + 8.0F - (1.0F - this.label) * 10.0F;
        float by = this.labelY - bh / 2.0F;
        Gfx.shadow(g, bx, by, bw, bh, 9.0F, 8.0F, Col.alpha(0xFF000000, 0.4F * la));
        Gfx.roundGradient(g, bx, by, bw, bh, 9.0F, Col.alpha(0xFF2A1A52, 0.92F * la), Col.alpha(0xFF160C30, 0.92F * la));
        Gfx.roundOutline(g, bx, by, bw, bh, 9.0F, 0.6F, Col.alpha(Col.lerp(acc, 0xFFFFFFFF, 0.4F), 0.35F * la));
        Gfx.text(g, title, Ui.FB, bx + 10.0F, by + 5.5F, 9.5F, Col.alpha(0xFFFFFFFF, la));
        Gfx.text(g, sub, Ui.F, bx + 10.0F, by + 18.0F, 7.0F, Col.alpha(0xFFB9B0DA, la));
    }

    // ------------------------------------------------------------------ alt düğmeler

    private void renderBottom(GuiGraphics g, float t, float dt, float a, double mx, double my, float cx) {
        boolean overD = Math.hypot(mx - cx, my - this.discordY) < 11.0;
        boolean overA = Math.hypot(mx - cx, my - this.albumY) < 12.0;
        this.discordHover += ((overD ? 1.0F : 0.0F) - this.discordHover) * Math.min(1.0F, dt * 12.0F);
        this.albumHover += ((overA ? 1.0F : 0.0F) - this.albumHover) * Math.min(1.0F, dt * 12.0F);

        // Discord
        float dh = this.discordHover;
        float dr = DISC_R + dh * 0.8F;
        Gfx.blob(g, cx, this.discordY, dr * 1.8F, Col.alpha(0xFF5865F2, (0.2F + 0.3F * dh) * a));
        Gfx.circle(g, cx, this.discordY, dr, Col.alpha(Col.lerp(0xFF5865F2, 0xFF7F8AFF, dh), a));
        g.pose().pushMatrix();
        g.pose().translate(cx, this.discordY);
        g.pose().rotate(dh * (float)Math.sin(t * 9.0F) * 0.1F);
        Icons.draw(g, "discord", 0.0F, 0.0F, 10.5F, Col.alpha(0xFFFFFFFF, a));
        g.pose().popMatrix();

        // çalan şarkının kapağı
        MediaManager mm = MediaManager.get();
        Track tr = mm.track();
        boolean playing = tr != null && mm.isPlaying();
        float ah = this.albumHover;
        float ar = ALBUM_R;
        float ay = this.albumY;
        if (playing) {
            float p = 0.5F + 0.5F * (float)Math.sin(t * 3.0F);
            Gfx.blob(g, cx, ay, ar * 1.8F, Col.alpha(0xFFFF6FC8, (0.15F + 0.12F * p) * a));
        }

        Gfx.circle(g, cx, ay, ar + 0.9F, Col.alpha(0xFFFFFFFF, (0.2F + 0.3F * ah) * a));
        if (tr != null && CoverArt.ready()) {
            CoverArt.drawRound(g, cx, ay, ar, a);
        } else {
            Gfx.circle(g, cx, ay, ar, Col.alpha(0xFFB06BFF, a));
            Gfx.blob(g, cx - 3.5F, ay - 3.5F, ar, Col.alpha(0xFFFF7AB6, 0.6F * a));
            Icons.draw(g, "music", cx, ay, 9.5F, Col.alpha(0xFFFFFFFF, a));
        }

        if (tr != null && ah > 0.02F) {
            Gfx.circle(g, cx, ay, ar, Col.alpha(0xFF0A0418, 0.55F * ah * a));
            Icons.draw(g, playing ? "pause" : "play", cx, ay, 8.0F, Col.alpha(0xFFFFFFFF, ah * a));
        }

        // üstüne gelince küçük açıklama
        if (dh > 0.02F) {
            this.tip(g, Ui.tr("lyricsflow.title.discord"), null, this.discordY, dh * a);
        }

        if (ah > 0.02F) {
            if (tr != null) {
                this.tip(g, tr.title == null ? "" : tr.title, tr.artist, ay, ah * a);
            } else {
                this.tip(g, Ui.tr("lyricsflow.title.nothing"), null, ay, ah * a);
            }
        }
    }

    private void tip(GuiGraphics g, String title, String sub, float cy, float a) {
        title = Gfx.ellipsize(title, Ui.FB, 9.5F, 180.0F);
        if (sub != null) {
            sub = Gfx.ellipsize(sub, Ui.F, 7.5F, 180.0F);
        }

        float tw = Math.max(Gfx.textWidth(title, Ui.FB, 9.5F), sub == null ? 0.0F : Gfx.textWidth(sub, Ui.F, 7.5F));
        float bh = sub == null ? 22.0F : 32.0F;
        float bx = this.x + this.w + 10.0F;
        float by = cy - bh / 2.0F;
        Gfx.roundGradient(g, bx, by, tw + 20.0F, bh, 9.0F, Col.alpha(0xFF2A1A52, 0.92F * a), Col.alpha(0xFF160C30, 0.92F * a));
        Gfx.roundOutline(g, bx, by, tw + 20.0F, bh, 9.0F, 0.6F, Col.alpha(0xFFFFFFFF, 0.15F * a));
        Gfx.text(g, title, Ui.FB, bx + 10.0F, by + 6.0F, 9.5F, Col.alpha(0xFFFFFFFF, a));
        if (sub != null) {
            Gfx.text(g, sub, Ui.F, bx + 10.0F, by + 18.0F, 7.5F, Col.alpha(0xFFC9B8F0, a));
        }
    }

    // ------------------------------------------------------------------ başlık ve çalan şarkı

    private void renderHeader(GuiGraphics g, float t, float dt, float a, double mx, double my, int acc) {
        float ha = a * TitleScene.ease(TitleScene.clamp((t - 0.1F) / 0.6F));
        float hx = 14.0F + this.w + 16.0F + (1.0F - ha) * -12.0F;
        float hy = 16.0F;
        float size = 28.0F;
        float lw = Gfx.textWidth("LYRICS", Ui.FB, size);
        Gfx.blob(g, hx + lw, hy + 14.0F, 90.0F, Col.alpha(acc, 0.12F * ha));
        Gfx.text(g, "LYRICS", Ui.FB, hx + 1.0F, hy + 2.0F, size, Col.alpha(0xFF0A0418, 0.45F * ha));
        Gfx.text(g, "FLOW", Ui.FB, hx + lw + 1.0F, hy + 2.0F, size, Col.alpha(0xFF0A0418, 0.45F * ha));
        Gfx.text(g, "LYRICS", Ui.FB, hx, hy, size, Col.alpha(0xFFFFFFFF, ha));
        Gfx.text(g, "FLOW", Ui.FB, hx + lw, hy, size, Col.alpha(Col.lerp(acc, 0xFFFFFFFF, 0.25F), ha));

        java.util.Arrays.fill(this.ctlX, 0.0F);
        MediaManager mm = MediaManager.get();
        Track tr = mm.track();
        float ny = hy + size + 6.0F;
        if (tr == null) {
            Gfx.text(g, "v1.1 · Minecraft 1.21.11", Ui.F, hx + 1.0F, ny, 8.0F, Col.alpha(0xFFB9B0DA, ha));
            return;
        }

        Icons.draw(g, "notes", hx + 5.0F, ny + 4.0F, 10.0F, Col.alpha(0xFFE0D0FF, ha));
        String s = (tr.title == null ? "" : tr.title) + (tr.artist == null || tr.artist.isBlank() ? "" : " — " + tr.artist);
        Gfx.text(g, Gfx.ellipsize(s, Ui.F, 8.5F, 210.0F), Ui.F, hx + 14.0F, ny, 8.5F, Col.alpha(0xFFD9CCFF, ha));
        // ilerleme çubuğu ve küçük kontroller
        float py = ny + 15.0F;
        float pw = 120.0F;
        float prog = tr.durationMs > 0L ? TitleScene.clamp((float)mm.position() / tr.durationMs) : 0.0F;
        Gfx.round(g, hx + 1.0F, py, pw, 2.5F, 1.25F, Col.alpha(0xFFFFFFFF, 0.15F * ha));
        Gfx.gradientH(g, hx + 1.0F, py, pw * prog, 2.5F, Col.alpha(0xFFC59BFF, ha), Col.alpha(0xFFFF8FD8, ha));
        Gfx.circle(g, hx + 1.0F + pw * prog, py + 1.25F, 2.8F, Col.alpha(0xFFFFFFFF, ha));
        String[] ic = {"prev", mm.isPlaying() ? "pause" : "play", "next"};
        this.ctlY = py + 1.25F;
        for (int i = 0; i < 3; i++) {
            float bx = hx + pw + 16.0F + i * 15.0F;
            this.ctlX[i] = bx;
            boolean over = Math.hypot(mx - bx, my - this.ctlY) < 7.0;
            this.ctlHover[i] += ((over ? 1.0F : 0.0F) - this.ctlHover[i]) * Math.min(1.0F, dt * 14.0F);
            Gfx.circle(g, bx, this.ctlY, 6.5F, Col.alpha(0xFFFFFFFF, 0.14F * this.ctlHover[i] * ha));
            Icons.draw(g, ic[i], bx, this.ctlY, 7.5F, Col.alpha(0xFFFFFFFF, (0.6F + 0.4F * this.ctlHover[i]) * ha));
        }
    }

    // ------------------------------------------------------------------ giriş

    private int itemAt(double mx, double my) {
        float cx = this.x + this.w / 2.0F;
        for (int i = 0; i < this.items.size(); i++) {
            if (Math.abs(mx - cx) < this.w / 2.0F && Math.abs(my - this.slotY[i]) < this.step / 2.0F) {
                return i;
            }
        }

        return -1;
    }

    /** Çubuğa ya da başlıktaki düğmelere tıklandıysa işler ve true döner (vmx, vmy sanal birim). */
    boolean click(double vmx, double vmy) {
        double mx = vmx / this.ui;
        double my = vmy / this.ui;
        float cx = this.x + this.w / 2.0F;
        int i = this.itemAt(mx, my);
        if (i >= 0) {
            this.activate(i);
            return true;
        }

        if (Math.hypot(mx - cx, my - this.discordY) < 11.0) {
            UiSounds.play(UiSounds.CLICK, 1.0F);
            if (this.onDiscord != null) {
                this.onDiscord.run();
            }

            return true;
        }

        MediaManager mm = MediaManager.get();
        if (Math.hypot(mx - cx, my - this.albumY) < 12.0) {
            if (mm.track() != null) {
                UiSounds.play(UiSounds.CLICK, 1.0F);
                mm.playPause();
            }

            return true;
        }

        if (mm.track() != null) {
            for (int k = 0; k < 3; k++) {
                if (this.ctlX[k] != 0.0F && Math.hypot(mx - this.ctlX[k], my - this.ctlY) < 7.5) {
                    UiSounds.play(UiSounds.CLICK, 1.0F);
                    if (k == 0) {
                        mm.previous();
                    } else if (k == 1) {
                        mm.playPause();
                    } else {
                        mm.next();
                    }

                    return true;
                }
            }
        }

        return Ui.inside(mx, my, this.x, this.y, this.w, this.h);
    }

    void activate(int i) {
        UiSounds.play(UiSounds.CLICK, 1.0F);
        this.selected = i;
        this.items.get(i).action().run();
    }

    boolean contains(double vmx, double vmy) {
        return Ui.inside(vmx / this.ui, vmy / this.ui, this.x, this.y, this.w, this.h);
    }

    void move(int d) {
        this.selected = Math.floorMod(this.selected + d, this.items.size());
        this.movedAt = System.nanoTime();
        UiSounds.play(UiSounds.HOVER, 1.0F);
    }
}
