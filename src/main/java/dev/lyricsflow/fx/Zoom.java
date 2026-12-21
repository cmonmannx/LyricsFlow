package dev.lyricsflow.fx;

import dev.lyricsflow.Keys;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Zoom: tuşa basılıyken (ya da aç/kapa) dünya FOV'u bölünür. Tekerlek yakınlığı değiştirir,
 * fare hassasiyeti yakınlıkla birlikte düşer, istenirse sinematik (yumuşak) kamera açılır.
 */
public final class Zoom {
    private static float cur = 1.0F;
    private static float level = 4.0F;
    private static boolean on;
    private static boolean toggled;
    private static boolean cinematicSet;
    private static boolean prevSmooth;
    private static long lastNs;

    private Zoom() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    private static boolean usable(Minecraft mc) {
        return c().enabled && c().zoomOn && mc.player != null && mc.screen == null && !dev.lyricsflow.gui.MenuCamera.active();
    }

    /** Aç/kapa modunda tuşa her basışta çağrılır. */
    public static void pressed() {
        toggled = !toggled;
    }

    public static void tick(Minecraft mc) {
        boolean want = false;
        if (usable(mc) && Keys.zoom != null) {
            want = c().zoomMode == 1 ? toggled : Keys.zoom.isDown();
        } else {
            toggled = false;
        }

        if (want && !on) {
            level = Mth.clamp(c().zoomLevel, 1.5F, 30.0F);
            if (c().zoomCinematic && mc.options != null) {
                prevSmooth = mc.options.smoothCamera;
                mc.options.smoothCamera = true;
                cinematicSet = true;
            }
        } else if (!want && on && cinematicSet && mc.options != null) {
            mc.options.smoothCamera = prevSmooth;
            cinematicSet = false;
        }

        on = want;
    }

    public static boolean active() {
        return on;
    }

    /** Kare başına: dünya FOV'unu o anki yakınlığa böler (yumuşak geçişli). */
    public static float fov(float fov) {
        long now = System.nanoTime();
        float dt = lastNs == 0L ? 0.0F : Math.min(0.1F, (now - lastNs) / 1.0E9F);
        lastNs = now;
        float target = on ? level : 1.0F;
        if (c().zoomSmooth) {
            // logaritmik yaklaşma: 2x→4x ile 4x→8x aynı hızda hissedilir
            float k = 1.0F - (float)Math.exp(-dt * 14.0F);
            cur = (float)Math.exp(Mth.lerp(k, Math.log(cur), Math.log(target)));
            if (Math.abs(cur - target) < 0.004F) {
                cur = target;
            }
        } else {
            cur = target;
        }

        return cur <= 1.001F ? fov : fov / cur;
    }

    /** Tekerlek: zoom açıkken yakınlığı değiştirir. true dönerse hotbar kaymaz. */
    public static boolean scroll(Minecraft mc, double dy) {
        if (!on || !c().zoomScroll || mc.screen != null || dy == 0.0) {
            return false;
        }

        level = Mth.clamp(level * (float)Math.pow(1.18, dy), 1.5F, 30.0F);
        return true;
    }

    /** Fare dönüşü çarpanı: yakınlaştıkça hassasiyet düşer. */
    public static double sens() {
        return c().zoomSens && cur > 1.001F ? 1.0 / cur : 1.0;
    }
}
