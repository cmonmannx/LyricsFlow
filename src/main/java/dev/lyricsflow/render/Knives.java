package dev.lyricsflow.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.fx.Inspect;
import dev.lyricsflow.media.CosmeticSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Bıçak görünümleri: kılıç, balta, kazma, kürek, çapa ve topuz yerine seçilen bıçak çizilir.
 * Yalnızca görünüm değişir; eşyanın kendisi, hasarı ve menzili aynıdır.
 */
public final class Knives {
    public static final String[] TYPES = {"sword", "axe", "pickaxe", "shovel", "hoe", "mace"};
    private static final Identifier WHITE = LyricsFlow.id("textures/misc/white.png");
    private static final String CODE = "0123456789abcdefghijklmnopqrstuvwxyz";
    private static final int KARAMBIT = 0;
    private static final int BUTTERFLY = 1;
    private static final float FP_X = -0.14F;
    private static final float FP_Y = 0.0F;
    private static final float FP_Z = 0.06F;
    private static final float FP_SCALE = 1.05F;
    private static final float[] FP_DIR = {-0.5F, 0.74F, -0.4F};
    private static final float[] FP_FACE = {-0.3F, 0.2F, 0.93F};
    /** Karambit pençesi aşağı kıvrılır; ucu görüşte kalsın diye sapından yukarı çevrilir. */
    private static final float KARAMBIT_TILT = 40.0F;
    /** Menüde ayarlanan silah türü. */
    public static int editing;

    // kendi elindeki bıçağın hareketi
    private static double flip;
    private static double spin;
    private static long lastNs;
    private static int heldSlot = -1;
    private static Item heldItem;

    private Knives() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static int typeOf(ItemStack s) {
        if (s == null || s.isEmpty()) {
            return -1;
        }

        if (s.is(ItemTags.SWORDS)) {
            return 0;
        }

        if (s.is(ItemTags.AXES)) {
            return 1;
        }

        if (s.is(ItemTags.PICKAXES)) {
            return 2;
        }

        if (s.is(ItemTags.SHOVELS)) {
            return 3;
        }

        if (s.is(ItemTags.HOES)) {
            return 4;
        }

        return s.is(Items.MACE) ? 5 : -1;
    }

    /** Menü için: türün seçili biçimi (0 = yok, 1.. = KnifeMesh.SHAPES). */
    public static int shape(int type) {
        int[] a = c().knifeShape;
        return a != null && type >= 0 && type < a.length ? Mth.clamp(a[type], 0, KnifeMesh.SHAPES.length) : 0;
    }

    public static int finish(int type) {
        int[] a = c().knifeFinish;
        return a != null && type >= 0 && type < a.length ? Mth.clamp(a[type], 0, KnifeMesh.FINISHES.length - 1) : 0;
    }

    public static void set(int type, int shape, int finish) {
        LFConfig cfg = c();
        if (cfg.knifeShape == null || cfg.knifeShape.length != TYPES.length) {
            cfg.knifeShape = java.util.Arrays.copyOf(cfg.knifeShape == null ? new int[0] : cfg.knifeShape, TYPES.length);
        }

        if (cfg.knifeFinish == null || cfg.knifeFinish.length != TYPES.length) {
            cfg.knifeFinish = java.util.Arrays.copyOf(cfg.knifeFinish == null ? new int[0] : cfg.knifeFinish, TYPES.length);
        }

        cfg.knifeShape[type] = shape;
        cfg.knifeFinish[type] = finish;
    }

    /** Diğer oyunculara giden kısa kod; hiçbir bıçak seçili değilse null. */
    public static String wire() {
        if (!c().knifeOn) {
            return null;
        }

        StringBuilder sb = new StringBuilder("kn_");
        boolean any = false;
        for (int t = 0; t < TYPES.length; t++) {
            int s = shape(t);
            any |= s > 0;
            sb.append(CODE.charAt(s)).append(CODE.charAt(finish(t)));
        }

        return any ? sb.toString() : null;
    }

    /** {biçim, renk} ya da bu eşya için bıçak yoksa null. */
    private static int[] choice(Player p, ItemStack stack) {
        int type = typeOf(stack);
        if (type < 0) {
            return null;
        }

        if (p == Minecraft.getInstance().player) {
            int s = shape(type);
            return s > 0 ? new int[]{s - 1, finish(type)} : null;
        }

        String worn = CosmeticSync.of(p.getUUID());
        int at = worn == null ? -1 : worn.indexOf("kn_");
        if (at < 0 || worn.length() < at + 3 + TYPES.length * 2) {
            return null;
        }

        int s = CODE.indexOf(worn.charAt(at + 3 + type * 2));
        int f = CODE.indexOf(worn.charAt(at + 4 + type * 2));
        return s > 0 && s <= KnifeMesh.SHAPES.length && f >= 0 && f < KnifeMesh.FINISHES.length ? new int[]{s - 1, f} : null;
    }

    private static boolean on() {
        LFConfig cfg = c();
        return cfg.enabled && cfg.knifeOn;
    }

    /** Birinci şahıs: eşya yerine bıçağı çizer. Çizdiyse true. */
    public static boolean firstPerson(LivingEntity e, ItemStack stack, ItemDisplayContext ctx, PoseStack pose, SubmitNodeCollector out, int light) {
        boolean left = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        if (!on() || !left && ctx != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || !(e instanceof Player p)) {
            return false;
        }

        int[] ch = choice(p, stack);
        if (ch == null) {
            return false;
        }

        boolean main = p.getMainArm() == HumanoidArm.LEFT == left;
        if (main) {
            animate(p, stack);
        }

        pose.pushPose();
        float side = left ? -1.0F : 1.0F;
        // el: ekranın sağ altı; uç yukarı, ileri ve biraz ortaya bakar, bıçağın yüzü görünür
        pose.translate(side * FP_X, FP_Y, FP_Z);
        // x: bıçağın ucu, f: bıçağın kameraya dönük yüzü. Sol elde ayna görüntüsü.
        Vector3f x = new Vector3f(FP_DIR[0], FP_DIR[1], FP_DIR[2]).normalize();
        Vector3f f = new Vector3f(FP_FACE[0], FP_FACE[1], FP_FACE[2]);
        f.sub(new Vector3f(x).mul(f.dot(x))).normalize();
        Vector3f y = new Vector3f(f).negate().cross(x);
        x.x *= side;
        y.x *= side;
        Vector3f z = new Vector3f(x).cross(y);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
        float s = FP_SCALE * Mth.clamp(c().knifeSize, 0.6F, 1.5F);
        pose.scale(s, s, s);
        pose.mulPose(Axis.ZP.rotationDegrees(c().knifeTilt + (ch[0] == KARAMBIT ? KARAMBIT_TILT : 0.0F)));
        draw(pose, out, light, ch[0], ch[1], main);
        pose.popPose();
        return true;
    }

    /** Üçüncü şahıs (kendin ve diğer oyuncular). Çizdiyse true. */
    public static boolean thirdPerson(ArmedEntityRenderState state, ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector out, int light) {
        if (!on() || !(state instanceof AvatarRenderState av)) {
            return false;
        }

        Player p = Cosmetics.playerOf(av.id);
        if (p == null) {
            return false;
        }

        int[] ch = choice(p, stack);
        if (ch == null) {
            return false;
        }

        boolean mine = p == Minecraft.getInstance().player;
        float side = arm == HumanoidArm.LEFT ? -1.0F : 1.0F;
        pose.pushPose();
        pose.translate(0.0F, 0.25F, 0.03125F);
        pose.mulPose(new Quaternionf().rotationXYZ(0.0F, side * (float)Math.toRadians(-90.0), side * (float)Math.toRadians(55.0)));
        float s = 0.85F * (mine ? Mth.clamp(c().knifeSize, 0.6F, 1.5F) : 1.0F);
        pose.scale(s, s, s);
        pose.translate(-0.27F, -0.27F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F + (ch[0] == KARAMBIT ? KARAMBIT_TILT * 0.5F : 0.0F)));
        draw(pose, out, light, ch[0], ch[1], mine && p.getMainArm() == arm);
        pose.popPose();
        return true;
    }

    /** Kelebek çevirmesi ve karambit dönüşü: inceleme sürerken oynar, bıçağı ele alınca bir kez. */
    private static void animate(Player p, ItemStack stack) {
        long now = System.nanoTime();
        float dt = lastNs == 0L ? 0.0F : Math.min(0.1F, (now - lastNs) * 1.0E-9F);
        lastNs = now;
        int slot = p.getInventory().getSelectedSlot();
        if (slot != heldSlot || !stack.is(heldItem)) {
            heldSlot = slot;
            heldItem = stack.getItem();
            if (c().knifeDraw) {
                // kapalı konumdan açılır; karambit bir tur atar
                flip = Math.floor(flip) + 0.5;
                spin = Math.floor(spin) + 0.02;
            }
        }

        boolean inspecting = Inspect.active();
        float speed = Mth.clamp(c().inspectSpeed, 0.3F, 3.0F);
        flip = advance(flip, dt * 1.05F * speed, dt * 0.85F, inspecting);
        spin = advance(spin, dt * 1.5F * speed, dt * 1.25F, inspecting);
    }

    private static double advance(double v, float loop, float finish, boolean looping) {
        if (looping) {
            return v + loop;
        }

        double frac = v - Math.floor(v);
        if (frac < 1.0E-6) {
            return Math.floor(v);
        }

        double next = v + finish;
        return next >= Math.ceil(v) ? Math.ceil(v) : next;
    }

    private static float ease(double t) {
        float x = (float)Mth.clamp(t, 0.0, 1.0);
        return x * x * x * (x * (x * 6.0F - 15.0F) + 10.0F);
    }

    private static void draw(PoseStack pose, SubmitNodeCollector out, int light, int shape, int finish, boolean animated) {
        float beta = 0.0F;
        float gamma = 0.0F;
        if (animated && shape == BUTTERFLY) {
            double h = (flip - Math.floor(flip)) * 2.0;
            double k = Math.floor(h);
            double s = h - k;
            beta = 180.0F * ((float)k + ease((s - 0.14) / 0.86));
            gamma = 180.0F * ((float)k + ease(s / 0.78));
        }

        if (animated && shape == KARAMBIT) {
            double f = spin - Math.floor(spin);
            if (f > 0.0) {
                pose.rotateAround(Axis.ZP.rotationDegrees(360.0F * ease(f)), KnifeMesh.RING_X, KnifeMesh.RING_Y, 0.0F);
            }
        }

        RenderType type = RenderTypes.entityCutoutNoCull(WHITE);
        for (KnifeMesh.Part part : KnifeMesh.get(shape, finish)) {
            boolean moved = part.role() != KnifeMesh.BODY && (beta != 0.0F || gamma != 0.0F);
            if (moved) {
                pose.pushPose();
                pose.rotateAround(Axis.ZP.rotationDegrees(beta), KnifeMesh.PIVOT_X, KnifeMesh.PIVOT_Y, 0.0F);
                if (part.role() == KnifeMesh.SWING2) {
                    pose.rotateAround(Axis.ZP.rotationDegrees(gamma), KnifeMesh.PIVOT_X, -KnifeMesh.PIVOT_Y, 0.0F);
                }
            }

            float[] q = part.quads();
            out.submitCustomGeometry(pose, type, (p, vc) -> emit(vc, p, q, light));
            if (moved) {
                pose.popPose();
            }
        }
    }

    private static void emit(VertexConsumer vc, Pose p, float[] q, int light) {
        for (int i = 0; i < q.length; i += KnifeMesh.STRIDE) {
            int col = 0xFF000000 | Float.floatToRawIntBits(q[i]) & 0xFFFFFF;
            float nx = q[i + 1];
            float ny = q[i + 2];
            float nz = q[i + 3];
            for (int k = 0; k < 4; k++) {
                vc.addVertex(p, q[i + 4 + k * 3], q[i + 5 + k * 3], q[i + 6 + k * 3])
                    .setColor(col)
                    .setUv(0.5F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(p, nx, ny, nz);
            }
        }
    }
}
