package dev.lyricsflow.fx;

import dev.lyricsflow.Keys;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Serbest bakış (freelook): tuş basılıyken fare yalnızca kamerayı döndürür, karakter baktığı ve
 * yürüdüğü yönde kalır. Bırakınca kamera yumuşakça karakterin bakışına geri döner.
 * Kamera açısı {@code CameraMixin}, fareyi yakalama {@code FreelookEntityMixin} içinde.
 */
public final class Freelook {
    public static final String[] VIEWS = {"back", "front", "first"};
    private static final float RETURN_SECONDS = 0.18F;

    private static boolean active;
    private static boolean returning;
    private static long returnStart;
    private static float yaw;
    private static float pitch;
    private static CameraType previous;
    private static CameraType set;

    private Freelook() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static boolean active() {
        return active;
    }

    /** Kamera bu karede freelook açısını mı kullanıyor (açık ya da geri dönüyor). */
    public static boolean controlsCamera() {
        return active || returning;
    }

    /** Her karede kamera kurulmadan önce: tuşu okur, açar/kapatır. */
    public static void update(Minecraft mc) {
        LFConfig cfg = c();
        LocalPlayer player = mc.player;
        if (player == null || !cfg.freelookOn || Keys.freelook == null) {
            if (active || returning) {
                cancel(mc);
            }

            return;
        }

        boolean want;
        if (cfg.freelookMode == 1) {
            want = active;
            while (Keys.freelook.consumeClick()) {
                want = mc.screen == null ? !want : want;
            }
        } else {
            while (Keys.freelook.consumeClick()) {
            }

            want = Keys.freelook.isDown();
        }

        if (want && !active) {
            start(mc, player);
        } else if (!want && active) {
            active = false;
            returning = true;
            returnStart = System.nanoTime();
        }

        if (returning && returnProgress() >= 1.0F) {
            returning = false;
            restore(mc);
        }
    }

    private static void start(Minecraft mc, LocalPlayer player) {
        if (returning) {
            // geri dönerken tekrar basıldı: kamerayı olduğu yerden devam ettir
            float y = yaw(player.getYRot());
            float p = pitch(player.getXRot());
            yaw = y;
            pitch = p;
        } else {
            yaw = player.getYRot();
            pitch = player.getXRot();
            previous = mc.options.getCameraType();
            set = null;
            CameraType want = switch (c().freelookView) {
                case 1 -> CameraType.THIRD_PERSON_FRONT;
                case 2 -> null;
                default -> CameraType.THIRD_PERSON_BACK;
            };
            if (want != null && previous == CameraType.FIRST_PERSON) {
                mc.options.setCameraType(want);
                set = want;
            }
        }

        returning = false;
        active = true;
    }

    private static void restore(Minecraft mc) {
        if (set != null && previous != null && mc.options.getCameraType() == set) {
            mc.options.setCameraType(previous);
        }

        set = null;
        previous = null;
    }

    /** Hemen kapat, kamerayı eski haline getir (menü kamerası açılırken, ayar kapanınca). */
    public static void cancel(Minecraft mc) {
        active = false;
        returning = false;
        restore(mc);
    }

    /** Fare hareketi. true dönerse karakter dönmez. */
    public static boolean turn(double dx, double dy) {
        if (!active) {
            return false;
        }

        yaw += (float)dx * 0.15F;
        pitch = Mth.clamp(pitch + (float)dy * 0.15F, -90.0F, 90.0F);
        return true;
    }

    private static float returnProgress() {
        return Mth.clamp((System.nanoTime() - returnStart) / 1.0E9F / RETURN_SECONDS, 0.0F, 1.0F);
    }

    private static float ease() {
        float t = returnProgress();
        return t * t * (3.0F - 2.0F * t);
    }

    public static float yaw(float playerYaw) {
        if (active) {
            return yaw;
        }

        return yaw + Mth.wrapDegrees(playerYaw - yaw) * ease();
    }

    public static float pitch(float playerPitch) {
        if (active) {
            return pitch;
        }

        return Mth.lerp(ease(), pitch, playerPitch);
    }
}
