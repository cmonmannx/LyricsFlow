package dev.lyricsflow.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.Keys;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Silah inceleme: tuşa basınca eldeki eşya CS bıçağı gibi bir hareket yapar.
 * Anubis'in CS Knife (Classic, Twirl) ve Item Tricks hareketleri üstüne yenileri eklendi.
 * Yalnızca kendi ekranında görünür.
 */
public final class Inspect {
    /** Seçim sırası: önce tek seferlik klipler, sonra sürekli dönen hareketler, en sonda rastgele. */
    public static final String[] STYLES = {
        "classic", "twirl", "flip", "toss", "showoff", "roll", "revolver", "boomerang", "fidget",
        "butterfly", "helicopter", "juggle", "orbit", "pen_spin", "showcase", "random"
    };
    private static final int CLIPS = 9;
    private static final int RANDOM = STYLES.length - 1;
    private static final float BLEND = 0.22F;

    // Klip anahtarları: {zaman, X, Y, Z, YAW, PITCH, ROLL, FLIP, SPIN}
    private static final Clip[] CLIP = {
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.14F, -0.24F, 0.17F, 0.1F, 60, -10, 50, 0, 0},
            {0.3F, -0.25F, 0.18F, 0.11F, 70, -5, 46, 0, 0},
            {0.4F, -0.24F, 0.21F, 0.11F, 66, -6, 48, 180, 0},
            {0.46F, -0.24F, 0.2F, 0.11F, 64, -7, 49, 184, 0},
            {0.56F, -0.25F, 0.19F, 0.11F, 70, -5, 46, 360, 0},
            {0.62F, -0.25F, 0.18F, 0.11F, 70, -5, 46, 360, 0},
            {0.8F, -0.23F, 0.19F, 0.1F, 56, -10, 52, 366, 0},
            {1.0F, 0, 0, 0, 0, 0, 0, 360, 0}
        }, 3.2F, 0.3F, 0.62F),
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.12F, -0.2F, 0.15F, 0.08F, 75, -6, 20, 0, -20},
            {0.22F, -0.21F, 0.2F, 0.09F, 78, -6, 22, 0, 0},
            {0.34F, -0.22F, 0.3F, 0.1F, 80, -4, 24, 0, 180},
            {0.46F, -0.21F, 0.2F, 0.09F, 78, -6, 22, 0, 360},
            {0.7F, -0.24F, 0.17F, 0.1F, 68, -8, 42, 0, 360},
            {1.0F, 0, 0, 0, 0, 0, 0, 0, 360}
        }, 3.2F, 0.22F, 0.46F),
        // Takla: eşya kendi etrafında öne doğru döner.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.16F, -0.1F, 0.12F, 0.05F, 0, 30, 10, 0, 0},
            {0.5F, -0.1F, 0.3F, 0.05F, 0, 30, 10, 0, -360},
            {0.7F, -0.1F, 0.14F, 0.05F, 0, 30, 10, 0, -360},
            {1.0F, 0, 0, 0, 0, 0, 0, 0, -360}
        }, 1.4F, 0.16F, 0.5F),
        // Havaya at, dönerken yakala.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.12F, -0.05F, -0.05F, 0, 0, 10, 0, 0, 0},
            {0.26F, -0.08F, 0.35F, 0.02F, 0, 20, 0, 0, -300},
            {0.42F, -0.08F, 0.55F, 0.02F, 0, 20, 0, 0, -540},
            {0.6F, -0.06F, 0.1F, 0.02F, 0, 15, 0, 0, -720},
            {0.7F, -0.05F, -0.03F, 0, 0, 10, 0, 0, -720},
            {1.0F, 0, 0, 0, 0, 0, 0, 0, -720}
        }, 1.6F),
        // Yüzüne getir, iki yanını da göster.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.15F, -0.3F, 0.12F, 0.12F, 10, -10, 30, 0, 0},
            {0.35F, -0.32F, 0.14F, 0.14F, -25, -5, 20, 0, 0},
            {0.55F, -0.32F, 0.14F, 0.14F, 35, -5, 40, 0, 0},
            {0.75F, -0.3F, 0.13F, 0.12F, 0, -10, 30, 180, 0},
            {1.0F, 0, 0, 0, 0, 0, 0, 360, 0}
        }, 3.0F, 0.15F, 0.75F),
        // Bıçak ekseninde iki tur yuvarlanır.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.15F, -0.15F, 0.1F, 0.06F, 0, 40, 20, 0, 0},
            {0.45F, -0.15F, 0.12F, 0.06F, 0, 40, 20, 360, 0},
            {0.75F, -0.15F, 0.12F, 0.06F, 0, 40, 20, 720, 0},
            {1.0F, 0, 0, 0, 0, 0, 0, 720, 0}
        }, 2.0F, 0.15F, 0.75F),
        // Kovboy tabancası gibi parmakta çevir.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.12F, -0.05F, 0.05F, 0, 0, 20, 0, 0, 0},
            {0.6F, -0.05F, 0.07F, 0, 720, 20, 0, 0, 0},
            {0.75F, -0.05F, 0.05F, 0, 720, 10, 0, 0, 0},
            {1.0F, 0, 0, 0, 720, 0, 0, 0, 0}
        }, 1.6F, 0.12F, 0.6F),
        // Bumerang: ileri fırlat, dönerek geri gelsin.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.1F, 0.02F, 0.02F, 0.1F, 0, -20, 0, 0, 0},
            {0.4F, -0.25F, 0.1F, -0.9F, 0, -10, 540, 0, 0},
            {0.7F, -0.1F, 0.05F, -0.2F, 0, -10, 1080, 0, 0},
            {0.85F, 0, 0, 0.03F, 0, 0, 1080, 0, 0},
            {1.0F, 0, 0, 0, 0, 0, 1080, 0, 0}
        }, 1.8F),
        // Sağa sola hızlı bilek hareketleri.
        new Clip(new float[][]{
            {0.0F, 0, 0, 0, 0, 0, 0, 0, 0},
            {0.1F, -0.05F, 0.05F, 0.03F, 40, 20, 0, 0, 0},
            {0.2F, -0.05F, 0.05F, 0.03F, -40, 20, 0, 0, 0},
            {0.3F, -0.05F, 0.05F, 0.03F, 40, 20, 0, 0, 0},
            {0.4F, -0.05F, 0.05F, 0.03F, -40, 20, 0, 0, 0},
            {0.5F, -0.05F, 0.05F, 0.03F, 40, 20, 0, 0, 0},
            {0.62F, -0.05F, 0.05F, 0.03F, 0, 20, 0, 0, 0},
            {1.0F, 0, 0, 0, 0, 0, 0, 0, 0}
        }, 1.4F, 0.1F, 0.5F)
    };
    private static final float[] LOOP_SECONDS = {1.4F, 1.2F, 1.1F, 1.8F, 1.0F, 4.0F};

    private static boolean wanted;
    /** Menüdeki "Dene" düğmesi: menü kapanınca bir kez oynat. */
    private static boolean pending;
    private static int style;
    private static float weight;
    private static double clock;
    private static long lastFrame;
    private static float clipStart;
    private static boolean clipEasing;
    private static int heldSlot = -1;
    private static Item heldItem;
    private static final float[] STATE = new float[8];

    private Inspect() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !c().inspectOn) {
            wanted = false;
            weight = 0.0F;
            while (Keys.inspect != null && Keys.inspect.consumeClick()) {
            }
            return;
        }

        while (Keys.inspect.consumeClick()) {
            if (mc.screen == null && !player.isSpectator()) {
                press(player);
            }
        }

        if (pending && mc.screen == null) {
            pending = false;
            if (!player.isSpectator()) {
                if (wanted) {
                    stop();
                }

                press(player);
            }
        }

        int slot = player.getInventory().getSelectedSlot();
        ItemStack held = player.getMainHandItem();
        if (slot != heldSlot || !held.is(heldItem)) {
            heldSlot = slot;
            heldItem = held.getItem();
            stop();
        } else if (wanted && (player.swinging || player.isUsingItem())) {
            stop();
        }
    }

    /** İnceleme hareketi sürüyor mu (bıçakların kendi hareketi buna bağlı). */
    public static boolean active() {
        return wanted;
    }

    public static void tryNow() {
        pending = true;
    }

    private static void press(LocalPlayer player) {
        if (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
            return;
        }

        if (wanted && c().inspectPlay == 1) {
            stop();
            return;
        }

        int pick = c().inspectStyle;
        style = pick >= RANDOM || pick < 0 ? ThreadLocalRandom.current().nextInt(RANDOM) : pick;
        clock = 0.0;
        clipEasing = false;
        weight = isClip(style) ? 1.0F : weight;
        wanted = true;
        lastFrame = 0L;
    }

    private static void stop() {
        if (wanted && isClip(style)) {
            clipEasing = true;
        }

        wanted = false;
    }

    private static boolean isClip(int s) {
        return s < CLIPS;
    }

    private static float speed() {
        return Mth.clamp(c().inspectSpeed, 0.3F, 3.0F);
    }

    /** Her karede bir kez (el çiziminin başında) saati ilerletir; sonu gelen hareketi bitirir. */
    public static void frame() {
        if (!c().inspectOn) {
            return;
        }

        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - lastFrame) * 1.0E-9F);
        lastFrame = now;
        float target = wanted ? 1.0F : 0.0F;
        float step = dt / BLEND;
        weight = weight < target ? Math.min(target, weight + step) : Math.max(target, weight - step);
        if (weight <= 0.0F && !wanted) {
            return;
        }

        if (!(clipEasing && !wanted)) {
            clock += dt * speed();
        }

        boolean keyHeld = Keys.inspect != null && Keys.inspect.isDown();
        if (isClip(style)) {
            Clip clip = CLIP[style];
            float p = (float)(clock / clip.seconds);
            if (wanted && clip.loops() && keyHeld && p >= clip.loopExit && c().inspectPlay == 0) {
                clock -= (clip.loopExit - clip.loopEnter) * clip.seconds;
            } else if (p >= 1.0F && wanted) {
                if (c().inspectPlay == 1) {
                    clock = 0.0;
                    if (c().inspectStyle >= RANDOM) {
                        style = ThreadLocalRandom.current().nextInt(RANDOM);
                    }
                } else {
                    wanted = false;
                    weight = 0.0F;
                }
            }
        } else {
            double loop = LOOP_SECONDS[style - CLIPS];
            if (wanted && c().inspectPlay == 0 && !keyHeld && clock >= loop * 2.0) {
                wanted = false;
            } else if (wanted && c().inspectPlay == 1 && c().inspectStyle >= RANDOM && clock >= loop * 2.0) {
                style = ThreadLocalRandom.current().nextInt(RANDOM);
                clock = 0.0;
                weight = isClip(style) ? 1.0F : weight;
            }
        }
    }

    /** Eşya çizilmeden hemen önce, elin kendi konumunda çağrılır. */
    public static void apply(PoseStack pose, InteractionHand hand, ItemStack stack) {
        if (!c().inspectOn || stack.isEmpty()) {
            return;
        }

        if (weight <= 0.0F) {
            return;
        }

        boolean main = hand == InteractionHand.MAIN_HAND;
        int hands = c().inspectHands;
        if (hands == 0 && !main || hands == 1 && main) {
            return;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        HumanoidArm arm = player == null ? HumanoidArm.RIGHT : (main ? player.getMainArm() : player.getMainArm().getOpposite());
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float size = Mth.clamp(c().inspectSize, 0.5F, 1.6F);
        if (isClip(style)) {
            Clip clip = CLIP[style];
            clip.sample((float)(clock / clip.seconds), STATE);
            place(pose, STATE, smooth(weight), side, size);
        } else {
            trick(pose, style - CLIPS, clock, side, main, smooth(weight), size, hands == 2);
        }
    }

    private static void place(PoseStack pose, float[] at, float w, int side, float size) {
        float turn = (float)(Math.PI / 180.0) * w;
        float yaw = Mth.wrapDegrees(at[3]) * turn * side;
        float pitch = Mth.wrapDegrees(at[4]) * turn;
        float roll = Mth.wrapDegrees(at[5]) * turn * side;
        float flip = Mth.wrapDegrees(at[6]) * turn * side;
        float spin = Mth.wrapDegrees(at[7]) * turn;
        pose.translate(at[0] * w * side * size, at[1] * w * size, at[2] * w * size);
        float gripX = 0.07F * side;
        pose.rotateAround(new Quaternionf().rotateX(pitch).rotateZ(roll).rotateY(yaw), gripX, -0.05F, -0.02F);
        pose.rotateAround(new Quaternionf().rotateX(spin), 0.07F * side, 0.2F, 0.07F);
        pose.rotateAround(new Quaternionf().rotateAxis(flip, 0.0F, 0.94F, 0.342F), gripX, -0.05F, -0.02F);
    }

    private static void trick(PoseStack pose, int which, double t, int side, boolean main, float w, float size, boolean both) {
        float s = side;
        Vector3f at = new Vector3f();
        Quaternionf rot = new Quaternionf();
        switch (which) {
            case 1 -> {
                float a = (float)(t / 0.55 * Math.PI * 2.0);
                at.set(-s * 0.05F, 0.12F + (float)Math.sin(t * 2.4) * 0.025F, 0.0F);
                rot.rotationY(s * a).rotateZ(s * (0.35F + (float)Math.sin(t * 1.3) * 0.1F));
            }
            case 2 -> {
                double u = (t / 1.1 + (both && !main ? 0.5 : 0.0)) % 1.0;
                double up = 0.78;
                float y;
                float spin;
                float squash = 0.0F;
                if (u < up) {
                    double k = u / up;
                    y = (float)(4.0 * k * (1.0 - k)) * 0.38F;
                    spin = (float)k * (float)(Math.PI * 2.0);
                } else {
                    double k = (u - up) / (1.0 - up);
                    y = (float)(-Math.sin(k * Math.PI)) * 0.03F;
                    spin = 0.0F;
                    squash = (float)Math.sin(k * Math.PI);
                }

                at.set(-s * (float)Math.sin(u * Math.PI) * (both ? 0.1F : 0.04F), y, 0.0F);
                rot.rotationX(-spin).rotateZ(s * squash * 0.15F);
            }
            case 3 -> {
                double a = t / 1.8 * Math.PI * 2.0;
                at.set(s * (float)Math.cos(a) * 0.13F, 0.08F + (float)Math.sin(a) * 0.1F, 0.0F);
                rot.rotationY(s * (float)a).rotateZ((float)Math.sin(a) * 0.3F);
            }
            case 4 -> {
                double k = Math.floor(t / 0.9) + easeInOutCubic(t % 0.9 / 0.9);
                rot.rotationX(-(float)(k * Math.PI * 2.0)).rotateY(s * 0.3F);
                at.set(0.0F, 0.05F, 0.0F);
            }
            case 5 -> {
                at.set(-s * 0.26F, 0.16F + (float)Math.sin(t * 1.6) * 0.025F, 0.0F);
                rot.rotationY(s * (float)(t / 4.0 * Math.PI * 2.0)).rotateZ((float)Math.sin(t * 0.9) * 0.1F);
            }
            default -> {
                double half = t / 1.3 * 2.0;
                int n = (int)Math.floor(half);
                double k = half % 1.0;
                float a = (float)easeInOutBack(k) * (float)Math.PI;
                rot.rotationY(s * (n % 2 == 0 ? a : (float)Math.PI - a)).rotateX((float)Math.sin(t / 1.3 * Math.PI * 2.0) * 0.25F);
                at.set(0.0F, (float)Math.sin(k * Math.PI) * 0.05F, 0.0F);
            }
        }

        at.mul(size * w);
        Quaternionf blended = new Quaternionf().slerp(rot, w);
        pose.translate(-s * 0.04F * w, 0.02F * w, -0.16F * w);
        pose.translate(at.x, at.y, at.z);
        float shrink = 1.0F - 0.18F * w;
        pose.scale(shrink, shrink, shrink);
        pose.mulPose(blended);
    }

    private static float smooth(float x) {
        return x * x * (3.0F - 2.0F * x);
    }

    private static double easeInOutCubic(double x) {
        return x < 0.5 ? 4.0 * x * x * x : 1.0 - Math.pow(-2.0 * x + 2.0, 3.0) / 2.0;
    }

    private static double easeInOutBack(double x) {
        double c2 = 1.70158 * 1.525;
        return x < 0.5
            ? Math.pow(2.0 * x, 2.0) * ((c2 + 1.0) * 2.0 * x - c2) / 2.0
            : (Math.pow(2.0 * x - 2.0, 2.0) * ((c2 + 1.0) * (x * 2.0 - 2.0) + c2) + 2.0) / 2.0;
    }

    /** Anahtar karelerden yumuşak (Hermite) eğriyle örneklenen tek seferlik hareket. */
    private static final class Clip {
        final float[][] keys;
        final float seconds;
        final float loopEnter;
        final float loopExit;

        Clip(float[][] keys, float seconds) {
            this(keys, seconds, 0.0F, 0.0F);
        }

        Clip(float[][] keys, float seconds, float loopEnter, float loopExit) {
            this.keys = keys;
            this.seconds = seconds;
            this.loopEnter = loopEnter;
            this.loopExit = loopExit;
        }

        boolean loops() {
            return this.loopExit > this.loopEnter;
        }

        void sample(float t, float[] out) {
            t = Mth.clamp(t, 0.0F, 1.0F);
            int i = 0;
            while (i < this.keys.length - 2 && t > this.keys[i + 1][0]) {
                i++;
            }

            float[] from = this.keys[i];
            float[] to = this.keys[i + 1];
            float span = to[0] - from[0];
            float u = span <= 0.0F ? 1.0F : (t - from[0]) / span;
            for (int ch = 0; ch < out.length; ch++) {
                out[ch] = hermite(from[ch + 1], to[ch + 1], this.slope(i, ch) * span, this.slope(i + 1, ch) * span, u);
            }
        }

        private float slope(int i, int ch) {
            if (i == 0 || i == this.keys.length - 1) {
                return 0.0F;
            }

            float[] prev = this.keys[i - 1];
            float[] next = this.keys[i + 1];
            return (next[ch + 1] - prev[ch + 1]) / (next[0] - prev[0]);
        }

        private static float hermite(float p0, float p1, float m0, float m1, float u) {
            float u2 = u * u;
            float u3 = u2 * u;
            return (2.0F * u3 - 3.0F * u2 + 1.0F) * p0 + (u3 - 2.0F * u2 + u) * m0 + (-2.0F * u3 + 3.0F * u2) * p1 + (u3 - u2) * m1;
        }
    }
}
