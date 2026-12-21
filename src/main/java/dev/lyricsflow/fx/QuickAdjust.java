package dev.lyricsflow.fx;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.gui.Ui;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.render.Themes;
import dev.lyricsflow.util.Col;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Oyun içi hızlı ayar: farenin orta tuşunu basılı tutup tekerleği çevirerek eldeki eşyaların boyutunu
 * ve FOV'u menüye girmeden ayarlarsın.
 * <ul>
 *   <li>Orta tuş basılıyken teker: seçili ayarı değiştirir.</li>
 *   <li>Orta tuş basılıyken sol tık: sıradaki ayara geçer (sağ el, sol el, FOV, el FOV'u).</li>
 *   <li>Orta tuş basılıyken sağ tık: seçili ayarı sıfırlar.</li>
 *   <li>Kısa orta tık (teker çevrilmeden): normal orta tık gibi çalışır (blok seçme).</li>
 * </ul>
 */
public final class QuickAdjust {
    public static final String[] TARGETS = {"right", "left", "fov", "hand_fov"};
    private static final long TAP_MS = 300L;

    private static boolean held;
    private static boolean used;
    private static boolean changed;
    private static long pressedAt;
    private static double scrollAcc;
    private static float shown;
    private static long lastNs;
    private static long bumpAt;

    private QuickAdjust() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    private static boolean usable(Minecraft mc) {
        return c().enabled && c().quickAdjust && mc.screen == null && mc.getOverlay() == null && mc.player != null;
    }

    private static int target() {
        return Math.floorMod(c().quickTarget, TARGETS.length);
    }

    /** Hızlı ayar tuşu bu fare tuşuna mı atanmış (Kontroller'den değiştirilebilir). */
    private static boolean isOurMouse(int button) {
        if (dev.lyricsflow.Keys.quickAdjust == null) {
            return false;
        }

        InputConstants.Key k = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(dev.lyricsflow.Keys.quickAdjust);
        return k.getType() == InputConstants.Type.MOUSE && k.getValue() == button;
    }

    /** Aç / kapa: basınca açılır, tekrar basınca kapanır. */
    public static void toggle(Minecraft mc) {
        if (held) {
            finish();
        } else if (usable(mc)) {
            held = true;
            used = false;
            changed = false;
            scrollAcc = 0.0;
            pressedAt = Util.getMillis();
        }
    }

    /** Klavyeye atandıysa: oyun adımında tuş basışlarını işler. */
    private static void keyTicks(Minecraft mc) {
        if (dev.lyricsflow.Keys.quickAdjust == null) {
            return;
        }

        while (dev.lyricsflow.Keys.quickAdjust.consumeClick()) {
            if (!isOurMouse(2) && !isOurMouse(3) && !isOurMouse(4)) {
                toggle(mc);
            }
        }
    }

    /** Fare tuşu. true dönerse olay oyuna iletilmez. */
    public static boolean button(Minecraft mc, int button, boolean press) {
        if (isOurMouse(button)) {
            if (press && (held || usable(mc))) {
                toggle(mc);
                return true;
            }

            return held;
        }

        if (held && press && (button == 0 || button == 1)) {
            used = true;
            if (button == 0) {
                c().quickTarget = (target() + 1) % TARGETS.length;
            } else {
                reset(target());
            }

            changed = true;
            bumpAt = Util.getMillis();
            return true;
        }

        return false;
    }

    /** Tekerlek. true dönerse hotbar kaymaz. */
    public static boolean scroll(Minecraft mc, double dy) {
        if (!held || mc.screen != null) {
            return false;
        }

        scrollAcc += dy;
        while (Math.abs(scrollAcc) >= 1.0) {
            int dir = scrollAcc > 0.0 ? 1 : -1;
            scrollAcc -= dir;
            step(dir);
            used = true;
            changed = true;
            bumpAt = Util.getMillis();
        }

        return true;
    }

    private static float scaleStep(float v, int dir) {
        return Mth.clamp(Math.round((v + dir * 0.05F) * 20.0F) / 20.0F, 0.1F, 2.0F);
    }

    private static void step(int dir) {
        LFConfig cfg = c();
        switch (target()) {
            case 0 -> cfg.vmScaleRight = scaleStep(cfg.vmScaleRight, dir);
            case 1 -> cfg.vmScaleLeft = scaleStep(cfg.vmScaleLeft, dir);
            case 2 -> {
                if (!cfg.fovOn) {
                    cfg.fovOn = true;
                    cfg.fov = Minecraft.getInstance().options.fov().get();
                }

                cfg.fov = Mth.clamp(cfg.fov + dir * 2, 30, 150);
            }
            default -> {
                if (!cfg.handFovOn) {
                    cfg.handFovOn = true;
                    cfg.handFov = 70;
                }

                cfg.handFov = Mth.clamp(cfg.handFov + dir * 2, 30, 130);
            }
        }
    }

    private static void reset(int t) {
        LFConfig cfg = c();
        switch (t) {
            case 0 -> cfg.vmScaleRight = 1.0F;
            case 1 -> cfg.vmScaleLeft = 1.0F;
            case 2 -> cfg.fovOn = false;
            default -> cfg.handFovOn = false;
        }
    }

    private static void finish() {
        held = false;
        if (changed) {
            ConfigManager.save();
            changed = false;
        }
    }

    public static void tick(Minecraft mc) {
        if (held && !usable(mc)) {
            finish();
        }

        keyTicks(mc);
    }

    private static String value(int t) {
        LFConfig cfg = c();
        return switch (t) {
            case 0 -> Math.round(cfg.vmScaleRight * 100.0F) + "%";
            case 1 -> Math.round(cfg.vmScaleLeft * 100.0F) + "%";
            case 2 -> cfg.fovOn ? cfg.fov + "°" : Ui.tr("lyricsflow.quick.normal");
            default -> cfg.handFovOn ? cfg.handFov + "°" : Ui.tr("lyricsflow.quick.normal");
        };
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = lastNs == 0L ? 0.0F : Math.min(0.1F, (now - lastNs) / 1.0E9F);
        lastNs = now;
        shown = Mth.clamp(shown + (held ? dt * 8.0F : -dt * 6.0F), 0.0F, 1.0F);
        if (shown <= 0.0F || mc.options.hideGui || mc.player == null) {
            return;
        }

        float a = shown * shown * (3.0F - 2.0F * shown);
        float sw = g.guiWidth();
        float sh = g.guiHeight();
        int sel = target();
        float pillW = 58.0F;
        float pillH = 30.0F;
        float gap = 5.0F;
        float total = TARGETS.length * pillW + (TARGETS.length - 1) * gap;
        float px = (sw - total) / 2.0F;
        float py = sh * 0.64F + (1.0F - a) * 8.0F;
        Gfx.round(g, px - 7.0F, py - 7.0F, total + 14.0F, pillH + 27.0F, 10.0F, Col.alpha(0xE0101018, a));
        float bump = Mth.clamp(1.0F - (Util.getMillis() - bumpAt) / 220.0F, 0.0F, 1.0F);
        for (int i = 0; i < TARGETS.length; i++) {
            float x = px + i * (pillW + gap);
            boolean on = i == sel;
            int bg = on ? Themes.accent() : 0xFF26262F;
            Gfx.round(g, x, py, pillW, pillH, 7.0F, Col.alpha(bg, a * (on ? 0.95F : 0.9F)));
            String label = Ui.tr("lyricsflow.quick." + TARGETS[i]);
            float lw = Gfx.textWidth(label, Ui.F, 6.6F);
            Gfx.text(g, label, Ui.F, x + (pillW - lw) / 2.0F, py + 5.0F, 6.6F, Col.alpha(on ? 0xFFFFFFFF : 0xFF9A9AA8, a));
            String v = value(i);
            float size = 9.0F + (on ? bump * 1.6F : 0.0F);
            float vw = Gfx.textWidth(v, Ui.FB, size);
            Gfx.text(g, v, Ui.FB, x + (pillW - vw) / 2.0F, py + 15.0F - (size - 9.0F) / 2.0F, size, Col.alpha(0xFFFFFFFF, a));
        }

        String hint = Ui.tr("lyricsflow.quick.hint");
        float hw = Gfx.textWidth(hint, Ui.F, 6.2F);
        Gfx.text(g, hint, Ui.F, (sw - hw) / 2.0F, py + pillH + 6.0F, 6.2F, Col.alpha(0xFFB4B4C0, a));
    }
}
