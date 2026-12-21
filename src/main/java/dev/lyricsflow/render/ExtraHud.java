package dev.lyricsflow.render;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.gui.CoverArt;
import dev.lyricsflow.gui.HudEditorScreen;
import dev.lyricsflow.gui.Icons;
import dev.lyricsflow.gui.Ui;
import dev.lyricsflow.gui.UiSounds;
import dev.lyricsflow.lyrics.Lyrics;
import dev.lyricsflow.media.AppVolume;
import dev.lyricsflow.media.MediaManager;
import dev.lyricsflow.media.Track;
import dev.lyricsflow.util.Anim;
import dev.lyricsflow.util.Col;
import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;

public final class ExtraHud {
    public static final int KEYS = 0;
    public static final int CPS = 1;
    public static final int PLAYER = 2;
    static final float[][] BOX = new float[3][4];
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean wasL;
    private static boolean wasR;
    private static final ExtraHud.Key[][] ROWS = new ExtraHud.Key[][]{
        {
                new ExtraHud.Key("Esc", 256, 1.0F),
                new ExtraHud.Key("1", 49, 1.0F),
                new ExtraHud.Key("2", 50, 1.0F),
                new ExtraHud.Key("3", 51, 1.0F),
                new ExtraHud.Key("4", 52, 1.0F),
                new ExtraHud.Key("5", 53, 1.0F)
        },
        {
                new ExtraHud.Key("Tab", 258, 1.45F),
                new ExtraHud.Key("Q", 81, 1.0F),
                new ExtraHud.Key("W", 87, 1.0F),
                new ExtraHud.Key("E", 69, 1.0F),
                new ExtraHud.Key("R", 82, 1.0F),
                new ExtraHud.Key("T", 84, 1.0F)
        },
        {
                new ExtraHud.Key("Caps", 280, 1.7F),
                new ExtraHud.Key("A", 65, 1.0F),
                new ExtraHud.Key("S", 83, 1.0F),
                new ExtraHud.Key("D", 68, 1.0F),
                new ExtraHud.Key("F", 70, 1.0F),
                new ExtraHud.Key("G", 71, 1.0F)
        },
        {
                new ExtraHud.Key("Shift", 340, 2.2F),
                new ExtraHud.Key("Z", 90, 1.0F),
                new ExtraHud.Key("X", 88, 1.0F),
                new ExtraHud.Key("C", 67, 1.0F),
                new ExtraHud.Key("V", 86, 1.0F)
        },
        {new ExtraHud.Key("Ctrl", 341, 1.45F), new ExtraHud.Key("Alt", 342, 1.45F), new ExtraHud.Key("", 32, 3.85F)}
    };
    private static final float[] KEY_ANIM = new float[64];
    private static float mouseL;
    private static float mouseR;
    private static float barAnim;
    private static final float[] EQ = new float[3];
    private static final float[] SEEK = new float[4];
    private static final float[] VOL = new float[4];
    private static final float[][] BTN = new float[4][4];
    static int dragging = -1;
    private static double grabX;
    private static double grabY;
    private static boolean volDrag;

    private ExtraHud() {
    }

    static boolean round() {
        return ConfigManager.get().hudRound;
    }

    static String font() {
        LFConfig c = ConfigManager.get();
        if (!c.hudRound) {
            return "minecraft";
        } else {
            return c.font != null && !c.font.isEmpty() ? c.font : "righteous";
        }
    }

    static int color() {
        LFConfig c = ConfigManager.get();
        int main = Themes.current().main() | 0xFF000000;
        if (c.hudColorMode == 1) {
            int v = CoverArt.vivid();
            if (v != 0) {
                return v | 0xFF000000;
            }
        }

        return main;
    }

    static int bg() {
        return round() ? -436207616 | Ui.BG & 16777215 : -1879048192;
    }

    static float rad(float r) {
        return round() ? r : 0.0F;
    }

    static int onColor(int c) {
        float l = (0.299F * (c >> 16 & 0xFF) + 0.587F * (c >> 8 & 0xFF) + 0.114F * (c & 0xFF)) / 255.0F;
        return l > 0.6F ? -15593448 : -1;
    }

    static boolean chatOpen() {
        return Minecraft.getInstance().screen instanceof ChatScreen;
    }

    static void countClicks() {
        Minecraft mc = Minecraft.getInstance();
        long w = mc.getWindow().handle();
        boolean l = mc.screen == null && GLFW.glfwGetMouseButton(w, 0) == 1;
        boolean r = mc.screen == null && GLFW.glfwGetMouseButton(w, 1) == 1;
        long now = System.currentTimeMillis();
        if (l && !wasL) {
            LEFT.addLast(now);
        }

        if (r && !wasR) {
            RIGHT.addLast(now);
        }

        wasL = l;
        wasR = r;

        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000L) {
            LEFT.pollFirst();
        }

        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000L) {
            RIGHT.pollFirst();
        }
    }

    public static void render(GuiGraphics g, DeltaTracker tick) {
        Minecraft mc = Minecraft.getInstance();
        LFConfig c = ConfigManager.get();
        if (c.enabled && mc.level != null && mc.player != null && !mc.options.hideGui && !Hud.hideForScreenshot) {
            if (c.hudKeys || c.hudCps || c.hudPlayer) {
                Anim.frame();
                countClicks();
                double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
                double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
                boolean edit = chatOpen();
                if (c.hudKeys) {
                    keys(g, c, edit);
                }

                if (c.hudCps) {
                    cps(g, c);
                }

                if (c.hudPlayer) {
                    player(g, c, edit, mx, my);
                }

                if (edit) {
                    for (int i = 0; i < 3; i++) {
                        if (on(c, i)) {
                            float[] b = BOX[i];
                            boolean over = Gfx_inside(mx, my, b);
                            Gfx.roundOutline(
                                g,
                                b[0] - 2.0F,
                                b[1] - 2.0F,
                                b[2] + 4.0F,
                                b[3] + 4.0F,
                                rad(6.0F),
                                0.8F,
                                Col.alpha(!over && dragging != i ? 1442840575 : color(), 1.0F)
                            );
                        }
                    }
                }
            }
        }
    }

    public static void renderPreview(GuiGraphics g, double mx, double my) {
        LFConfig c = ConfigManager.get();
        countClicks();
        keys(g, c, true);
        cps(g, c);
        player(g, c, true, mx, my);
    }

    static boolean on(LFConfig c, int i) {
        return i == 0 ? c.hudKeys : (i == 1 ? c.hudCps : c.hudPlayer);
    }

    static boolean Gfx_inside(double mx, double my, float[] b) {
        return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
    }

    private static float place(float frac, float def, float size, float screen) {
        float v = frac < 0.0F ? def : frac * screen;
        return Math.max(1.0F, Math.min(screen - size - 1.0F, v));
    }

    static void keys(GuiGraphics g, LFConfig c, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        float s = c.keysScale;
        float u = 13.0F * s;
        float gap = 2.0F * s;
        float kbW = 0.0F;

        for (ExtraHud.Key[] row : ROWS) {
            float w = 0.0F;

            for (ExtraHud.Key k : row) {
                w += k.w * u + gap;
            }

            kbW = Math.max(kbW, w - gap);
        }

        float H = ROWS.length * (u + gap) - gap;
        float mouseW = 19.0F * s;
        float mouseH = 3.0F * (u + gap);
        float W = kbW + 6.0F * s + mouseW;
        float x0 = place(c.keysX, 4.0F, W, g.guiWidth());
        float y0 = place(c.keysY, 16.0F, H, g.guiHeight());
        BOX[0] = new float[]{x0, y0, W, H};
        long win = mc.getWindow().handle();
        boolean playing = mc.screen == null || preview;
        int col = color();
        String f = font();
        int idx = 0;
        float y = y0;

        for (ExtraHud.Key[] row : ROWS) {
            float x = x0;

            for (ExtraHud.Key k : row) {
                float w = k.w * u + (k.w - 1.0F) * 0.0F;
                boolean down = playing && InputConstants.isKeyDown(mc.getWindow(), k.code);
                KEY_ANIM[idx] = Anim.approach(KEY_ANIM[idx], down ? 1.0F : 0.0F, down ? 30.0F : 10.0F);
                float p = KEY_ANIM[idx];
                int fill = Col.lerp(bg(), col, p);
                Gfx.round(g, x, y, w, u, rad(3.0F * s), Col.alpha(fill, 1.0F));
                if (round()) {
                    Gfx.roundOutline(g, x, y, w, u, rad(3.0F * s), 0.5F, Col.alpha(822083583, 1.0F - p));
                }

                if (!k.label.isEmpty()) {
                    float ts = (k.label.length() > 1 ? 5.4F : 7.0F) * s;
                    int tc = Col.lerp(-1514251, onColor(col), p);
                    Gfx.textCentered(g, k.label, f, x + w / 2.0F, y + (u - ts) / 2.0F + (f.equals("minecraft") ? 0.6F * s : 0.0F), ts, tc);
                }

                x += w + gap;
                idx++;
            }

            y += u + gap;
        }

        float mx0 = x0 + kbW + 6.0F * s;
        float my0 = y0 + (H - mouseH) / 2.0F;
        boolean l = playing && GLFW.glfwGetMouseButton(win, 0) == 1;
        boolean r = playing && GLFW.glfwGetMouseButton(win, 1) == 1;
        mouseL = Anim.approach(mouseL, l ? 1.0F : 0.0F, l ? 30.0F : 10.0F);
        mouseR = Anim.approach(mouseR, r ? 1.0F : 0.0F, r ? 30.0F : 10.0F);
        float mr = rad(mouseW / 2.0F);
        Gfx.round(g, mx0, my0, mouseW, mouseH, mr, bg());
        float bh = mouseH * 0.42F;
        int sx0 = (int)Math.floor(mx0);
        int sy0 = (int)Math.floor(my0);
        g.enableScissor(sx0, sy0, (int)Math.ceil(mx0 + mouseW / 2.0F - 0.6F * s), (int)Math.ceil(my0 + bh));
        Gfx.round(g, mx0, my0, mouseW, mouseH, mr, Col.alpha(col, mouseL));
        g.disableScissor();
        g.enableScissor((int)Math.floor(mx0 + mouseW / 2.0F + 0.6F * s), sy0, (int)Math.ceil(mx0 + mouseW), (int)Math.ceil(my0 + bh));
        Gfx.round(g, mx0, my0, mouseW, mouseH, mr, Col.alpha(col, mouseR));
        g.disableScissor();
        Gfx.rect(g, mx0 + mouseW / 2.0F - 0.5F * s, my0 + 2.0F * s, 1.0F * s, bh - 2.0F * s, 1090519039);
        Gfx.rect(g, mx0 + 3.0F * s, my0 + bh, mouseW - 6.0F * s, 0.8F * s, 1090519039);
        Gfx.round(g, mx0 + mouseW / 2.0F - 1.8F * s, my0 + bh * 0.3F, 3.6F * s, bh * 0.4F, rad(1.8F * s), Ui.BTN);
        if (round()) {
            Gfx.roundOutline(g, mx0, my0, mouseW, mouseH, mr, 0.6F, 1090519039);
        }
    }

    static void cps(GuiGraphics g, LFConfig c) {
        float s = c.cpsScale;
        String f = font();
        float ts = 8.0F * s;
        String ls = Integer.toString(LEFT.size());
        String rs = Integer.toString(RIGHT.size());
        String mid = "  |  ";
        String tail = "  CPS";
        float w = Gfx.textWidth(ls + mid + rs + tail, f, ts) + 14.0F * s;
        float h = 15.0F * s;
        float x = place(c.cpsX, (g.guiWidth() - w) / 2.0F, w, g.guiWidth());
        float y = place(c.cpsY, g.guiHeight() - 74.0F, h, g.guiHeight());
        BOX[1] = new float[]{x, y, w, h};
        Gfx.round(g, x, y, w, h, rad(h / 2.0F), bg());
        if (round()) {
            Gfx.roundOutline(g, x, y, w, h, rad(h / 2.0F), 0.5F, 1090519039);
        }

        int col = color();
        float tx = x + 7.0F * s;
        float ty = y + (h - ts) / 2.0F + (f.equals("minecraft") ? 0.8F * s : 0.0F);
        tx += Gfx.text(g, ls, f, tx, ty, ts, -1);
        tx += Gfx.text(g, mid, f, tx, ty, ts, -7699544);
        tx += Gfx.text(g, rs, f, tx, ty, ts, -1);
        Gfx.text(g, tail, f, tx, ty, ts, col);
    }

    static void player(GuiGraphics g, LFConfig c, boolean edit, double mx, double my) {
        MediaManager mm = MediaManager.get();
        Track t = mm.track();
        float s = c.playerScale;
        String f = font();
        boolean mcf = f.equals("minecraft");
        float W = 190.0F * s;
        float H1 = 56.0F * s;
        Lyrics lyr = mm.lyrics();
        long pos = mm.position();
        boolean lines = c.hudPlayerLyrics && lyr != null && c.lyricsOn;
        float lineH = 11.0F * s;
        float H2 = lines ? lineH * 3.0F + 10.0F * s : 0.0F;
        float H3 = edit ? 20.0F * s : 0.0F;
        float H = H1 + (lines ? 4.0F * s + H2 : 0.0F) + (edit ? 4.0F * s + H3 : 0.0F);
        float x = place(c.playerX, g.guiWidth() - W - 4.0F, W, g.guiWidth());
        float y = place(c.playerY, 4.0F, H, g.guiHeight());
        BOX[2] = new float[]{x, y, W, H};
        int col = color();
        float r = rad(6.0F * s);
        Gfx.round(g, x, y, W, H1, r, bg());
        if (round()) {
            Gfx.roundOutline(g, x, y, W, H1, r, 0.5F, 1090519039);
        }

        Gfx.rect(g, x, y + (round() ? r * 0.6F : 0.0F), 2.0F * s, H1 - (round() ? r * 1.2F : 0.0F), col);
        float cs = 42.0F * s;
        float cx = x + 8.0F * s;
        float cy = y + (H1 - cs) / 2.0F;
        if (t != null && CoverArt.ready()) {
            CoverArt.draw(g, cx, cy, cs, 1.0F);
        } else {
            Gfx.round(g, cx, cy, cs, cs, rad(4.0F * s), Ui.BTN);
            Icons.draw(g, "music", cx + cs / 2.0F, cy + cs / 2.0F, cs * 0.4F, -7699544);
        }

        float tx = cx + cs + 8.0F * s;
        float tw = x + W - 8.0F * s - tx;
        String title = t != null ? t.title : Ui_tr("lyricsflow.hud.nothing");
        String artist = t != null ? t.artist : "LyricsFlow";
        Gfx.text(g, Gfx.ellipsize(title, f, 8.4F * s, tw - 16.0F * s), f, tx, cy + 1.0F * s + (mcf ? 0.6F * s : 0.0F), 8.4F * s, -1);
        Gfx.text(g, Gfx.ellipsize(artist, f, 7.0F * s, tw * 0.6F), f, tx, cy + 14.0F * s + (mcf ? 0.6F * s : 0.0F), 7.0F * s, -6646859);
        long dur = t != null ? t.durationMs : 0L;
        long p = Math.max(0L, Math.min(dur, pos));
        String time = fmt(p) + " / " + (dur > 0L ? fmt(dur) : "--:--");
        float timeW = Gfx.textWidth(time, f, 6.6F * s);
        Gfx.text(g, time, f, x + W - 8.0F * s - timeW, cy + 14.4F * s + (mcf ? 0.6F * s : 0.0F), 6.6F * s, -7699544);
        boolean playing = t != null && t.playing;
        double now = Anim.seconds();

        for (int i = 0; i < 3; i++) {
            float target = playing ? 0.3F + 0.7F * (float)Math.abs(Math.sin(now * (3.3 + i * 1.9) + i)) : 0.2F;
            EQ[i] = Anim.approach(EQ[i], target, 12.0F);
            float bh = Math.max(1.5F * s, EQ[i] * 7.0F * s);
            Gfx.rect(g, x + W - 15.0F * s + i * 3.0F * s, cy + 8.0F * s - bh, 2.0F * s, bh, col);
        }

        float px0 = tx;
        float pw = x + W - 8.0F * s - tx;
        float py = cy + cs - 5.0F * s;
        float frac = dur > 0L ? (float)p / (float)dur : 0.0F;
        barAnim = Anim.approach(barAnim, frac, 10.0F);
        Gfx.round(g, px0, py, pw, 2.4F * s, rad(1.2F * s), 1090519039);
        Gfx.round(g, px0, py, pw * barAnim, 2.4F * s, rad(1.2F * s), col);
        Gfx.round(g, px0 + pw * barAnim - 2.0F * s, py - 0.8F * s, 4.0F * s, 4.0F * s, rad(2.0F * s), col);
        SEEK[0] = px0;
        SEEK[1] = py - 4.0F * s;
        SEEK[2] = pw;
        SEEK[3] = 10.0F * s;
        float yy = y + H1 + 4.0F * s;
        if (lines) {
            Gfx.round(g, x, yy, W, H2, r, bg());
            if (round()) {
                Gfx.roundOutline(g, x, yy, W, H2, r, 0.5F, 1090519039);
            }

            Gfx.rect(g, x, yy + (round() ? r * 0.6F : 0.0F), 2.0F * s, H2 - (round() ? r * 1.2F : 0.0F), col);
            Lyrics.Line cur = lyr.lineAt(pos);
            if (cur == null) {
                cur = lyr.lastStartedBefore(pos);
            }

            int ci = cur != null ? cur.index : -1;

            for (int k = 0; k < 3; k++) {
                Lyrics.Line ln = lineAt(lyr, ci + k);
                if (ln != null) {
                    String text = Lyrics.show(ln.text);
                    float ts = 7.2F * s;
                    Gfx.text(
                        g,
                        Gfx.ellipsize(text, f, ts, W - 16.0F * s),
                        f,
                        x + 8.0F * s,
                        yy + 5.0F * s + k * lineH + (mcf ? 0.6F * s : 0.0F),
                        ts,
                        k == 0 ? col : -7699544
                    );
                }
            }

            yy += H2 + 4.0F * s;
        }

        if (edit) {
            Gfx.round(g, x, yy, W, H3, r, bg());
            if (round()) {
                Gfx.roundOutline(g, x, yy, W, H3, r, 0.5F, 1090519039);
            }

            String[] icons = new String[]{"prev", playing ? "pause" : "play", "next", mm.repeat() == 1 ? "repeat_one" : "repeat"};

            for (int i = 0; i < 4; i++) {
                float bx = x + 8.0F * s + i * 18.0F * s;
                float by = yy + 2.0F * s;
                float bw = 16.0F * s;
                boolean over = mx >= bx && mx < bx + bw && my >= by && my < by + bw;
                boolean hot = i == 1 || i == 3 && mm.repeat() != 0;
                if (over || i == 1) {
                    Gfx.round(g, bx, by, bw, bw, rad(8.0F * s), i == 1 ? col : 822083583);
                }

                int ic = i == 1 ? onColor(col) : (hot ? -14756000 : -1514251);
                Icons.draw(g, icons[i], bx + bw / 2.0F, by + bw / 2.0F, 7.0F * s, ic);
                BTN[i][0] = bx;
                BTN[i][1] = by;
                BTN[i][2] = bw;
                BTN[i][3] = bw;
            }

            float vx = x + 8.0F * s + 72.0F * s + 6.0F * s;
            float vw = x + W - 10.0F * s - vx;
            float vy = yy + H3 / 2.0F - 1.2F * s;
            Icons.draw(g, "volume", vx + 4.0F * s, vy + 1.2F * s, 6.0F * s, -7699544);
            vx += 11.0F * s;
            vw -= 11.0F * s;
            float vol = AppVolume.get();
            Gfx.round(g, vx, vy, vw, 2.4F * s, rad(1.2F * s), 1090519039);
            if (vol >= 0.0F) {
                Gfx.round(g, vx, vy, vw * vol, 2.4F * s, rad(1.2F * s), col);
            }

            VOL[0] = vx;
            VOL[1] = vy - 5.0F * s;
            VOL[2] = vw;
            VOL[3] = 12.0F * s;
        }
    }

    private static Lyrics.Line lineAt(Lyrics l, int i) {
        return i >= 0 && l.lines != null && i < l.lines.size() ? l.lines.get(i) : null;
    }

    private static String fmt(long ms) {
        long sec = Math.max(0L, ms / 1000L);
        return sec / 60L + ":" + String.format("%02d", sec % 60L);
    }

    private static String Ui_tr(String k) {
        return I18n.get(k);
    }

    public static boolean press(double mx, double my, int button) {
        LFConfig c = ConfigManager.get();
        if (c.enabled && button == 0) {
            MediaManager mm = MediaManager.get();
            if (c.hudPlayer) {
                for (int i = 0; i < 4; i++) {
                    if (Gfx_inside(mx, my, BTN[i])) {
                        switch (i) {
                            case 0:
                                mm.previous();
                                break;
                            case 1:
                                mm.playPause();
                                break;
                            case 2:
                                mm.next();
                                break;
                            default:
                                mm.cycleRepeat();
                        }

                        UiSounds.play(UiSounds.CLICK, 1.0F);
                        return true;
                    }
                }

                Track t = mm.track();
                if (t != null && t.durationMs > 0L && Gfx_inside(mx, my, SEEK)) {
                    mm.seek((long)(Math.max(0.0, Math.min(1.0, (mx - SEEK[0]) / SEEK[2])) * t.durationMs));
                    return true;
                }

                if (Gfx_inside(mx, my, VOL)) {
                    volDrag = true;
                    AppVolume.set((float)Math.max(0.0, Math.min(1.0, (mx - VOL[0]) / VOL[2])));
                    return true;
                }
            }

            for (int i = 2; i >= 0; i--) {
                if ((on(c, i) || Minecraft.getInstance().screen instanceof HudEditorScreen) && Gfx_inside(mx, my, BOX[i])) {
                    dragging = i;
                    grabX = mx - BOX[i][0];
                    grabY = my - BOX[i][1];
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public static boolean drag(double mx, double my) {
        if (volDrag) {
            AppVolume.set((float)Math.max(0.0, Math.min(1.0, (mx - VOL[0]) / VOL[2])));
            return true;
        }

        if (dragging < 0) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        float sw = mc.getWindow().getGuiScaledWidth();
        float sh = mc.getWindow().getGuiScaledHeight();
        float[] b = BOX[dragging];
        double nx = mx - grabX;
        double ny = my - grabY;
        if (Math.abs(nx + b[2] / 2.0F - sw / 2.0F) < 5.0) {
            nx = sw / 2.0F - b[2] / 2.0F;
        }

        float fx = (float)Math.max(0.0, Math.min(1.0, nx / sw));
        float fy = (float)Math.max(0.0, Math.min(1.0, ny / sh));
        LFConfig c = ConfigManager.get();
        switch (dragging) {
            case 0:
                c.keysX = fx;
                c.keysY = fy;
                break;
            case 1:
                c.cpsX = fx;
                c.cpsY = fy;
                break;
            default:
                c.playerX = fx;
                c.playerY = fy;
        }

        return true;
    }

    public static boolean release() {
        boolean was = dragging >= 0 || volDrag;
        dragging = -1;
        volDrag = false;
        if (was) {
            ConfigManager.save();
        }

        return was;
    }

    public static boolean scroll(double mx, double my, double v) {
        LFConfig c = ConfigManager.get();

        for (int i = 2; i >= 0; i--) {
            if ((on(c, i) || Minecraft.getInstance().screen instanceof HudEditorScreen) && Gfx_inside(mx, my, BOX[i])) {
                float d = (float)v * 0.05F;
                switch (i) {
                    case 0:
                        c.keysScale = Math.max(0.5F, Math.min(2.5F, c.keysScale + d));
                        break;
                    case 1:
                        c.cpsScale = Math.max(0.5F, Math.min(2.5F, c.cpsScale + d));
                        break;
                    default:
                        c.playerScale = Math.max(0.5F, Math.min(2.0F, c.playerScale + d));
                }

                ConfigManager.save();
                return true;
            }
        }

        return false;
    }

    public static void resetPositions() {
        LFConfig c = ConfigManager.get();
        LFConfig d = new LFConfig();
        c.keysX = d.keysX;
        c.keysY = d.keysY;
        c.cpsX = d.cpsX;
        c.cpsY = d.cpsY;
        c.playerX = d.playerX;
        c.playerY = d.playerY;
        c.keysScale = d.keysScale;
        c.cpsScale = d.cpsScale;
        c.playerScale = d.playerScale;
    }

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof ChatScreen) {
                ScreenMouseEvents.allowMouseClick(screen).register((sc, e) -> !press(e.x(), e.y(), e.button()));
                ScreenMouseEvents.allowMouseDrag(screen).register((sc, e, dx, dy) -> !drag(e.x(), e.y()));
                ScreenMouseEvents.allowMouseRelease(screen).register((sc, e) -> !release());
                ScreenMouseEvents.allowMouseScroll(screen).register((sc, x, y, hh, v) -> !scroll(x, y, v));
            }
        });
    }

    private record Key(String label, int code, float w) {
    }
}
