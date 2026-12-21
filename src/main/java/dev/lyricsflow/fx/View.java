package dev.lyricsflow.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

/** Görüş ayarları: FOV, el FOV'u, görüntü oranı (stretch) ve elin/eşyanın konumu, boyutu. */
public final class View {
    public static final String[] ASPECTS = {"4_3", "5_4", "3_2", "16_10", "16_9", "21_9", "1_1"};
    public static final float[] RATIO = {4.0F / 3.0F, 5.0F / 4.0F, 3.0F / 2.0F, 16.0F / 10.0F, 16.0F / 9.0F, 21.0F / 9.0F, 1.0F};
    public static final float ASPECT_MIN = 0.5F;
    public static final float ASPECT_MAX = 3.5F;

    private View() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    /** Menü kamerası açıkken 0, oyunda 1: özel FOV menüye girip çıkarken yumuşakça devreye girer. */
    private static float menuBlend = 1.0F;
    private static long lastNs;

    private static float blend() {
        long now = System.nanoTime();
        float dt = lastNs == 0L ? 0.0F : Math.min(0.1F, (now - lastNs) / 1.0E9F);
        lastNs = now;
        float target = dev.lyricsflow.gui.MenuCamera.active() ? 0.0F : 1.0F;
        menuBlend += (target - menuBlend) * (1.0F - (float)Math.exp(-dt * 9.0F));
        if (Math.abs(target - menuBlend) < 0.002F) {
            menuBlend = target;
        }

        return menuBlend;
    }

    /** getFov sonucunu ayara göre değiştirir. world: dünya FOV'u, değilse eller. */
    public static float fov(float vanilla, boolean world) {
        LFConfig cfg = c();
        if (world) {
            // Menü kamerası karakteri ekranın soluna oyunun kendi FOV'uyla yerleştirir; özel FOV orada
            // uygulanırsa karakter kayar ve bozulur. Bu yüzden menü açıkken normal FOV'a dönülür.
            float k = blend();
            if (cfg.fovOn && k > 0.0F) {
                int base = Minecraft.getInstance().options.fov().get();
                float target = Mth.clamp(cfg.fov, 30, 150);
                float custom = Math.min(170.0F, vanilla * target / Math.max(1, base));
                return Zoom.fov(Mth.lerp(k, vanilla, custom));
            }

            return Zoom.fov(vanilla);
        } else if (cfg.handFovOn) {
            return vanilla * Mth.clamp(cfg.handFov, 30, 130) / 70.0F;
        }

        return vanilla;
    }

    /** Seçilen görüntü oranı; kapalıysa pencerenin kendi oranı. */
    public static float aspect(float window) {
        if (dev.lyricsflow.gui.MenuCamera.active()) {
            return window;
        }

        LFConfig cfg = c();
        if (cfg.aspect > 0) {
            // eski sabit seçimden (4:3, 5:4, ...) serbest orana bir kez taşı
            cfg.aspectOn = true;
            cfg.aspectRatio = RATIO[Math.min(cfg.aspect, RATIO.length) - 1];
            cfg.aspect = 0;
        }

        return cfg.enabled && cfg.aspectOn ? Mth.clamp(cfg.aspectRatio, ASPECT_MIN, ASPECT_MAX) : window;
    }

    /** Görünen en geniş oran: gökyüzü öğeleri kenarda erken kaybolmasın diye. */
    public static double widest() {
        Minecraft mc = Minecraft.getInstance();
        float window = (float)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        return Math.max(window, aspect(window));
    }

    /** Eller için oran: yalnızca "elleri de uzat" açıksa değişir. */
    public static float handAspect(float window) {
        return c().aspectHands ? aspect(window) : window;
    }

    /** Tuşla oranı değiştirir; kapalıysa pencere oranından başlayarak açar. */
    public static float nudgeAspect(int dir) {
        LFConfig cfg = c();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.aspectOn) {
            cfg.aspectOn = true;
            cfg.aspectRatio = (float)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        }

        cfg.aspectRatio = Mth.clamp(Math.round((cfg.aspectRatio + dir * 0.05F) * 20.0F) / 20.0F, ASPECT_MIN, ASPECT_MAX);
        return cfg.aspectRatio;
    }

    /** Pencere oranının seçilen orana bölümü: 4:3 seçiliyken 16:9 ekranda görüntü yatayda uzar. */
    public static double stretch() {
        Minecraft mc = Minecraft.getInstance();
        float window = (float)mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        return window / aspect(window);
    }

    private static int side(AbstractClientPlayer player, InteractionHand hand) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        return arm == HumanoidArm.RIGHT ? 1 : -1;
    }

    /** Elin tamamını (kol + eşya) kaydırır; sol el aynalanır. */
    public static void arm(PoseStack pose, AbstractClientPlayer player, InteractionHand hand) {
        LFConfig cfg = c();
        if (!cfg.viewmodelOn) {
            return;
        }

        int side = side(player, hand);
        pose.translate(Mth.clamp(cfg.vmX, -1.0F, 1.0F) * side, Mth.clamp(cfg.vmY, -1.0F, 1.0F), Mth.clamp(cfg.vmZ, -1.0F, 1.0F));
    }

    /** Eldeki eşyanın boyutu: sağ ve sol el ayrı. */
    public static float scale(int side) {
        LFConfig cfg = c();
        return Mth.clamp(side > 0 ? cfg.vmScaleRight : cfg.vmScaleLeft, 0.1F, 2.0F);
    }

    /** Tutulan eşyayı döndürür ve boyutlandırır (tutma noktası etrafında). Boyut her zaman, açı yalnızca konum/açı açıksa. */
    public static void item(PoseStack pose, AbstractClientPlayer player, InteractionHand hand) {
        LFConfig cfg = c();
        int side = side(player, hand);
        if (cfg.viewmodelOn) {
            if (cfg.vmRotY != 0.0F) {
                pose.mulPose(Axis.YP.rotationDegrees(cfg.vmRotY * side));
            }

            if (cfg.vmRotX != 0.0F) {
                pose.mulPose(Axis.XP.rotationDegrees(cfg.vmRotX));
            }

            if (cfg.vmRotZ != 0.0F) {
                pose.mulPose(Axis.ZP.rotationDegrees(cfg.vmRotZ * side));
            }
        }

        float s = scale(side);
        if (s != 1.0F) {
            pose.scale(s, s, s);
        }
    }

    public static boolean noEquip() {
        LFConfig cfg = c();
        return cfg.viewmodelOn && cfg.vmNoEquip;
    }

    public static boolean hideArm() {
        LFConfig cfg = c();
        return cfg.viewmodelOn && cfg.vmHideArm;
    }

    public static void reset() {
        LFConfig cfg = c();
        cfg.vmScaleRight = 1.0F;
        cfg.vmScaleLeft = 1.0F;
        cfg.vmX = 0.0F;
        cfg.vmY = 0.0F;
        cfg.vmZ = 0.0F;
        cfg.vmRotX = 0.0F;
        cfg.vmRotY = 0.0F;
        cfg.vmRotZ = 0.0F;
    }
}
