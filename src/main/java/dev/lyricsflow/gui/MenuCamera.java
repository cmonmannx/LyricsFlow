package dev.lyricsflow.gui;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * LyricsFlow menüsü dünyadayken açıkken kamerayı karakterin önüne alır:
 * karakter ekranın solunda, menü sağında durur. Kapanınca eski kamera geri gelir.
 * Kameranın konumu {@code CameraMixin} içinde ayarlanır.
 */
public final class MenuCamera {
    /** Karakterle kamera arası mesafe (blok). Vanilla üçüncü şahıs 4. */
    public static final float DISTANCE = 3.2F;
    /** Açılırken kameranın başladığı mesafe; buradan DISTANCE'a uzaklaşır. */
    public static final float START_DISTANCE = 2.0F;
    /** Kameranın baktığı yükseklik, karakter boyunun oranı olarak (göğüs hizası). */
    public static final float LOOK_HEIGHT = 0.55F;
    /** Kameranın hafif aşağı bakışı (derece). */
    public static final float PITCH = 6.0F;
    /** Karakterin ekranda duracağı yatay konum (0 = sol kenar, 1 = sağ kenar); sağ taraf menüye kalır. */
    public static final float SCREEN_X = 0.22F;
    private static final float ANIM_SECONDS = 0.55F;

    private static boolean active;
    private static long openedAt;
    private static CameraType previous;

    private MenuCamera() {
    }

    /**
     * Karakteri ekranda SCREEN_X'e getirmek için kameranın dönmesi gereken açı (derece).
     * FOV ve pencere oranına göre hesaplanır; artı yön karakteri sola kaydırır.
     */
    public static float sideYaw(Minecraft mc) {
        double aspect = (double)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        double halfV = Math.toRadians(mc.options.fov().get() / 2.0);
        double ndc = 1.0 - 2.0 * SCREEN_X;
        return (float)Math.toDegrees(Math.atan(ndc * Math.tan(halfV) * aspect));
    }

    public static boolean active() {
        return active;
    }

    /** 0 → 1: açılış animasyonunun ilerlemesi (easeOutCubic). */
    public static float progress() {
        if (!active) {
            return 0.0F;
        }

        float t = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / 1000.0F / ANIM_SECONDS);
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    public static void open(Minecraft mc) {
        if (active || mc.level == null || mc.player == null) {
            return;
        }

        // freelook açıksa önce kapat: yoksa menü kamerası freelook'un geçici görünümünü "eski kamera" sanar
        dev.lyricsflow.fx.Freelook.cancel(mc);
        active = true;
        dev.lyricsflow.anim.MenuPose.reset();
        openedAt = System.currentTimeMillis();
        previous = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    }

    public static void close(Minecraft mc) {
        if (!active) {
            return;
        }

        active = false;
        dev.lyricsflow.anim.MenuStage.clear();
        if (previous != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
            mc.options.setCameraType(previous);
        }

        previous = null;
    }
}
