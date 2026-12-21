package dev.lyricsflow.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lyricsflow.Keys;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.anim.MenuPose;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Emote'lar: tuşa basınca karakter bir hareket yapar. İlk emote: yerden bir barfiks direği çıkar
 * ve karakter üstünde muscle-up çeker. Yürüyünce, zıplayınca ya da vurunca biter.
 * Şimdilik yalnızca kendi ekranında görünür.
 */
public final class Emotes {
    /** 0: barfiks; geri kalanı menüdeki gösteri hareketleri (efektleriyle). */
    public static final String[] IDS = {"muscleup", "backflip", "power_up", "arrow", "sword", "levitate"};
    private static final float SHOW_IN = 0.25F;
    private static final Identifier WHITE = LyricsFlow.id("textures/misc/white.png");
    /** Model pikseli → blok (oyuncu modeli 0.9375 ölçekle çizilir). */
    private static final float K = 0.05859375F;
    private static final float BAR = 41.0F;
    private static final float ARM = 12.0F;
    private static final float SHOULDER = 22.0F;
    private static final float INTRO = 0.75F;
    private static final float REP = 2.9F;
    private static final float OUTRO = 0.45F;

    private static boolean playing;
    private static boolean pending;
    private static long startNs;
    private static long stopNs;
    private static Vec3 pos0 = Vec3.ZERO;
    private static float yaw0;
    private static CameraType prevCam;
    private static CameraType setCam;
    /** Oynayan gösteri hareketi (barfiksse null). */
    private static String show;

    // o anki duruş (her kare bir kez hesaplanır)
    private static long poseNs;
    private static float pArm;
    private static float pLean;
    private static float pLift;
    private static float pBack;
    private static float pLegR;
    private static float pLegL;
    private static float pHead;
    private static float pBar;

    private Emotes() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static boolean playing() {
        return playing;
    }

    /** Menüdeki "Dene" düğmesi: menü kapanınca başlar. */
    public static void tryNow() {
        pending = true;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            playing = false;
            pending = false;
            show = null;
            dev.lyricsflow.anim.MenuPose.stopWorldShow();
            return;
        }

        while (Keys.emote != null && Keys.emote.consumeClick()) {
            if (mc.screen == null) {
                if (playing) {
                    stop();
                } else {
                    start(mc, p);
                }
            }
        }

        if (pending && mc.screen == null) {
            pending = false;
            if (!playing) {
                start(mc, p);
            }
        }

        if (!playing) {
            return;
        }

        if (stopNs == 0L) {
            boolean broke = p.position().distanceToSqr(pos0) > 0.0036
                || !p.onGround()
                || p.hurtTime > 0
                || p.swinging
                || p.isUsingItem()
                || p.isShiftKeyDown()
                || p.isPassenger()
                || !p.isAlive()
                || p.isSpectator()
                || !c().enabled;
            if (broke) {
                stop();
            } else if (show != null && (System.nanoTime() - startNs) * 1.0E-9F >= MenuPose.showSeconds(show)) {
                // gösteri bitti
                stop();
            }
        } else if ((System.nanoTime() - stopNs) * 1.0E-9F > OUTRO) {
            playing = false;
            show = null;
            MenuPose.stopWorldShow();
            if (setCam != null && mc.options.getCameraType() == setCam && prevCam != null) {
                mc.options.setCameraType(prevCam);
            }

            setCam = null;
        }
    }

    private static void start(Minecraft mc, LocalPlayer p) {
        if (!c().enabled || !c().emoteOn || !p.onGround() || p.isPassenger() || !p.isAlive() || p.isSpectator() || p.isSwimming() || p.isFallFlying()) {
            return;
        }

        String id = IDS[Math.floorMod(c().emoteId, IDS.length)];
        show = null;
        if (!"muscleup".equals(id)) {
            if (!MenuPose.startWorldShow(id)) {
                return;
            }

            show = id;
        }

        playing = true;
        startNs = System.nanoTime();
        stopNs = 0L;
        pos0 = p.position();
        yaw0 = p.yBodyRot;
        prevCam = mc.options.getCameraType();
        setCam = switch (c().emoteCamera) {
            case 0 -> CameraType.THIRD_PERSON_FRONT;
            case 1 -> CameraType.THIRD_PERSON_BACK;
            default -> null;
        };
        if (setCam != null) {
            mc.options.setCameraType(setCam);
        }
    }

    private static void stop() {
        if (stopNs == 0L) {
            stopNs = System.nanoTime();
        }
    }

    /** Bu oyuncu bir gösteri hareketi mi yapıyor (eller boşalsın diye). */
    public static boolean showing(int entityId) {
        return show != null && appliesTo(entityId);
    }

    public static boolean appliesTo(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        return playing && mc.player != null && mc.player.getId() == entityId && !MenuPose.appliesTo(entityId);
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Anahtar kareler arasında yumuşak geçiş: {zaman, değer}. */
    private static float key(float u, float[][] k) {
        if (u <= k[0][0]) {
            return k[0][1];
        }

        for (int i = 1; i < k.length; i++) {
            if (u <= k[i][0]) {
                return Mth.lerp(smooth((u - k[i - 1][0]) / (k[i][0] - k[i - 1][0])), k[i - 1][1], k[i][1]);
            }
        }

        return k[k.length - 1][1];
    }

    private static final float[][] THETA = {{0.0F, 0.0F}, {0.14F, 0.0F}, {0.4F, 98.0F}, {0.56F, 180.0F}, {0.74F, 180.0F}, {1.0F, 0.0F}};
    private static final float[][] LEAN = {{0.0F, 0.0F}, {0.14F, -0.14F}, {0.28F, 0.12F}, {0.43F, 0.8F}, {0.56F, 0.2F}, {0.66F, 0.0F}, {0.74F, 0.0F}, {0.88F, 0.38F}, {1.0F, 0.0F}};
    private static final float[][] LEGS = {{0.0F, 0.1F}, {0.14F, 0.5F}, {0.27F, -0.95F}, {0.42F, -0.4F}, {0.56F, 0.15F}, {0.66F, 0.0F}, {0.74F, 0.0F}, {0.9F, -0.3F}, {1.0F, 0.1F}};
    private static final float[][] HEAD = {{0.0F, -0.55F}, {0.3F, -0.5F}, {0.45F, 0.25F}, {0.6F, -0.1F}, {0.74F, -0.05F}, {1.0F, -0.55F}};

    private static void pose() {
        long now = System.nanoTime();
        if (now == poseNs) {
            return;
        }

        poseNs = now;
        float t = (now - startNs) * 1.0E-9F;
        if (show != null) {
            float w = smooth(t / SHOW_IN);
            if (stopNs != 0L) {
                w *= 1.0F - smooth((now - stopNs) * 1.0E-9F / OUTRO);
            }

            MenuPose.worldFrame(t, w);
            return;
        }

        float arm;
        float lean = 0.0F;
        float sy;
        float sz = 0.0F;
        float legs = 0.0F;
        float head;
        if (t < INTRO) {
            // çömel, kolları kaldır, zıplayıp tutun
            float up = smooth((t - 0.2F) / 0.42F);
            arm = -(float)Math.PI * up;
            float dip = (float)Math.sin(Math.PI * Mth.clamp((t - 0.12F) / 0.4F, 0.0F, 1.0F)) * 1.8F;
            float jump = smooth((t - 0.45F) / 0.3F);
            sy = -(BAR - ARM - SHOULDER) * jump + dip * (1.0F - jump);
            legs = 0.1F * jump;
            head = -0.55F * up;
            pBar = easeBack(t / 0.38F);
        } else {
            float u = (t - INTRO) % REP / REP;
            float theta = (float)Math.toRadians(key(u, THETA));
            arm = -(float)Math.PI + theta;
            lean = key(u, LEAN);
            legs = key(u, LEGS);
            head = key(u, HEAD);
            // el barda kalacak şekilde omzun yeri: bar çevresinde kol boyu yarıçaplı çember
            float shoulderY = (24.0F - BAR) - ARM * (float)Math.cos(arm);
            sz = -ARM * (float)Math.sin(arm);
            sy = shoulderY - 2.0F;
            // tepede küçük bir esneme
            if (u > 0.58F && u < 0.74F) {
                sy -= (float)Math.sin((u - 0.58F) / 0.16F * Math.PI) * 0.7F;
            }

            pBar = 1.0F;
        }

        float w = 1.0F;
        if (stopNs != 0L) {
            float s = (now - stopNs) * 1.0E-9F / OUTRO;
            w = 1.0F - smooth(s);
            pBar *= 1.0F - smooth((s - 0.3F) / 0.7F);
        }

        pArm = arm * w;
        pLean = lean * w;
        pLift = -sy * K * w;
        pBack = sz * K * w;
        pLegR = (legs - lean * 0.55F + 0.07F) * w;
        pLegL = (legs - lean * 0.55F - 0.07F) * w;
        pHead = (head - lean * 0.6F) * w;
    }

    private static float easeBack(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + t * t * (2.70158F * t + 1.70158F);
    }

    /** Gövdenin tümü: yükselme, bara göre geri çekilme, omuzdan öne eğilme. Yön emote boyunca sabit kalır. */
    public static void applyRoot(PoseStack ps, float bodyRot) {
        pose();
        ps.mulPose(Axis.YP.rotationDegrees(bodyRot - yaw0));
        if (show != null) {
            MenuPose.applyWorldRoot(ps);
            return;
        }

        ps.translate(0.0F, pLift, pBack);
        ps.rotateAround(Axis.XP.rotation(-pLean), 0.0F, SHOULDER * K, 0.0F);
    }

    public static void applyModel(HumanoidModel<?> m) {
        pose();
        if (show != null) {
            MenuPose.applyWorldModel(m);
            return;
        }

        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (ModelPart p : parts) {
            p.resetPose();
        }

        m.rightArm.xRot = pArm - pLean;
        m.leftArm.xRot = pArm - pLean;
        m.rightLeg.xRot = pLegR;
        m.leftLeg.xRot = pLegL;
        m.head.xRot = pHead;
    }

    /** Barfiks direği: dünyada, emote'un başladığı yerde durur. */
    public static void renderWorld(PoseStack ps, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (!playing || mc.level == null || ps == null || buffers == null) {
            return;
        }

        if (show != null) {
            return;
        }

        pose();
        float g = pBar;
        if (g <= 0.01F) {
            return;
        }

        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(pos0.x, pos0.y + 1.5, pos0.z));
        ps.pushPose();
        ps.translate(pos0.x - cam.x, pos0.y - cam.y, pos0.z - cam.z);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - yaw0));
        RenderType type = RenderTypes.entityCutoutNoCull(WHITE);
        VertexConsumer vc = buffers.getBuffer(type);
        Pose p = ps.last();
        float top = BAR * K;
        float h = (top + 0.07F) * g;
        float px = 0.98F;
        int post = 0x2A2D34;
        int steel = 0xD5DAE0;
        for (int s = -1; s <= 1; s += 2) {
            box(vc, p, light, s * px - 0.05F, 0.0F, -0.05F, s * px + 0.05F, h, 0.05F, post);
            box(vc, p, light, s * px - 0.07F, 0.0F, -0.42F, s * px + 0.07F, 0.06F, 0.42F, post);
            box(vc, p, light, s * px - 0.06F, h - 0.02F, -0.06F, s * px + 0.06F, h + 0.03F, 0.06F, steel);
        }

        float by = top * g;
        float len = px * Mth.clamp(g * 1.2F, 0.0F, 1.0F);
        box(vc, p, light, -len, by - 0.04F, -0.04F, len, by + 0.04F, 0.04F, steel);
        // tutma bantları
        for (int s = -1; s <= 1; s += 2) {
            float cx = s * 5.0F * K;
            box(vc, p, light, cx - 0.13F * g, by - 0.048F, -0.048F, cx + 0.13F * g, by + 0.048F, 0.048F, 0x17181C);
        }

        ps.popPose();
        if (buffers instanceof BufferSource bs) {
            bs.endBatch(type);
        }
    }

    private static void box(VertexConsumer vc, Pose p, int light, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        int col = 0xFF000000 | rgb;
        quad(vc, p, light, col, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(vc, p, light, col, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(vc, p, light, col, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        quad(vc, p, light, col, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, p, light, col, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(vc, p, light, col, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    private static void quad(VertexConsumer vc, Pose p, int light, int col, float nx, float ny, float nz, float... v) {
        for (int i = 0; i < 12; i += 3) {
            vc.addVertex(p, v[i], v[i + 1], v[i + 2]).setColor(col).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        }
    }
}
